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

import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.StartupWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

public final class StartupWindowGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private StartupWindowGuard() {}

  public static void apply(StartupWindow startupWindow) {
    if (startupWindow.changesNothing()) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    Options options = minecraft.options;
    if (startupWindow.persistent()) {
      options.pauseOnLostFocus = startupWindow.pauseOnLostFocus();
    }

    boolean resized = startupWindow.resizesWindow() && resize(minecraft, startupWindow);
    // Vanilla clamps the gui scale to what the current window fits, so the window grows first.
    if (startupWindow.changesGuiScale()) {
      options.guiScale().set(startupWindow.guiScale());
      log.info("Starting with gui scale {}.", options.guiScale().get());
    }

    if (resized || startupWindow.changesGuiScale()) {
      minecraft.resizeGui();
    }

    if (startupWindow.persistent()) {
      options.save();
      log.info(
          "Wrote the gui scale and the focus behaviour of the runtime profile to the options.");
    }
  }

  private static boolean resize(Minecraft minecraft, StartupWindow startupWindow) {
    Window window = minecraft.getWindow();
    if (window.isFullscreen()) {
      log.warn(
          "The game window is fullscreen, {} and {} stay unused.",
          ConfigKey.WINDOW_WIDTH,
          ConfigKey.WINDOW_HEIGHT);
      return false;
    }

    GLFW.glfwSetWindowSize(window.handle(), startupWindow.width(), startupWindow.height());
    // Fabric CLIENT_STARTED runs before Window.resetIsResized, which drops this resize on Windows.
    minecraft.gameRenderer.resize(window.getWidth(), window.getHeight());
    log.info("Resized the game window to {}x{}.", startupWindow.width(), startupWindow.height());
    return true;
  }
}
