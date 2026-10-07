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
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EnabledIfCommand;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EnabledIfModLoaded;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeProbe;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class StatusClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final int BURST_REQUEST_COUNT = 100;
  private static final String MINECRAFT_MOD_ID = "minecraft";
  private static final String MISSING_MOD_ID = "client_test_missing_mod";
  private static final String MISSING_COMMAND = "client_test.missing";

  private static List<String> capabilityIds(JsonValue status) {
    return status.list("capabilities").stream().map(capability -> capability.string("id")).toList();
  }

  @Test
  @DisplayName("TC-004 Status at the main menu reports no world and no player")
  void statusAtMainMenuReportsMenuMode() {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");

    JsonValue status = CLIENT.status();
    Assumptions.assumeTrue(
        ConnectionMode.MENU.name().equals(status.string("connectionMode")),
        "The running client is not at the main menu.");

    Assertions.assertEquals(ApiVersion.CURRENT, status.string("apiVersion"));
    Assertions.assertEquals(CLIENT.session().loader(), status.string("loader"));
    Assertions.assertFalse(status.flag("worldLoaded"));
    Assertions.assertFalse(status.flag("playerAvailable"));
    Assertions.assertTrue(
        capabilityIds(status).contains(ToolkitCapability.STATE_CLIENT.capability().id()),
        "The client state capability is not offered at the main menu.");
  }

  @Test
  @DisplayName("Status confirms the loader and versions announced by the session file")
  void statusConfirmsAnnouncedVersions() {
    JsonValue status = CLIENT.status();
    SessionFile session = CLIENT.session();

    Assertions.assertEquals(session.apiVersion(), status.string("apiVersion"));
    Assertions.assertEquals(session.toolkitVersion(), status.string("toolkitVersion"));
    Assertions.assertEquals(session.minecraftVersion(), status.string("minecraftVersion"));
    Assertions.assertEquals(session.loader(), status.string("loader"));
  }

  @Test
  @DisplayName("Status lists the toolkit and the game among the loaded mods")
  void statusListsLoadedMods() {
    List<String> mods = CLIENT.status().get("mods").asStringList();

    Assertions.assertTrue(mods.contains(Constants.MOD_ID), mods::toString);
    Assertions.assertTrue(mods.contains(MINECRAFT_MOD_ID), mods::toString);
    Assertions.assertFalse(mods.contains(MISSING_MOD_ID), mods::toString);
  }

  @Test
  @EnabledIfModLoaded({Constants.MOD_ID, MINECRAFT_MOD_ID})
  @EnabledIfCommand("status.get")
  @DisplayName("A test whose mods are loaded and whose command is offered runs")
  void metRequirementsLetTheTestRun() {
    Assertions.assertTrue(CLIENT.isModLoaded(Constants.MOD_ID));
    Assertions.assertTrue(CLIENT.offersCommand("status.get"));
  }

  @Test
  @EnabledIfModLoaded(MISSING_MOD_ID)
  @DisplayName("A test requiring a mod the client lacks is skipped")
  void missingModSkipsTheTest() {
    Assertions.fail("The test ran although " + MISSING_MOD_ID + " is not loaded.");
  }

  @Test
  @EnabledIfCommand(MISSING_COMMAND)
  @DisplayName("A test requiring a command the client lacks is skipped")
  void missingCommandSkipsTheTest() {
    Assertions.fail("The test ran although " + MISSING_COMMAND + " is not offered.");
  }

  @Test
  @DisplayName("Status reports the test profile the run pinned")
  void statusReportsTheTestProfile() {
    Assertions.assertEquals("test", CLIENT.status().string("runtimeProfile"), "runtime_profile");
  }

  @Test
  @DisplayName("Status reports a client the run is allowed to drive")
  void statusReportsFullControlAccess() {
    JsonValue status = CLIENT.status();

    Assertions.assertEquals("full", status.string("controlAccess"), "control_access");
    Assertions.assertTrue(
        capabilityIds(status).contains(ToolkitCapability.INPUT_KEY.capability().id()),
        "The key input capability is not offered to a run that drives the client.");
  }

  @Test
  @DisplayName("Status never carries the session secret over the wire")
  void statusNeverCarriesSessionSecret() {
    Assertions.assertFalse(CLIENT.status().toJson().contains(CLIENT.session().secret()));
  }

  @Test
  @DisplayName("TC-010 A request burst is rate limited while the session stays open")
  void requestBurstIsRateLimited() {
    try (RuntimeProbe probe = RuntimeProbe.authenticated(CLIENT.session())) {
      Assertions.assertEquals("auth.ok", probe.receive().string("type"));

      for (int i = 0; i < BURST_REQUEST_COUNT; i++) {
        probe.sendRequest("burst-" + i, CommandContracts.STATUS.command());
      }

      boolean rateLimited = false;
      for (int i = 0; i < BURST_REQUEST_COUNT; i++) {
        JsonValue message = probe.receive();
        if ("error".equals(message.string("type"))) {
          Assertions.assertEquals(
              ApiErrorCode.RATE_LIMITED.name(), message.get("error").string("code"));
          rateLimited = true;
        }
      }

      Assertions.assertTrue(
          rateLimited, BURST_REQUEST_COUNT + " requests in a burst were not rate limited.");
      Assertions.assertTrue(probe.isOpen());
    }
  }
}
