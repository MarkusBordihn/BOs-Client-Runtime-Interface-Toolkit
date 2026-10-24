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
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.sdl.SDLVideo;

public final class GameWindowGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static WindowState appliedState;
  private static boolean wasFullscreen;
  private static WindowPlacement placementBeforeChange;

  private GameWindowGuard() {}

  public static WindowState appliedState() {
    return appliedState;
  }

  public static void apply(WindowState state) {
    Minecraft minecraft = Minecraft.getInstance();
    Window window = minecraft.getWindow();
    long handle = window.handle();
    boolean fullscreen = minecraft.options.fullscreen().get();
    if (appliedState == null) {
      wasFullscreen = fullscreen;
      placementBeforeChange =
          wasFullscreen || isMinimized(handle) ? null : WindowPlacement.of(handle);
    }
    appliedState = state;
    if (state != WindowState.FULLSCREEN && fullscreen) {
      setFullscreen(minecraft.options, window, false);
    }
    place(minecraft.options, window, state);
    log.info("Showing the game window {}.", state.wireName());
  }

  public static void restore() {
    if (appliedState == null) {
      return;
    }

    appliedState = null;
    Minecraft minecraft = Minecraft.getInstance();
    Window window = minecraft.getWindow();
    long handle = window.handle();
    if (wasFullscreen) {
      restoreIfMinimized(handle);
      SDLVideo.SDL_SetWindowBordered(handle, true);
      setFullscreen(minecraft.options, window, true);
    } else {
      setFullscreen(minecraft.options, window, false);
      restorePlacement(handle);
    }
    log.info("Restored the game window.");
  }

  private static void place(Options options, Window window, WindowState state) {
    long handle = window.handle();
    switch (state) {
      case WINDOWED -> showWindowed(handle);
      case MAXIMIZED -> showMaximized(handle);
      case MINIMIZED -> SDLVideo.SDL_MinimizeWindow(handle);
      case FULLSCREEN -> showFullscreen(options, window);
      case BORDERLESS -> showBorderless(window);
    }
  }

  private static void showWindowed(long handle) {
    showNormal(handle);
    SDLVideo.SDL_SetWindowBordered(handle, true);
    if (placementBeforeChange == null || placementBeforeChange.maximized()) {
      return;
    }

    SDLVideo.SDL_SetWindowPosition(handle, placementBeforeChange.x(), placementBeforeChange.y());
    SDLVideo.SDL_SetWindowSize(
        handle, placementBeforeChange.width(), placementBeforeChange.height());
  }

  private static void showMaximized(long handle) {
    restoreIfMinimized(handle);
    SDLVideo.SDL_SetWindowBordered(handle, true);
    SDLVideo.SDL_MaximizeWindow(handle);
  }

  private static void showFullscreen(Options options, Window window) {
    restoreIfMinimized(window.handle());
    setFullscreen(options, window, true);
  }

  private static void showBorderless(Window window) {
    long handle = window.handle();
    showNormal(handle);
    Monitor monitor = window.findBestMonitor();
    VideoMode videoMode = monitor == null ? null : monitor.currentMode();
    if (videoMode == null) {
      throw new IllegalStateException("The game window is on no monitor it could fill.");
    }

    SDLVideo.SDL_SetWindowBordered(handle, false);
    SDLVideo.SDL_SetWindowPosition(handle, monitor.x(), monitor.y());
    SDLVideo.SDL_SetWindowSize(handle, videoMode.getWidth(), videoMode.getHeight());
  }

  private static void restorePlacement(long handle) {
    showNormal(handle);
    if (placementBeforeChange == null) {
      SDLVideo.SDL_SetWindowBordered(handle, true);
      return;
    }

    placementBeforeChange.restore(handle);
  }

  private static void setFullscreen(Options options, Window window, boolean fullscreen) {
    if (options.fullscreen().get() == fullscreen) {
      return;
    }

    options.fullscreen().set(fullscreen);
    window.updateFullscreenIfChanged();
  }

  private static void showNormal(long handle) {
    restoreIfMinimized(handle);
    if ((SDLVideo.SDL_GetWindowFlags(handle) & SDLVideo.SDL_WINDOW_MAXIMIZED) != 0) {
      SDLVideo.SDL_RestoreWindow(handle);
    }
  }

  private static void restoreIfMinimized(long handle) {
    if (isMinimized(handle)) {
      SDLVideo.SDL_RestoreWindow(handle);
    }
  }

  private static boolean isMinimized(long handle) {
    return (SDLVideo.SDL_GetWindowFlags(handle) & SDLVideo.SDL_WINDOW_MINIMIZED) != 0;
  }
}
