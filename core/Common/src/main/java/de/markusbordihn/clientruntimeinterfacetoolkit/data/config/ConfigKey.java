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
import java.util.Locale;

public enum ConfigKey implements WireNamed {
  // ConfigLoader.render writes the configuration file in this declaration order.
  RUNTIME_PROFILE,
  ENABLED,
  BIND_ADDRESS,
  PORT,
  REMOTE_CONNECTIONS,
  AUTHENTICATION,
  RATE_LIMIT_PER_SECOND,
  RATE_LIMIT_BURST,
  ALLOWED_ORIGINS,
  DISABLE_PAUSE_ON_LOST_FOCUS,
  SCREENSHOT_RATE_LIMIT_PER_SECOND,
  SCREENSHOT_MAX_WINDOW_PIXELS,
  MAX_BINARY_FRAME_BYTES,
  CONTROL_ACCESS,
  ALLOW_MULTIPLAYER_CONTROL,
  SERVER_COOPERATION,
  MOUSE_GRAB_POLICY,
  CONTROL_OVERLAY,
  MASTER_VOLUME_LIMIT_PERCENT,
  MUTE_MUSIC,
  SKIP_FIRST_LAUNCH_HINTS,
  FRAME_RATE_LIMIT,
  RENDER_DISTANCE_LIMIT,
  REDUCED_GRAPHICS,
  WINDOW_WIDTH,
  WINDOW_HEIGHT,
  GUI_SCALE,
  RESET_PROFILE_ON_START,
  ACTION_QUEUE_CAPACITY,
  ACTION_DEADLINE_MILLIS,
  GUI_MAX_WIDGETS,
  GUI_MAX_DEPTH,
  EVENT_QUEUE_CAPACITY,
  WAIT_MAX_TIMEOUT_MILLIS,
  COMMAND_RUN_ENABLED,
  COMMAND_ALLOWLIST,
  COMMAND_BLOCKLIST,
  DIAGNOSTICS_ENABLED,
  EVIDENCE_ENABLED,
  EVIDENCE_KEEP_RUNS,
  EVIDENCE_SNAPSHOT_RING_SIZE,
  COMPANION_FEED_MAX_RATE_PER_SECOND;

  private final String wireName = this.name().toLowerCase(Locale.ROOT);

  @Override
  public String wireName() {
    return this.wireName;
  }

  @Override
  public String toString() {
    return this.wireName;
  }
}
