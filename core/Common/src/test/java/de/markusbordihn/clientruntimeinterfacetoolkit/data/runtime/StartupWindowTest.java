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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StartupWindowTest {

  @Test
  @DisplayName("The default configuration leaves the window as the client opened it")
  void defaultConfigurationChangesNothing() {
    StartupWindow startupWindow = StartupWindow.of(ToolkitConfig.DEFAULT);

    Assertions.assertTrue(startupWindow.changesNothing());
    Assertions.assertFalse(startupWindow.resizesWindow());
    Assertions.assertFalse(startupWindow.changesGuiScale());
    Assertions.assertFalse(startupWindow.persistent());
  }

  @Test
  @DisplayName("A configured size and scale are handed to the client")
  void configuredSizeAndScaleAreHandedToTheClient() {
    StartupWindow startupWindow =
        StartupWindow.of(
            ToolkitConfig.DEFAULT
                .with(ConfigKey.WINDOW_WIDTH, "1600")
                .with(ConfigKey.WINDOW_HEIGHT, "900")
                .with(ConfigKey.GUI_SCALE, "2"));

    Assertions.assertFalse(startupWindow.changesNothing());
    Assertions.assertTrue(startupWindow.resizesWindow());
    Assertions.assertEquals(1600, startupWindow.width());
    Assertions.assertEquals(900, startupWindow.height());
    Assertions.assertTrue(startupWindow.changesGuiScale());
    Assertions.assertEquals(2, startupWindow.guiScale());
  }

  @Test
  @DisplayName("The automatic gui scale is a scale, not an unchanged one")
  void automaticGuiScaleChangesTheScale() {
    StartupWindow startupWindow =
        StartupWindow.of(
            ToolkitConfig.DEFAULT.with(
                ConfigKey.GUI_SCALE, Integer.toString(ToolkitConfig.GUI_SCALE_AUTOMATIC)));

    Assertions.assertTrue(startupWindow.changesGuiScale());
    Assertions.assertFalse(startupWindow.changesNothing());
  }

  @Test
  @DisplayName("A single window edge resizes nothing")
  void singleWindowEdgeResizesNothing() {
    StartupWindow startupWindow =
        StartupWindow.of(ToolkitConfig.DEFAULT.with(ConfigKey.WINDOW_WIDTH, "1600"));

    Assertions.assertFalse(startupWindow.resizesWindow());
    Assertions.assertTrue(startupWindow.changesNothing());
  }

  @Test
  @DisplayName("A reset takes the focus behaviour from the runtime profile")
  void resetTakesTheFocusBehaviourFromTheProfile() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.RESET_PROFILE_ON_START, "true");

    StartupWindow suppressing =
        StartupWindow.of(config.with(ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS, "true"));
    StartupWindow pausing =
        StartupWindow.of(config.with(ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS, "false"));

    Assertions.assertTrue(suppressing.persistent());
    Assertions.assertFalse(suppressing.pauseOnLostFocus());
    Assertions.assertTrue(pausing.pauseOnLostFocus());
    Assertions.assertFalse(suppressing.changesNothing());
  }
}
