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

package de.markusbordihn.clientruntimeinterfacetoolkit.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StartupControlAccessTest {

  private static ToolkitConfig configuredWith(ControlAccess controlAccess) {
    return ToolkitConfigLoader.INSTANCE.sanitize(
        ToolkitConfig.DEFAULT.with(ConfigKey.CONTROL_ACCESS, controlAccess.wireName()));
  }

  @BeforeEach
  @AfterEach
  void startWithAFreshClient() {
    StartupControlAccess.forget();
  }

  @Test
  @DisplayName("The first read decides what a session may do for the whole client run")
  void theFirstReadDecidesTheControlAccess() {
    ToolkitConfig config = StartupControlAccess.pin(configuredWith(ControlAccess.NONE));

    Assertions.assertEquals(ControlAccess.NONE, config.controlAccess());
  }

  @Test
  @DisplayName("A read only client stays read only when the file is changed while it runs")
  void aLaterWideningIsIgnored() {
    StartupControlAccess.pin(configuredWith(ControlAccess.NONE));

    ToolkitConfig config = StartupControlAccess.pin(configuredWith(ControlAccess.FULL));

    Assertions.assertEquals(ControlAccess.NONE, config.controlAccess());
    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());
  }

  @Test
  @DisplayName("A driven client stays driven when the file is changed while it runs")
  void aLaterNarrowingIsIgnored() {
    StartupControlAccess.pin(configuredWith(ControlAccess.FULL));

    ToolkitConfig config = StartupControlAccess.pin(configuredWith(ControlAccess.NONE));

    Assertions.assertEquals(ControlAccess.FULL, config.controlAccess());
  }
}
