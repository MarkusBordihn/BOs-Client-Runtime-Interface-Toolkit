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

import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Window;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ScreenStateClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration GRAB_SAMPLE_INTERVAL = Duration.ofMillis(250);
  private static final int GRAB_SAMPLE_COUNT = 12;

  private static void assumeScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.requested().observableChanges(),
        "Only a scenario that acts on its own walks into a world and opens a screen there.");
  }

  private static Screen screen() {
    return CLIENT.state().screenGet().screen();
  }

  @Test
  @DisplayName("TC-011 At the menu the title screen is reported as a non container screen")
  void titleScreenIsReportedAtTheMenu() {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");

    Screen screen = screen();

    Assertions.assertTrue(screen.open(), screen.toString());
    Assertions.assertEquals(Optional.of(GameClient.TITLE_SCREEN_ID), screen.id());
    Assertions.assertEquals(Optional.of(false), screen.isContainerScreen());
  }

  @Test
  @DisplayName("TC-011 In a world the scenario client is observed without any screen open")
  void noScreenIsReportedInAWorld() {
    assumeScenario();

    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());

    Screen screen = screen();

    Assertions.assertFalse(screen.open(), screen.toString());
    Assertions.assertEquals(Optional.empty(), screen.id());
    Assertions.assertEquals(Optional.empty(), screen.isContainerScreen());
  }

  @Test
  @DisplayName("TC-011 In a world an open inventory is reported as a container screen")
  void containerScreenIsReportedInAWorld() {
    assumeScenario();

    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(INVENTORY_SCREEN_ID));

    Screen screen = screen();

    Assertions.assertEquals(Optional.of(true), screen.isContainerScreen());
    Assertions.assertEquals(Optional.of(false), screen.isPauseScreen());
    Assertions.assertFalse(screen.title().orElseThrow().isBlank(), screen.toString());
  }

  @Test
  @DisplayName("TC-011 An unattended scenario client never captures the desktop mouse")
  void mouseStaysFreeWhileTheScenarioRuns() throws InterruptedException {
    assumeScenario();

    for (int sample = 0; sample < GRAB_SAMPLE_COUNT; sample++) {
      Window window = CLIENT.state().screenGet().window();

      Assertions.assertFalse(window.mouseGrabbed(), window.toString());
      Thread.sleep(GRAB_SAMPLE_INTERVAL.toMillis());
    }
  }
}
