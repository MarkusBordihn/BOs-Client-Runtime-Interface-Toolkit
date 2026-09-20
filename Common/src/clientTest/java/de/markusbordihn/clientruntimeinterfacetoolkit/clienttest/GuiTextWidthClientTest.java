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

import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiWidget;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class GuiTextWidthClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String PARAMETER_KEY = "key";

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static StateGuiGetResult pauseScreen() {
    assumeInputScenario();
    closeOpenScreen();
    CLIENT.input().key(Parameters.of(PARAMETER_KEY, KeyNames.KEY_ESCAPE));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));

    StateGuiGetResult gui = CLIENT.state().guiGet();
    Assertions.assertTrue(gui.available(), gui.toString());
    Assertions.assertFalse(gui.widgets().isEmpty(), gui.toString());

    return gui;
  }

  private static List<GuiWidget> labelledWidgets(StateGuiGetResult gui) {
    return gui.widgets().stream().filter(widget -> !label(widget).isBlank()).toList();
  }

  private static String label(GuiWidget widget) {
    return widget.text().orElse("");
  }

  private static String describe(GuiWidget widget) {
    return widget.id().orElseGet(widget::className) + " \"" + label(widget) + "\"";
  }

  private static void closeOpenScreen() {
    if (!CLIENT.state().screenGet().screen().open()) {
      return;
    }

    try {
      CLIENT.gui().close();
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }

    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  @AfterEach
  void leaveEveryScreenClosed() {
    if (!ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      return;
    }

    closeOpenScreen();
  }

  @Test
  @DisplayName("A widget reports a text width if and only if it carries a label")
  void textWidthFollowsTheLabel() {
    StateGuiGetResult gui = pauseScreen();

    Assertions.assertFalse(labelledWidgets(gui).isEmpty(), gui.toString());

    for (GuiWidget widget : gui.widgets()) {
      if (label(widget).isBlank()) {
        Assertions.assertEquals(0L, widget.textWidth(), describe(widget));
      } else {
        Assertions.assertTrue(widget.textWidth() > 0L, describe(widget));
      }
    }
  }

  @Test
  @DisplayName("No label of the pause screen overflows the widget that carries it")
  void noLabelOverflowsItsWidget() {
    for (GuiWidget widget : labelledWidgets(pauseScreen())) {
      Assertions.assertTrue(
          widget.textWidth() <= widget.bounds().width(),
          "The label of "
              + describe(widget)
              + " is "
              + widget.textWidth()
              + " pixels wide and overflows its "
              + widget.bounds().width()
              + " pixels.");
    }
  }

  @Test
  @DisplayName("Two readings of the same screen report the same text widths")
  void textWidthIsStableBetweenTwoReadings() {
    List<GuiWidget> first = labelledWidgets(pauseScreen());
    List<GuiWidget> second = labelledWidgets(CLIENT.state().guiGet());

    Assertions.assertEquals(
        first.stream().map(GuiTextWidthClientTest::describe).toList(),
        second.stream().map(GuiTextWidthClientTest::describe).toList());
    Assertions.assertEquals(
        first.stream().map(GuiWidget::textWidth).toList(),
        second.stream().map(GuiWidget::textWidth).toList());
  }

  @Test
  @DisplayName("An open screen is read from a drawn frame and keeps every widget inside it")
  void openScreenIsReadFromADrawnFrame() {
    StateGuiGetResult gui = pauseScreen();

    Assertions.assertTrue(gui.frameObserved(), gui.toString());

    for (GuiWidget widget : gui.widgets()) {
      Assertions.assertFalse(widget.clipped(), describe(widget));
    }
  }
}
