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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public enum RuntimeProfile implements WireNamed {
  ATTENDED(
      MouseGrabPolicy.ATTENDED,
      true,
      ControlOverlayMode.HINT,
      100,
      false,
      false,
      false,
      0,
      0,
      0,
      false,
      false,
      false,
      true,
      0,
      CursorPath.STRAIGHT,
      RecordingPreset.FULL_HD),
  TEST(
      MouseGrabPolicy.NEVER,
      true,
      ControlOverlayMode.INTRO,
      10,
      true,
      true,
      true,
      30,
      4,
      0,
      true,
      true,
      false,
      false,
      0,
      CursorPath.STRAIGHT,
      RecordingPreset.TEST),
  BENCHMARK(
      MouseGrabPolicy.NEVER,
      true,
      ControlOverlayMode.INTRO,
      10,
      true,
      true,
      true,
      0,
      0,
      12,
      false,
      false,
      false,
      true,
      0,
      CursorPath.STRAIGHT,
      RecordingPreset.TEST),
  MOVIE(
      MouseGrabPolicy.NEVER,
      true,
      ControlOverlayMode.INTRO,
      100,
      true,
      false,
      false,
      0,
      0,
      0,
      false,
      false,
      true,
      false,
      8,
      CursorPath.NATURAL,
      RecordingPreset.FULL_HD),
  OBSERVER(
      MouseGrabPolicy.VANILLA,
      false,
      ControlOverlayMode.OFF,
      100,
      false,
      false,
      false,
      0,
      0,
      0,
      false,
      false,
      false,
      true,
      0,
      CursorPath.STRAIGHT,
      RecordingPreset.UNCHANGED),
  CUSTOM;

  private final Map<ConfigKey, String> pinnedValues;

  RuntimeProfile() {
    this.pinnedValues = Map.of();
  }

  RuntimeProfile(
      MouseGrabPolicy mouseGrabPolicy,
      boolean disablePauseOnLostFocus,
      ControlOverlayMode controlOverlay,
      int masterVolumeLimitPercent,
      boolean muteMusic,
      boolean skipFirstLaunchHints,
      boolean confirmExperimentalWorldWarning,
      int frameRateLimit,
      int renderDistanceLimit,
      int renderDistance,
      boolean reducedGraphics,
      boolean moveWindowToOtherDesktop,
      boolean showPointer,
      boolean showAutosaveIndicator,
      int cursorGlideTicks,
      CursorPath cursorPath,
      RecordingPreset recordingPreset) {
    Map<ConfigKey, String> values = new EnumMap<>(ConfigKey.class);
    values.put(ConfigKey.MOUSE_GRAB_POLICY, mouseGrabPolicy.wireName());
    values.put(ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS, Boolean.toString(disablePauseOnLostFocus));
    values.put(ConfigKey.CONTROL_OVERLAY, controlOverlay.wireName());
    values.put(ConfigKey.MASTER_VOLUME_LIMIT_PERCENT, Integer.toString(masterVolumeLimitPercent));
    values.put(ConfigKey.MUTE_MUSIC, Boolean.toString(muteMusic));
    values.put(ConfigKey.SKIP_FIRST_LAUNCH_HINTS, Boolean.toString(skipFirstLaunchHints));
    values.put(
        ConfigKey.CONFIRM_EXPERIMENTAL_WORLD_WARNING,
        Boolean.toString(confirmExperimentalWorldWarning));
    values.put(ConfigKey.FRAME_RATE_LIMIT, Integer.toString(frameRateLimit));
    values.put(ConfigKey.RENDER_DISTANCE_LIMIT, Integer.toString(renderDistanceLimit));
    values.put(ConfigKey.RENDER_DISTANCE, Integer.toString(renderDistance));
    values.put(ConfigKey.REDUCED_GRAPHICS, Boolean.toString(reducedGraphics));
    values.put(ConfigKey.MOVE_WINDOW_TO_OTHER_DESKTOP, Boolean.toString(moveWindowToOtherDesktop));
    values.put(ConfigKey.SHOW_POINTER, Boolean.toString(showPointer));
    values.put(ConfigKey.SHOW_AUTOSAVE_INDICATOR, Boolean.toString(showAutosaveIndicator));
    values.put(ConfigKey.CURSOR_GLIDE_TICKS, Integer.toString(cursorGlideTicks));
    values.put(ConfigKey.CURSOR_PATH, cursorPath.wireName());
    values.put(ConfigKey.RECORDING_PRESET, recordingPreset.wireName());
    this.pinnedValues = Collections.unmodifiableMap(values);
  }

  public Map<ConfigKey, String> pinnedValues() {
    return this.pinnedValues;
  }
}
