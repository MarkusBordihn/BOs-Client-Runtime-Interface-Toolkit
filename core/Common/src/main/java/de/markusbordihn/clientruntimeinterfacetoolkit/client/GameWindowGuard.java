/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class GameWindowGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static WindowState appliedState;
  private static boolean wasFullscreen;
  private static WindowPlacement placementBeforeChange;
  private static Runnable placementOnceLeftFullscreen;

  private GameWindowGuard() {}

  public static WindowState appliedState() {
    return appliedState;
  }

  public static void apply(WindowState state) {
    Window window = Minecraft.getInstance().getWindow();
    long handle = window.getWindow();
    if (appliedState == null) {
      wasFullscreen = window.isFullscreen();
      placementBeforeChange =
          wasFullscreen || isIconified(handle) ? null : WindowPlacement.of(handle);
    }
    appliedState = state;
    placementOnceLeftFullscreen = null;
    // Window.toggleFullScreen only flips the flag, the window leaves the monitor with the next
    // frame.
    if (state != WindowState.FULLSCREEN && window.isFullscreen()) {
      placementOnceLeftFullscreen = () -> place(window, state);
      window.toggleFullScreen();
    } else {
      place(window, state);
    }
    log.info("Showing the game window {}.", state.wireName());
  }

  public static void tick() {
    if (placementOnceLeftFullscreen == null) {
      return;
    }

    if (GLFW.glfwGetWindowMonitor(Minecraft.getInstance().getWindow().getWindow()) != 0L) {
      return;
    }

    Runnable placement = placementOnceLeftFullscreen;
    placementOnceLeftFullscreen = null;
    try {
      placement.run();
    } catch (RuntimeException e) {
      log.error("Placing the game window after leaving fullscreen failed.", e);
    }
  }

  public static void restore() {
    if (appliedState == null) {
      return;
    }

    appliedState = null;
    placementOnceLeftFullscreen = null;
    Window window = Minecraft.getInstance().getWindow();
    long handle = window.getWindow();
    if (wasFullscreen) {
      restoreIfIconified(handle);
      GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
      if (!window.isFullscreen()) {
        window.toggleFullScreen();
      }
    } else if (window.isFullscreen()) {
      placementOnceLeftFullscreen = () -> restorePlacement(handle);
      window.toggleFullScreen();
    } else {
      restorePlacement(handle);
    }
    log.info("Restored the game window.");
  }

  private static void place(Window window, WindowState state) {
    long handle = window.getWindow();
    switch (state) {
      case WINDOWED -> showWindowed(handle);
      case MAXIMIZED -> showMaximized(handle);
      case MINIMIZED -> GLFW.glfwIconifyWindow(handle);
      case FULLSCREEN -> showFullscreen(window);
      case BORDERLESS -> showBorderless(window);
    }
  }

  private static void showWindowed(long handle) {
    showNormal(handle);
    GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
    if (placementBeforeChange == null || placementBeforeChange.maximized()) {
      return;
    }

    GLFW.glfwSetWindowPos(handle, placementBeforeChange.x(), placementBeforeChange.y());
    GLFW.glfwSetWindowSize(handle, placementBeforeChange.width(), placementBeforeChange.height());
  }

  private static void showMaximized(long handle) {
    restoreIfIconified(handle);
    GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
    GLFW.glfwMaximizeWindow(handle);
  }

  private static void showFullscreen(Window window) {
    restoreIfIconified(window.getWindow());
    if (!window.isFullscreen()) {
      window.toggleFullScreen();
    }
  }

  private static void showBorderless(Window window) {
    long handle = window.getWindow();
    showNormal(handle);
    Monitor monitor = window.findBestMonitor();
    GLFWVidMode videoMode = monitor == null ? null : GLFW.glfwGetVideoMode(monitor.getMonitor());
    if (videoMode == null) {
      throw new IllegalStateException("The game window is on no monitor it could fill.");
    }

    GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
    GLFW.glfwSetWindowPos(handle, monitor.getX(), monitor.getY());
    GLFW.glfwSetWindowSize(handle, videoMode.width(), videoMode.height());
  }

  private static void restorePlacement(long handle) {
    showNormal(handle);
    if (placementBeforeChange == null) {
      GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
      return;
    }

    placementBeforeChange.restore(handle);
  }

  private static void showNormal(long handle) {
    restoreIfIconified(handle);
    if (GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) {
      GLFW.glfwRestoreWindow(handle);
    }
  }

  private static void restoreIfIconified(long handle) {
    if (isIconified(handle)) {
      GLFW.glfwRestoreWindow(handle);
    }
  }

  private static boolean isIconified(long handle) {
    return GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE;
  }
}
