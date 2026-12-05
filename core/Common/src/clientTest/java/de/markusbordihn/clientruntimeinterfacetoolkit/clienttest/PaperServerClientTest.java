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
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.MultiplayerConsent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Entity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiClickResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Profile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.RegisterExtension;

@EnabledIfSystemProperty(named = PaperTestServer.SERVER_JAR_PROPERTY, matches = ".+")
@Timeout(value = 6, unit = TimeUnit.MINUTES)
class PaperServerClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final Duration STATUS_TIMEOUT = Duration.ofSeconds(30);
  private static final Duration SERVER_OUTPUT_TIMEOUT = Duration.ofSeconds(30);
  private static final String MARKER_MOTD = "§6Toolkit §rtest " + MultiplayerConsent.MARKER;
  private static final String COOP_CONTROL = ToolkitCapability.COOP_CONTROL.capability().id();
  private static final String WORLD_SETUP = ToolkitCapability.WORLD_SETUP.capability().id();
  private static final String PLAYER_ENTITY = "minecraft:player";
  private static final String CHEST_BLOCK = "minecraft:chest";
  private static final String DIAMOND_ITEM = "minecraft:diamond";
  private static final String CONTAINER_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.inventory.ContainerScreen";
  private static final int CHEST_DISTANCE_BLOCKS = 2;
  private static final int STORED_DIAMOND_COUNT = 5;
  private static final int FIRST_HOTBAR_SLOT = 0;
  private static final int FIRST_HOTBAR_CHEST_MENU_SLOT = 54;
  private static final double BLOCK_CENTER_OFFSET = 0.5;
  private static final double BLOCK_CENTER_TOLERANCE = 0.1;

  private static String playerName() {
    return CLIENT.state().profileGet().profile().orElseThrow().name();
  }

  private static void joinOnABlockCenter(PaperTestServer server) {
    CLIENT.joinServer(server.address());
    Position spawn = CLIENT.state().playerGet().player().orElseThrow().position();
    double x = Math.floor(spawn.x()) + BLOCK_CENTER_OFFSET;
    double z = Math.floor(spawn.z()) + BLOCK_CENTER_OFFSET;
    server.runConsoleCommand("tp " + playerName() + " " + x + " " + spawn.y() + " " + z);
    CLIENT.await(Until.positionWithin(x, spawn.y(), z, BLOCK_CENTER_TOLERANCE));
  }

  private static String pluginConfig(List<String> allowedPlayers) {
    StringBuilder config =
        new StringBuilder()
            .append(CooperationConfigKey.COOPERATION_ENABLED.wireName())
            .append(": true\n")
            .append(CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE.wireName())
            .append(": true\n")
            .append(CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS.wireName())
            .append(":");
    if (allowedPlayers.isEmpty()) {
      config.append(" []");
    }
    for (String allowedPlayer : allowedPlayers) {
      config.append("\n  - ").append(allowedPlayer);
    }

    return config.append("\n").toString();
  }

  private static StatusGetResult awaitStatus(Predicate<StatusGetResult> condition, String expected) {
    Instant deadline = Instant.now().plus(STATUS_TIMEOUT);
    StatusGetResult status = CLIENT.api().status().get();
    while (!condition.test(status) && Instant.now().isBefore(deadline)) {
      CLIENT.await(Until.ticksElapsed(2L));
      status = CLIENT.api().status().get();
    }

    Assertions.assertTrue(condition.test(status), expected + ", status: " + status);
    return status;
  }

  private static Predicate<StatusGetResult> consentIs(MultiplayerConsentSource source) {
    return status -> source.wireName().equals(status.multiplayerConsent());
  }

  static void lookAtTheGroundAhead(GameClient client) {
    Position position = client.state().playerGet().player().orElseThrow().position();
    client.lookAt(
        (int) Math.floor(position.x()),
        (int) Math.floor(position.y()) - 1,
        (int) Math.floor(position.z()) + 2);
  }

  private static void assertControlAccepted() {
    Assertions.assertDoesNotThrow(() -> lookAtTheGroundAhead(CLIENT));
    Assertions.assertDoesNotThrow(() -> CLIENT.state().entitiesGet());
  }

  @Test
  @DisplayName("A server on this machine is allowed even when its Paper plugin grants nothing")
  void loopbackServerIsAllowedWithoutAGrant() throws IOException {
    String playerName = playerName();
    try (PaperTestServer server = PaperTestServer.startWithPlugin(pluginConfig(List.of()))) {
      joinOnABlockCenter(server);
      server.awaitOutput(
          Pattern.compile("Cooperation: " + Pattern.quote(playerName) + " is granted nothing"),
          SERVER_OUTPUT_TIMEOUT);

      StatusGetResult status =
          awaitStatus(
              consentIs(MultiplayerConsentSource.LOOPBACK_SERVER), "Consent by the loopback server");
      Assertions.assertFalse(status.cooperation().granted(), status.toString());
      assertControlAccepted();
      CLIENT.leaveWorld();
    }
  }

  @Test
  @DisplayName("A server whose formatted MOTD shows the marker is allowed without the plugin")
  void markerInTheMotdIsConsent() throws IOException {
    try (PaperTestServer server = PaperTestServer.startWithoutPlugin(MARKER_MOTD)) {
      joinOnABlockCenter(server);

      awaitStatus(consentIs(MultiplayerConsentSource.SERVER_MARKER), "Consent by the MOTD marker");
      assertControlAccepted();
      CLIENT.leaveWorld();
    }
  }

  @Test
  @DisplayName("A player the Paper plugin lists is granted control until the grant is revoked")
  void listedPlayerIsGrantedControlUntilRevoked() throws IOException {
    String playerName = playerName();
    try (PaperTestServer server =
        PaperTestServer.startWithPlugin(pluginConfig(List.of(playerName)))) {
      joinOnABlockCenter(server);

      StatusGetResult granted =
          awaitStatus(status -> status.cooperation().granted(), "A grant by the Paper plugin");
      Assertions.assertEquals(
          MultiplayerConsentSource.SERVER_GRANT.wireName(), granted.multiplayerConsent());
      Assertions.assertTrue(granted.cooperation().capabilities().contains(COOP_CONTROL));
      Assertions.assertFalse(granted.cooperation().capabilities().contains(WORLD_SETUP));
      assertControlAccepted();
      Assertions.assertEquals(
          "minecraft:overworld", CLIENT.state().serverPlayerGet().dimension());

      CommandFailedException refused =
          Assertions.assertThrows(
              CommandFailedException.class, () -> CLIENT.run(CoopTimeCommandHandler.COMMAND));
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.CAPABILITY_UNAVAILABLE), refused.errorCode(), refused.getMessage());

      server.runConsoleCommand(Constants.MOD_ID + " revoke " + playerName);
      StatusGetResult revoked =
          awaitStatus(status -> !status.cooperation().granted(), "The revoked grant");
      Assertions.assertEquals(
          MultiplayerConsentSource.LOOPBACK_SERVER.wireName(), revoked.multiplayerConsent());
      CLIENT.leaveWorld();
    }
  }

  @Test
  @DisplayName("A player alone on a Paper server stores items in a chest the server keeps")
  void playerAloneOnTheServerStoresItemsInAChest() throws IOException {
    Profile profile = CLIENT.state().profileGet().profile().orElseThrow();
    try (PaperTestServer server =
        PaperTestServer.startWithPlugin(pluginConfig(List.of(profile.name())))) {
      joinOnABlockCenter(server);
      awaitStatus(status -> status.cooperation().granted(), "A grant by the Paper plugin");

      server.runConsoleCommand("list");
      server.awaitOutput(
          Pattern.compile(
              "There are 1 of a max of \\d+ players online: " + Pattern.quote(profile.name())),
          SERVER_OUTPUT_TIMEOUT);
      List<Entity> otherPlayers =
          CLIENT.state().entitiesGet().entities().stream()
              .filter(entity -> PLAYER_ENTITY.equals(entity.type()))
              .filter(entity -> !profile.uuid().equals(entity.uuid()))
              .toList();
      Assertions.assertEquals(List.of(), otherPlayers);

      Position position = CLIENT.state().playerGet().player().orElseThrow().position();
      int x = (int) Math.floor(position.x()) + CHEST_DISTANCE_BLOCKS;
      int y = (int) Math.floor(position.y());
      int z = (int) Math.floor(position.z());
      String chestPosition = x + " " + y + " " + z;
      server.runConsoleCommand("clear " + profile.name());
      server.runConsoleCommand("setblock " + chestPosition + " minecraft:air");
      server.runConsoleCommand("setblock " + chestPosition + " " + CHEST_BLOCK);
      server.runConsoleCommand(
          "give " + profile.name() + " " + DIAMOND_ITEM + " " + STORED_DIAMOND_COUNT);
      CLIENT.await(Until.blockState(x, y, z, CHEST_BLOCK));
      CLIENT.await(Until.itemInSlot(FIRST_HOTBAR_SLOT, DIAMOND_ITEM, STORED_DIAMOND_COUNT));

      CLIENT.openBlockScreen(x, y, z, Until.screenInstanceOf(CONTAINER_SCREEN_CLASS));
      GuiClickResult clicked =
          CLIENT
              .gui()
              .click(
                  Parameters.of()
                      .with("target", By.slot(FIRST_HOTBAR_CHEST_MENU_SLOT).asTarget())
                      .withStrings("modifiers", List.of(KeyModifier.SHIFT.wireName())));
      Assertions.assertTrue(clicked.accepted(), clicked.toString());
      CLIENT.await(Until.itemInSlot(FIRST_HOTBAR_SLOT, ItemStackSnapshot.AIR_ITEM));
      CLIENT.closeAllScreens();

      server.runConsoleCommand("data get block " + chestPosition + " Items");
      String chestItems =
          server.awaitOutput(
              Pattern.compile("has the following block data: (.*)"), SERVER_OUTPUT_TIMEOUT);
      Assertions.assertTrue(
          chestItems.contains("\"" + DIAMOND_ITEM + "\"")
              && chestItems.contains("count: " + STORED_DIAMOND_COUNT),
          chestItems);
      CLIENT.leaveWorld();
    }
  }
}
