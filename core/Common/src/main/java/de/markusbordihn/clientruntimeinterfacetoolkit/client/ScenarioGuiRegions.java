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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import java.util.List;
import net.minecraft.client.gui.screens.PauseScreen;

public final class ScenarioGuiRegions {

  private static boolean registered;

  private ScenarioGuiRegions() {}

  public static void registerOnce() {
    if (registered) {
      return;
    }

    registered = true;
    GuiRegions.INSTANCE.register(PauseScreen.class, pauseScreen -> regions());
  }

  private static List<GuiRegion> regions() {
    return List.of(
        GuiRegion.of(
                Constants.MOD_ID + ":" + ClientScenarios.ENABLED_GUI_REGION_PATH,
                ClientScenarios.GUI_REGION_X,
                ClientScenarios.ENABLED_GUI_REGION_Y,
                ClientScenarios.GUI_REGION_WIDTH,
                ClientScenarios.GUI_REGION_HEIGHT)
            .withText(ClientScenarios.ENABLED_GUI_REGION_TEXT, null)
            .withTooltip(ClientScenarios.ENABLED_GUI_REGION_TOOLTIP, null)
            .withValue(ClientScenarios.ENABLED_GUI_REGION_VALUE),
        GuiRegion.of(
                Constants.MOD_ID + ":" + ClientScenarios.DISABLED_GUI_REGION_PATH,
                ClientScenarios.GUI_REGION_X,
                ClientScenarios.DISABLED_GUI_REGION_Y,
                ClientScenarios.GUI_REGION_WIDTH,
                ClientScenarios.GUI_REGION_HEIGHT)
            .withText(ClientScenarios.DISABLED_GUI_REGION_TEXT, null)
            .withEnabled(false));
  }
}
