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

package de.markusbordihn.clientruntimeinterfacetoolkit.scenario;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ClientScenario;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ScenarioSlot;
import java.util.List;

public final class ClientScenarios {

  public static final String SCENARIO_PROPERTY = "clientruntime.testScenario";

  public static final String STEP_FORWARD_COMMAND = "tp @s ~1 ~ ~";
  public static final String STEP_BACK_COMMAND = "tp @s ~-1 ~ ~";
  public static final String FULL_HEAL_COMMAND =
      "effect give @s minecraft:instant_health 1 10 true";
  public static final String NON_LETHAL_DAMAGE_COMMAND = "damage @s 4";

  public static final String ENABLED_GUI_REGION_PATH = "scenario_enabled_region";
  public static final String ENABLED_GUI_REGION_TEXT = "Region";
  public static final String ENABLED_GUI_REGION_TOOLTIP = "Registered by the client test scenario";
  public static final String ENABLED_GUI_REGION_VALUE = "ready";
  public static final String DISABLED_GUI_REGION_PATH = "scenario_disabled_region";
  public static final String DISABLED_GUI_REGION_TEXT = "Off";
  public static final int GUI_REGION_X = 4;
  public static final int ENABLED_GUI_REGION_Y = 4;
  public static final int DISABLED_GUI_REGION_Y = 24;
  public static final int GUI_REGION_WIDTH = 48;
  public static final int GUI_REGION_HEIGHT = 16;

  public static final ClientScenario HOTBAR =
      new ClientScenario(
          "hotbar",
          "ClientRuntimeScenario",
          0L,
          2,
          List.of(
              new ScenarioSlot(0, "minecraft:diamond_sword", 1),
              new ScenarioSlot(1, "minecraft:stone", 42),
              new ScenarioSlot(2, "minecraft:iron_pickaxe", 1),
              new ScenarioSlot(5, "minecraft:oak_log", 7)),
          true);

  public static final ClientScenario INPUT =
      new ClientScenario(
          "input",
          "ClientRuntimeInputScenario",
          0L,
          0,
          List.of(
              new ScenarioSlot(0, "minecraft:stone", 1),
              new ScenarioSlot(4, "minecraft:oak_log", 1)),
          false);

  public static final ClientScenario BENCHMARK =
      new ClientScenario("benchmark", "ClientRuntimeBenchmarkScenario", 0L, 0, List.of(), false);

  private static final List<ClientScenario> ALL = List.of(HOTBAR, INPUT, BENCHMARK);

  private ClientScenarios() {}

  public static ClientScenario requested() {
    return byId(System.getProperty(SCENARIO_PROPERTY, "").trim());
  }

  public static boolean isRequested() {
    return !requested().id().isEmpty();
  }

  public static ClientScenario byId(String id) {
    for (ClientScenario scenario : ALL) {
      if (scenario.id().equals(id)) {
        return scenario;
      }
    }

    return ClientScenario.EMPTY;
  }

  public static String hotbarCommand(ScenarioSlot slot) {
    return "item replace entity @s hotbar."
        + slot.slot()
        + " with "
        + slot.item()
        + " "
        + slot.count();
  }
}
