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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public enum RuntimeProfile implements WireNamed {
  ATTENDED(MouseGrabPolicy.ATTENDED, true, ControlOverlayMode.HINT),
  TEST(MouseGrabPolicy.NEVER, true, ControlOverlayMode.INTRO),
  MOVIE(MouseGrabPolicy.NEVER, true, ControlOverlayMode.INTRO),
  OBSERVER(MouseGrabPolicy.VANILLA, false, ControlOverlayMode.OFF),
  CUSTOM;

  private final String wireName = this.name().toLowerCase(Locale.ROOT);
  private final Map<String, String> pinnedValues;

  RuntimeProfile() {
    this.pinnedValues = Map.of();
  }

  RuntimeProfile(
      MouseGrabPolicy mouseGrabPolicy,
      boolean disablePauseOnLostFocus,
      ControlOverlayMode controlOverlay) {
    Map<String, String> values = new LinkedHashMap<>();
    values.put(ToolkitConfig.KEY_MOUSE_GRAB_POLICY, mouseGrabPolicy.wireName());
    values.put(
        ToolkitConfig.KEY_DISABLE_PAUSE_ON_LOST_FOCUS, Boolean.toString(disablePauseOnLostFocus));
    values.put(ToolkitConfig.KEY_CONTROL_OVERLAY, controlOverlay.wireName());
    this.pinnedValues = Collections.unmodifiableMap(values);
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  public Map<String, String> pinnedValues() {
    return this.pinnedValues;
  }
}
