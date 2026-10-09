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
import java.nio.IntBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

public final class RecordingDisplayGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static RecordingDisplayMode appliedMode;
  private static RecordingPreset appliedPreset;
  private static boolean fullscreenReentryPending;
  private static boolean placed;
  private static boolean wasFullscreen;
  private static boolean wasExclusiveFullscreen;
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
    if (fullscreenReentryPending) {
      reenterFullscreen(minecraft.options, window);
    }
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
    wasFullscreen = minecraft.options.fullscreen().get();
    wasExclusiveFullscreen = minecraft.options.exclusiveFullscreen().get();
    fullscreenVideoModePreference = window.getPreferredFullscreenVideoMode();
    try {
      if (mode == RecordingDisplayMode.FULLSCREEN) {
        showFullscreen(minecraft.options, window);
      } else {
        if (wasFullscreen) {
          applyFullscreen(minecraft.options, window, false);
        }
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
    if (fullscreenReentryPending) {
      Minecraft minecraft = Minecraft.getInstance();
      reenterFullscreen(minecraft.options, minecraft.getWindow());
    }
    applyGuiScaleOnceSized();
  }

  public static void restore() {
    if (appliedMode == null) {
      return;
    }

    RecordingDisplayMode mode = appliedMode;
    appliedMode = null;
    appliedPreset = null;
    pendingGuiScale = 0;
    Minecraft minecraft = Minecraft.getInstance();
    restoreFrameRateUnlessChangedMeanwhile(minecraft.options);
    Window window = minecraft.getWindow();
    if (mode == RecordingDisplayMode.FULLSCREEN) {
      restoreFromFullscreen(minecraft.options, window);
    } else {
      restoreFromWindow(window);
    }
    restoreGuiScaleUnlessChangedMeanwhile(minecraft.options);
    log.info(
        "Restored the game window, frame rate limit {} and GUI scale {} after the recording.",
        minecraft.options.framerateLimit().get(),
        minecraft.options.guiScale().get());
  }

  private static void readMonitor(Window window) {
    Monitor monitor = window.findBestMonitor();
    VideoMode videoMode = monitor == null ? null : monitor.currentMode();
    if (videoMode == null) {
      throw new RecordingDisplayRefusedException(
          "The game window is on no monitor the recording could use.");
    }

    monitorX = monitor.x();
    monitorY = monitor.y();
    monitorWidth = videoMode.getWidth();
    monitorHeight = videoMode.getHeight();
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

  private static void showFullscreen(Options options, Window window) {
    window.setPreferredFullscreenVideoMode(Optional.empty());
    options.exclusiveFullscreen().set(true);
    if (wasFullscreen) {
      window.changeFullscreenVideoMode();
      return;
    }

    rememberWindow(window);
    applyFullscreen(options, window, true);
  }

  private static void applyFullscreen(Options options, Window window, boolean fullscreen) {
    options.fullscreen().set(fullscreen);
    window.updateFullscreenIfChanged();
  }

  private static void place(Window window) {
    long handle = window.handle();
    rememberWindow(window);
    placed = true;
    if (wasMaximized) {
      SDLVideo.SDL_RestoreWindow(handle);
    }
    if (appliedMode == RecordingDisplayMode.BORDERLESS) {
      SDLVideo.SDL_SetWindowBordered(handle, false);
      SDLVideo.SDL_SetWindowPosition(handle, monitorX, monitorY);
      SDLVideo.SDL_SetWindowSize(handle, appliedPreset.width(), appliedPreset.height());
      return;
    }

    SDLVideo.SDL_SetWindowSize(handle, appliedPreset.width(), appliedPreset.height());
    try (MemoryStack stack = MemoryStack.stackPush()) {
      IntBuffer top = stack.callocInt(1);
      IntBuffer left = stack.callocInt(1);
      IntBuffer bottom = stack.callocInt(1);
      IntBuffer right = stack.callocInt(1);
      SDLVideo.SDL_GetWindowBordersSize(handle, top, left, bottom, right);
      SDLVideo.SDL_SetWindowPosition(
          handle,
          clamp(
              windowX,
              monitorX + left.get(0),
              monitorX + monitorWidth - right.get(0) - appliedPreset.width()),
          clamp(
              windowY,
              monitorY + top.get(0),
              monitorY + monitorHeight - bottom.get(0) - appliedPreset.height()));
    }
  }

  private static void rememberWindow(Window window) {
    long windowFlags = SDLVideo.SDL_GetWindowFlags(window.handle());
    wasDecorated = (windowFlags & SDLVideo.SDL_WINDOW_BORDERLESS) == 0;
    wasMaximized = (windowFlags & SDLVideo.SDL_WINDOW_MAXIMIZED) != 0;
    windowX = window.getX();
    windowY = window.getY();
    windowWidth = window.getScreenWidth();
    windowHeight = window.getScreenHeight();
  }

  private static void restoreFromFullscreen(Options options, Window window) {
    window.setPreferredFullscreenVideoMode(fullscreenVideoModePreference);
    if (!wasFullscreen) {
      window.setWindowed(windowWidth, windowHeight);
      if (wasMaximized) {
        SDLVideo.SDL_MaximizeWindow(window.handle());
      }
    }
    options.exclusiveFullscreen().set(wasExclusiveFullscreen);
    window.changeFullscreenVideoMode();
    options.save();
  }

  private static void restoreFromWindow(Window window) {
    long handle = window.handle();
    if (placed) {
      placed = false;
      SDLVideo.SDL_SetWindowBordered(handle, wasDecorated);
      SDLVideo.SDL_SetWindowPosition(handle, windowX, windowY);
      SDLVideo.SDL_SetWindowSize(handle, windowWidth, windowHeight);
      if (wasMaximized) {
        SDLVideo.SDL_MaximizeWindow(handle);
      }
    }
    fullscreenReentryPending = wasFullscreen;
  }

  private static void reenterFullscreen(Options options, Window window) {
    fullscreenReentryPending = false;
    applyFullscreen(options, window, true);
    options.save();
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
    log.info(
        "Scaled the GUI to {} for the {} recording.", appliedGuiScale, appliedPreset.wireName());
  }

  private static void restoreGuiScaleUnlessChangedMeanwhile(Options options) {
    if (guiScalePreference == null) {
      return;
    }

    OptionInstance<Integer> guiScale = options.guiScale();
    if (guiScale.get() == appliedGuiScale) {
      guiScale.set(guiScalePreference);
      options.save();
    }
    guiScalePreference = null;
  }

  private static int clamp(int value, int minimum, int maximum) {
    return Math.max(minimum, Math.min(value, maximum));
  }
}
