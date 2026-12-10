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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiClickResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiHoverResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiWidget;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@EnabledInScenario(ScenarioRequirement.INPUT)
class GuiRegionClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String ENABLED_REGION_ID =
      Constants.MOD_ID + ":" + ClientScenarios.ENABLED_GUI_REGION_PATH;
  private static final String DISABLED_REGION_ID =
      Constants.MOD_ID + ":" + ClientScenarios.DISABLED_GUI_REGION_PATH;
  private static final String PARAMETER_TARGET = "target";
  private static final double CURSOR_TOLERANCE_PIXELS = 1.0d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static Parameters target(By locator) {
    return Parameters.of().with(PARAMETER_TARGET, locator.asTarget());
  }

  private static void openPauseScreen() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    closeOpenScreen();
    CLIENT.pressKey(KeyNames.KEY_ESCAPE);
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));
  }

  private static void closeOpenScreen() {
    if (!CLIENT.state().screenGet().screen().open()) {
      return;
    }

    Assertions.assertTrue(CLIENT.gui().close().accepted());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static GuiWidget widgetById(StateGuiGetResult gui, String id) {
    return gui.widgets().stream()
        .filter(widget -> Optional.of(id).equals(widget.id()))
        .findFirst()
        .orElseGet(() -> Assertions.fail("The open screen carries no region " + id + ": " + gui));
  }

  @AfterEach
  void leaveEveryScreenClosed() {
    closeOpenScreen();
  }

  @Test
  @DisplayName("Regions a mod registered for the pause screen are listed like widgets")
  void registeredRegionsAreListed() {
    openPauseScreen();

    StateGuiGetResult gui = CLIENT.state().guiGet();
    GuiWidget enabled = widgetById(gui, ENABLED_REGION_ID);
    Assertions.assertEquals(WidgetRole.REGION.wireName(), enabled.role());
    Assertions.assertEquals(Optional.of(ClientScenarios.ENABLED_GUI_REGION_TEXT), enabled.text());
    Assertions.assertEquals(
        Optional.of(ClientScenarios.ENABLED_GUI_REGION_TOOLTIP), enabled.tooltip());
    Assertions.assertEquals(Optional.of(ClientScenarios.ENABLED_GUI_REGION_VALUE), enabled.value());
    Assertions.assertEquals(ClientScenarios.GUI_REGION_X, enabled.bounds().x());
    Assertions.assertEquals(ClientScenarios.ENABLED_GUI_REGION_Y, enabled.bounds().y());
    Assertions.assertEquals(ClientScenarios.GUI_REGION_WIDTH, enabled.bounds().width());
    Assertions.assertEquals(ClientScenarios.GUI_REGION_HEIGHT, enabled.bounds().height());
    Assertions.assertTrue(enabled.enabled());
    Assertions.assertFalse(widgetById(gui, DISABLED_REGION_ID).enabled());
  }

  @Test
  @DisplayName("Hovering a region by its id moves the cursor onto it and marks it hovered")
  void hoveringARegionMarksItHovered() {
    openPauseScreen();

    GuiHoverResult hovered = CLIENT.gui().hover(target(By.id(ENABLED_REGION_ID)));
    Assertions.assertTrue(hovered.accepted(), hovered.toString());

    GuiWidget region = widgetById(CLIENT.state().guiGet(), ENABLED_REGION_ID);
    Assertions.assertTrue(region.hovered(), region.toString());
    double centerX = ClientScenarios.GUI_REGION_X + ClientScenarios.GUI_REGION_WIDTH / 2.0d;
    Assertions.assertEquals(
        centerX, CLIENT.state().screenGet().cursor().x(), CURSOR_TOLERANCE_PIXELS);
  }

  @Test
  @DisplayName("A click by the region label reaches the screen, which stays open")
  void clickingARegionByTextIsAccepted() {
    openPauseScreen();

    GuiClickResult clicked =
        CLIENT.gui().click(target(By.text(ClientScenarios.ENABLED_GUI_REGION_TEXT)));

    Assertions.assertTrue(clicked.accepted(), clicked.toString());
    Assertions.assertEquals(
        Optional.of(PAUSE_SCREEN_ID), clicked.screenAfter().orElseThrow().id(), clicked.toString());
  }

  @Test
  @DisplayName("A click on a disabled region is refused")
  void clickingADisabledRegionIsRefused() {
    openPauseScreen();

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class,
            () -> CLIENT.gui().click(target(By.id(DISABLED_REGION_ID))));

    Assertions.assertEquals(Optional.of(ApiErrorCode.POLICY_DENIED), refused.errorCode());
  }
}
