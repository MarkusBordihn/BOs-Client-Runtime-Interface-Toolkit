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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingDisplayRefusedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingGuiScale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class RecordingDisplayGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static RecordingDisplayMode appliedMode;
  private static RecordingPreset appliedPreset;
  private static boolean placementPending;
  private static boolean placed;
  private static boolean wasFullscreen;
  private static Optional<VideoMode> fullscreenVideoModePreference;
  private static boolean wasDecorated;
  private static boolean wasMaximized;
  private static int windowX;
  private static int windowY;
  private static int windowWidth;
  private static int windowHeight;
  private static int monitorX;
  private static int monitorY;
  private static int monitorWidth;
  private static int monitorHeight;
  private static Integer frameRatePreference;
  private static int appliedFrameRateLimit;
  private static int pendingGuiScale;
  private static Integer guiScalePreference;
  private static int appliedGuiScale;

  private RecordingDisplayGuard() {}

  public static RecordingDisplayMode takeOver(
      RecordingPreset preset, RecordingDisplayMode monitorFillingMode) {
    restore();
    Minecraft minecraft = Minecraft.getInstance();
    Window window = minecraft.getWindow();
    readMonitor(window);
    if (preset.width() > monitorWidth || preset.height() > monitorHeight) {
      throw new RecordingDisplayRefusedException(
          "Preset %s needs %dx%d, the monitor shows %dx%d."
              .formatted(
                  preset.wireName(), preset.width(), preset.height(), monitorWidth, monitorHeight));
    }

    RecordingDisplayMode mode = modeFor(preset, monitorFillingMode);
    appliedMode = mode;
    appliedPreset = preset;
    wasFullscreen = window.isFullscreen();
    fullscreenVideoModePreference = window.getPreferredFullscreenVideoMode();
    try {
      if (mode == RecordingDisplayMode.FULLSCREEN) {
        showFullscreen(window);
      } else if (wasFullscreen) {
        placementPending = true;
        window.toggleFullScreen();
      } else {
        place(window);
      }
    } catch (RuntimeException e) {
      restore();
      throw e;
    }
    lowerFrameRate(minecraft.options, preset.gameFrameRateLimit());
    scheduleGuiScale(minecraft.options, preset);
    applyGuiScaleOnceSized();
    log.info(
        "Showing the game window {} at {}x{} for the recording, frame rate limit {}.",
        mode.wireName(),
        preset.width(),
        preset.height(),
        minecraft.options.framerateLimit().get());
    return mode;
  }

  public static void tick() {
    if (placementPending) {
      placeOnceLeftFullscreen();
    }
    applyGuiScaleOnceSized();
  }

  private static void placeOnceLeftFullscreen() {
    Window window = Minecraft.getInstance().getWindow();
    if (GLFW.glfwGetWindowMonitor(window.getWindow()) != 0L) {
      return;
    }

    placementPending = false;
    try {
      place(window);
    } catch (RuntimeException e) {
      log.error("Placing the game window for the recording failed.", e);
      restore();
    }
  }

  public static void restore() {
    if (appliedMode == null) {
      return;
    }

    RecordingDisplayMode mode = appliedMode;
    appliedMode = null;
    appliedPreset = null;
    placementPending = false;
    pendingGuiScale = 0;
    Minecraft minecraft = Minecraft.getInstance();
    restoreFrameRateUnlessChangedMeanwhile(minecraft.options);
    Window window = minecraft.getWindow();
    if (mode == RecordingDisplayMode.FULLSCREEN) {
      restoreFromFullscreen(window);
    } else {
      restoreFromWindow(window);
    }
    restoreGuiScaleUnlessChangedMeanwhile(minecraft);
    log.info(
        "Restored the game window, frame rate limit {} and GUI scale {} after the recording.",
        minecraft.options.framerateLimit().get(),
        minecraft.options.guiScale().get());
  }

  private static void readMonitor(Window window) {
    Monitor monitor = window.findBestMonitor();
    GLFWVidMode videoMode = monitor == null ? null : GLFW.glfwGetVideoMode(monitor.getMonitor());
    if (videoMode == null) {
      throw new RecordingDisplayRefusedException(
          "The game window is on no monitor the recording could use.");
    }

    monitorX = monitor.getX();
    monitorY = monitor.getY();
    monitorWidth = videoMode.width();
    monitorHeight = videoMode.height();
  }

  private static RecordingDisplayMode modeFor(
      RecordingPreset preset, RecordingDisplayMode monitorFillingMode) {
    if (preset.width() < monitorWidth && preset.height() < monitorHeight) {
      return RecordingDisplayMode.WINDOWED;
    }
    if (monitorFillingMode == RecordingDisplayMode.WINDOWED) {
      throw new RecordingDisplayRefusedException(
          ("Preset %s fills the monitor, a window frame no longer fits. Set %s to borderless or"
                  + " fullscreen.")
              .formatted(preset.wireName(), ConfigKey.RECORDING_DISPLAY_MODE));
    }

    boolean fullscreenKeepsPresetSize =
        preset.width() == monitorWidth && preset.height() == monitorHeight;
    if (monitorFillingMode == RecordingDisplayMode.FULLSCREEN && fullscreenKeepsPresetSize) {
      return RecordingDisplayMode.FULLSCREEN;
    }

    return RecordingDisplayMode.BORDERLESS;
  }

  private static void showFullscreen(Window window) {
    window.setPreferredFullscreenVideoMode(Optional.empty());
    if (wasFullscreen) {
      window.changeFullscreenVideoMode();
      return;
    }

    rememberWindow(window);
    window.toggleFullScreen();
  }

  private static void place(Window window) {
    long handle = window.getWindow();
    rememberWindow(window);
    placed = true;
    if (wasMaximized) {
      GLFW.glfwRestoreWindow(handle);
    }
    if (appliedMode == RecordingDisplayMode.BORDERLESS) {
      GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
      GLFW.glfwSetWindowPos(handle, monitorX, monitorY);
      GLFW.glfwSetWindowSize(handle, appliedPreset.width(), appliedPreset.height());
      return;
    }

    GLFW.glfwSetWindowSize(handle, appliedPreset.width(), appliedPreset.height());
    int[] left = new int[1];
    int[] top = new int[1];
    int[] right = new int[1];
    int[] bottom = new int[1];
    GLFW.glfwGetWindowFrameSize(handle, left, top, right, bottom);
    GLFW.glfwSetWindowPos(
        handle,
        clamp(
            windowX,
            monitorX + left[0],
            monitorX + monitorWidth - right[0] - appliedPreset.width()),
        clamp(
            windowY,
            monitorY + top[0],
            monitorY + monitorHeight - bottom[0] - appliedPreset.height()));
  }

  private static void rememberWindow(Window window) {
    long handle = window.getWindow();
    wasDecorated = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_DECORATED) == GLFW.GLFW_TRUE;
    wasMaximized = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE;
    int[] x = new int[1];
    int[] y = new int[1];
    GLFW.glfwGetWindowPos(handle, x, y);
    int[] width = new int[1];
    int[] height = new int[1];
    GLFW.glfwGetWindowSize(handle, width, height);
    windowX = x[0];
    windowY = y[0];
    windowWidth = width[0];
    windowHeight = height[0];
  }

  private static void restoreFromFullscreen(Window window) {
    window.setPreferredFullscreenVideoMode(fullscreenVideoModePreference);
    if (wasFullscreen) {
      window.changeFullscreenVideoMode();
      return;
    }

    window.setWindowed(windowWidth, windowHeight);
    if (wasMaximized) {
      GLFW.glfwMaximizeWindow(window.getWindow());
    }
  }

  private static void restoreFromWindow(Window window) {
    long handle = window.getWindow();
    if (placed) {
      placed = false;
      GLFW.glfwSetWindowAttrib(
          handle, GLFW.GLFW_DECORATED, wasDecorated ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
      GLFW.glfwSetWindowPos(handle, windowX, windowY);
      GLFW.glfwSetWindowSize(handle, windowWidth, windowHeight);
      if (wasMaximized) {
        GLFW.glfwMaximizeWindow(handle);
      }
    }
    if (wasFullscreen && !window.isFullscreen()) {
      window.toggleFullScreen();
    }
  }

  private static void lowerFrameRate(Options options, int frameRateLimit) {
    OptionInstance<Integer> frameRate = options.framerateLimit();
    if (frameRate.get() <= frameRateLimit) {
      return;
    }

    frameRatePreference = frameRate.get();
    appliedFrameRateLimit = frameRateLimit;
    frameRate.set(frameRateLimit);
  }

  private static void restoreFrameRateUnlessChangedMeanwhile(Options options) {
    if (frameRatePreference == null) {
      return;
    }

    OptionInstance<Integer> frameRate = options.framerateLimit();
    if (frameRate.get() == appliedFrameRateLimit) {
      frameRate.set(frameRatePreference);
      options.save();
    }
    frameRatePreference = null;
  }

  private static void scheduleGuiScale(Options options, RecordingPreset preset) {
    int guiScaleOption = options.guiScale().get();
    boolean forceUnicode = options.forceUnicodeFont().get();
    int presetScale = RecordingGuiScale.scaleFor(preset, guiScaleOption, forceUnicode);
    int unchangedScale =
        RecordingGuiScale.scaleAt(preset.width(), preset.height(), guiScaleOption, forceUnicode);
    if (presetScale == unchangedScale) {
      return;
    }

    pendingGuiScale = presetScale;
  }

  private static void applyGuiScaleOnceSized() {
    if (pendingGuiScale == 0) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    Window window = minecraft.getWindow();
    boolean sizedForPreset =
        window.getWidth() == appliedPreset.width() && window.getHeight() == appliedPreset.height();
    if (!sizedForPreset) {
      return;
    }

    OptionInstance<Integer> guiScale = minecraft.options.guiScale();
    guiScalePreference = guiScale.get();
    appliedGuiScale = pendingGuiScale;
    pendingGuiScale = 0;
    guiScale.set(appliedGuiScale);
    minecraft.resizeDisplay();
    log.info(
        "Scaled the GUI to {} for the {} recording.", appliedGuiScale, appliedPreset.wireName());
  }

  private static void restoreGuiScaleUnlessChangedMeanwhile(Minecraft minecraft) {
    if (guiScalePreference == null) {
      return;
    }

    OptionInstance<Integer> guiScale = minecraft.options.guiScale();
    if (guiScale.get() == appliedGuiScale) {
      guiScale.set(guiScalePreference);
      minecraft.resizeDisplay();
      minecraft.options.save();
    }
    guiScalePreference = null;
  }

  private static int clamp(int value, int minimum, int maximum) {
    return Math.max(minimum, Math.min(value, maximum));
  }
}
