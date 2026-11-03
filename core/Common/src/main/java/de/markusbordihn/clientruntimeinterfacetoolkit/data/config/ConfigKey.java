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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;

public enum ConfigKey implements WireNamed {
  // ConfigLoader.render writes the configuration file in this declaration order.
  // A literal: RuntimeProfile pins its values by ConfigKey, so naming RuntimeProfile.ATTENDED here
  // would close a class initialization cycle between both enums.
  RUNTIME_PROFILE("attended"),
  ENABLED("true"),
  BIND_ADDRESS(ToolkitConfig.LOOPBACK_ADDRESS),
  PORT("25599"),
  REMOTE_CONNECTIONS("false"),
  AUTHENTICATION("true"),
  RATE_LIMIT_PER_SECOND("20"),
  RATE_LIMIT_BURST("40"),
  ALLOWED_ORIGINS(""),
  DISABLE_PAUSE_ON_LOST_FOCUS("true"),
  SCREENSHOT_RATE_LIMIT_PER_SECOND("2"),
  SCREENSHOT_MAX_WINDOW_PIXELS("8294400"),
  MAX_BINARY_FRAME_BYTES("8388608"),
  CONTROL_ACCESS(ControlAccess.FULL.wireName()),
  ALLOW_MULTIPLAYER_CONTROL("false"),
  SERVER_COOPERATION(ServerCooperation.ACCEPT.wireName()),
  MOUSE_GRAB_POLICY(MouseGrabPolicy.ATTENDED.wireName()),
  CONTROL_OVERLAY(ControlOverlayMode.HINT.wireName()),
  MASTER_VOLUME_LIMIT_PERCENT(Integer.toString(ToolkitConfig.MAXIMUM_VOLUME_PERCENT)),
  MUTE_MUSIC("false"),
  SKIP_FIRST_LAUNCH_HINTS("false"),
  CONFIRM_EXPERIMENTAL_WORLD_WARNING("false"),
  FRAME_RATE_LIMIT(Integer.toString(ToolkitConfig.LIMIT_UNCHANGED)),
  RENDER_DISTANCE_LIMIT(Integer.toString(ToolkitConfig.LIMIT_UNCHANGED)),
  RENDER_DISTANCE(Integer.toString(ToolkitConfig.LIMIT_UNCHANGED)),
  REDUCED_GRAPHICS("false"),
  MOVE_WINDOW_TO_OTHER_DESKTOP("false"),
  SHOW_POINTER("false"),
  SHOW_AUTOSAVE_INDICATOR("true"),
  CURSOR_GLIDE_TICKS("0"),
  CURSOR_PATH(CursorPath.STRAIGHT.wireName()),
  WINDOW_WIDTH(Integer.toString(ToolkitConfig.WINDOW_SIZE_UNCHANGED)),
  WINDOW_HEIGHT(Integer.toString(ToolkitConfig.WINDOW_SIZE_UNCHANGED)),
  GUI_SCALE(Integer.toString(ToolkitConfig.GUI_SCALE_UNCHANGED)),
  RESET_PROFILE_ON_START("false"),
  ACTION_QUEUE_CAPACITY("32"),
  ACTION_DEADLINE_MILLIS("2000"),
  GUI_MAX_WIDGETS("500"),
  GUI_MAX_DEPTH("12"),
  EVENT_QUEUE_CAPACITY("256"),
  WAIT_MAX_TIMEOUT_MILLIS("60000"),
  COMMAND_RUN_ENABLED("true"),
  COMMAND_ALLOWLIST(""),
  COMMAND_BLOCKLIST(String.join(",", ToolkitConfig.DEFAULT_COMMAND_BLOCKLIST)),
  DIAGNOSTICS_ENABLED("true"),
  EVIDENCE_ENABLED("true"),
  EVIDENCE_KEEP_RUNS("20"),
  EVIDENCE_SNAPSHOT_RING_SIZE("200"),
  RECORDING_PRESET(RecordingPreset.FULL_HD.wireName()),
  RECORDING_DISPLAY_MODE(RecordingDisplayMode.BORDERLESS.wireName()),
  COMPANION_FEED_MAX_RATE_PER_SECOND("5");

  private final String defaultValue;

  ConfigKey(String defaultValue) {
    this.defaultValue = defaultValue;
  }

  public String defaultValue() {
    return this.defaultValue;
  }

  @Override
  public String toString() {
    return this.wireName();
  }
}
