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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.OriginGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrantState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatusServiceTest {

  private static final Capability NEEDS_WORLD =
      new Capability(
          "world.query",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.WORLD,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  private final CapabilityRegistry registry = new CapabilityRegistry();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final OriginGrantService grantService = new OriginGrantService();

  private CoopGrantState grantState = CoopGrantState.NONE;
  private StatusService statusService;
  private String modVersion;
  private String minecraftVersion;
  private String loaderName;
  private List<String> loadedModIds;
  private List<String> modLoadingWarnings;

  @BeforeEach
  void setUp() {
    this.modVersion = Constants.MOD_VERSION;
    this.minecraftVersion = Constants.MINECRAFT_VERSION;
    this.loaderName = Constants.LOADER_NAME;
    this.loadedModIds = Constants.LOADED_MOD_IDS;
    this.modLoadingWarnings = Constants.MOD_LOADING_WARNINGS;
    Constants.MOD_VERSION = "0.1.0";
    Constants.MINECRAFT_VERSION = "1.21.11";
    Constants.LOADER_NAME = "fabric";
    Constants.LOADED_MOD_IDS = List.of("client_runtime_interface_toolkit", "minecraft");
    Constants.MOD_LOADING_WARNINGS = List.of();

    this.registry.register(ToolkitCapability.STATE_CLIENT.capability());
    this.registry.register(NEEDS_WORLD);
    this.statusService =
        new StatusService(
            this.registry,
            this.runtimeStateService,
            ToolkitConfig.DEFAULT,
            this.grantService,
            () -> this.grantState,
            () -> MultiplayerConsentSource.SERVER_MARKER);
  }

  @AfterEach
  void restoreConstants() {
    Constants.MOD_VERSION = this.modVersion;
    Constants.MINECRAFT_VERSION = this.minecraftVersion;
    Constants.LOADER_NAME = this.loaderName;
    Constants.LOADED_MOD_IDS = this.loadedModIds;
    Constants.MOD_LOADING_WARNINGS = this.modLoadingWarnings;
  }

  @Test
  @DisplayName("Status describes the runtime without a loaded world")
  void statusDescribesRuntimeWithoutWorld() {
    JsonObject status = this.statusService.status(ConnectionMode.MENU);

    Assertions.assertEquals(ApiVersion.CURRENT, status.get("apiVersion").getAsString());
    Assertions.assertEquals("0.1.0", status.get("toolkitVersion").getAsString());
    Assertions.assertEquals("1.21.11", status.get("minecraftVersion").getAsString());
    Assertions.assertEquals("fabric", status.get("loader").getAsString());
    Assertions.assertEquals(
        "[\"client_runtime_interface_toolkit\",\"minecraft\"]", status.get("mods").toString());
    Assertions.assertEquals("[]", status.get("modLoadingWarnings").toString());
    Assertions.assertEquals("attended", status.get("runtimeProfile").getAsString());
    Assertions.assertEquals("full", status.get("controlAccess").getAsString());
    Assertions.assertEquals("MENU", status.get("connectionMode").getAsString());
    Assertions.assertFalse(status.get("worldLoaded").getAsBoolean());
    Assertions.assertFalse(status.get("playerAvailable").getAsBoolean());
    Assertions.assertEquals("server_marker", status.get("multiplayerConsent").getAsString());
  }

  @Test
  @DisplayName("Status lists the mod loading warnings of the loader")
  void statusListsModLoadingWarnings() {
    Constants.MOD_LOADING_WARNINGS = List.of("Mod example uses the deprecated logoFile property");

    JsonObject status = this.statusService.status(ConnectionMode.MENU);

    Assertions.assertEquals(
        "[\"Mod example uses the deprecated logoFile property\"]",
        status.get("modLoadingWarnings").toString());
  }

  @Test
  @DisplayName("Status reports a loaded world in singleplayer and multiplayer")
  void statusReportsLoadedWorld() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    for (ConnectionMode connectionMode :
        new ConnectionMode[] {ConnectionMode.SINGLEPLAYER, ConnectionMode.MULTIPLAYER}) {
      JsonObject status = this.statusService.status(connectionMode);

      Assertions.assertEquals(connectionMode.name(), status.get("connectionMode").getAsString());
      Assertions.assertTrue(status.get("worldLoaded").getAsBoolean());
      Assertions.assertTrue(status.get("playerAvailable").getAsBoolean());
    }
  }

  @Test
  @DisplayName("A loaded world without a captured player still reports no player")
  void statusReportsMissingPlayerInLoadedWorld() {
    this.runtimeStateService.publish(
        RuntimeSnapshot.captured(
            ConnectionMode.SINGLEPLAYER,
            12L,
            null,
            null,
            ScreenSnapshot.CLOSED,
            SnapshotFixtures.window(),
            SnapshotFixtures.cursor()));

    JsonObject status = this.statusService.status(ConnectionMode.SINGLEPLAYER);

    Assertions.assertTrue(status.get("worldLoaded").getAsBoolean());
    Assertions.assertFalse(status.get("playerAvailable").getAsBoolean());
  }

  @Test
  @DisplayName("Only capabilities usable in the current mode are listed")
  void onlyUsableCapabilitiesAreListed() {
    Assertions.assertEquals(
        1, this.capabilities(this.statusService.status(ConnectionMode.MENU)).size());
    Assertions.assertEquals(
        2, this.capabilities(this.statusService.status(ConnectionMode.SINGLEPLAYER)).size());
  }

  @Test
  @DisplayName("Capability entry carries the discovery fields")
  void capabilityEntryCarriesDiscoveryFields() {
    JsonObject capability =
        this.capabilities(this.statusService.status(ConnectionMode.MENU)).get(0).getAsJsonObject();

    Assertions.assertEquals(
        ToolkitCapability.STATE_CLIENT.capability().id(), capability.get("id").getAsString());
    Assertions.assertEquals("1.0", capability.get("version").getAsString());
    Assertions.assertEquals(
        CapabilityStability.STABLE.wireName(), capability.get("stability").getAsString());
    Assertions.assertEquals(
        RequiredEnvironment.ANY.name(), capability.get("environment").getAsString());
    Assertions.assertEquals(SubjectScope.SELF.name(), capability.get("scope").getAsString());
  }

  @Test
  @DisplayName("Status carries the limits a harness sizes its decoder and its waits with")
  void statusCarriesFrameLimits() {
    JsonObject limits = this.statusService.status(ConnectionMode.MENU).getAsJsonObject("limits");

    Assertions.assertEquals(
        ToolkitConfig.MAX_TEXT_FRAME_BYTES, limits.get("maxTextFrameBytes").getAsInt());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.maxBinaryFrameBytes(), limits.get("maxBinaryFrameBytes").getAsInt());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.waitMaxTimeoutMillis(),
        limits.get("maxWaitTimeoutMillis").getAsInt());
  }

  @Test
  @DisplayName("Status never carries the session secret")
  void statusNeverCarriesSecret() {
    Assertions.assertFalse(this.statusService.status(ConnectionMode.MENU).has("secret"));
  }

  @Test
  @DisplayName("Status names every page that may read the client and until when")
  void statusNamesGrantedOrigins() {
    PairingRequest pairing = this.grantService.request("https://overlay.example").orElseThrow();
    OriginGrant grant =
        this.grantService
            .confirm(pairing.pairingId(), pairing.code(), "https://overlay.example")
            .orElseThrow();

    JsonObject granted =
        this.statusService
            .status(ConnectionMode.MENU)
            .getAsJsonArray("grantedOrigins")
            .get(0)
            .getAsJsonObject();

    Assertions.assertEquals("https://overlay.example", granted.get("origin").getAsString());
    Assertions.assertEquals(grant.expiresAt().toString(), granted.get("expiresAt").getAsString());
  }

  @Test
  @DisplayName("Status never carries a grant token")
  void statusNeverCarriesGrantToken() {
    PairingRequest pairing = this.grantService.request("https://overlay.example").orElseThrow();
    OriginGrant grant =
        this.grantService
            .confirm(pairing.pairingId(), pairing.code(), "https://overlay.example")
            .orElseThrow();

    Assertions.assertFalse(
        this.statusService.status(ConnectionMode.MENU).toString().contains(grant.token()));
  }

  @Test
  @DisplayName("Status reports the capabilities a server granted")
  void statusReportsServerGrant() {
    this.grantState = new CoopGrantState(true, "grant-2", 2, List.of("coop.control"), "");

    JsonObject cooperation =
        this.statusService.status(ConnectionMode.MULTIPLAYER).getAsJsonObject("cooperation");

    Assertions.assertTrue(cooperation.get("accepted").getAsBoolean());
    Assertions.assertTrue(cooperation.get("granted").getAsBoolean());
    Assertions.assertEquals("grant-2", cooperation.get("grantId").getAsString());
    Assertions.assertEquals(2, cooperation.get("grantNumber").getAsInt());
    Assertions.assertEquals(
        "coop.control", cooperation.getAsJsonArray("capabilities").get(0).getAsString());
  }

  @Test
  @DisplayName("Status names the reason a server withdrew its grant")
  void statusReportsRevocationReason() {
    this.grantState = new CoopGrantState(true, "", 1, List.of(), "The client left the server.");

    JsonObject cooperation =
        this.statusService.status(ConnectionMode.MENU).getAsJsonObject("cooperation");

    Assertions.assertFalse(cooperation.get("granted").getAsBoolean());
    Assertions.assertEquals(
        "The client left the server.", cooperation.get("revocationReason").getAsString());
  }

  private JsonArray capabilities(JsonObject status) {
    return status.getAsJsonArray("capabilities");
  }
}
