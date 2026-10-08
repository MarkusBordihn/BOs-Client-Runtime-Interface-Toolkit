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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ClientScenario;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ScenarioSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.SessionRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Hotbar;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Inventory;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Profile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateHotbarGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateProfileGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class LocalStateClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

  private static final String PARAMETER_INCLUDE = "include";
  private static final String SECTION_INVENTORY = "inventory";
  private static final String UNKNOWN_PLAYER_LIST_COMMAND = "state.players.list";

  private static final Set<String> DOCUMENTED_CAPABILITIES =
      ToolkitCapability.ALL.stream().map(capability -> capability.id()).collect(Collectors.toSet());
  private static final List<String> BUNDLED_SECTIONS =
      List.of("player", "hotbar", SECTION_INVENTORY, "target", "world", "profile");
  private static final Map<String, String> BUNDLED_SECTION_COMMANDS =
      Map.of(
          "player",
          StateApi.COMMAND_PLAYER_GET,
          "hotbar",
          StateApi.COMMAND_HOTBAR_GET,
          SECTION_INVENTORY,
          StateApi.COMMAND_INVENTORY_GET,
          "profile",
          StateApi.COMMAND_PROFILE_GET,
          "world",
          StateApi.COMMAND_WORLD_GET);

  private static final int SESSIONS_HELD_BY_THE_EXTENSION = 1;
  private static final int PARALLEL_READER_COUNT =
      SessionRegistry.MAX_SESSIONS - SESSIONS_HELD_BY_THE_EXTENSION;

  private static final Duration PARALLEL_READER_DURATION = Duration.ofSeconds(5);
  private static final Duration READER_SHUTDOWN_TIMEOUT = Duration.ofSeconds(30);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration FIRST_CAPTURE_TIMEOUT = Duration.ofMinutes(2);
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration SKIN_TIMEOUT = Duration.ofSeconds(15);

  private static void assumeMenu() {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");
    assumeConnectionMode(ConnectionMode.MENU);
  }

  private static void assumeConnectionMode(ConnectionMode expected) {
    Assumptions.assumeTrue(
        expected.name().equals(StatusGetResult.from(CLIENT.status()).connectionMode()),
        "The running client is not in " + expected.name() + " mode.");
  }

  private static void assumeWorldLoaded() {
    if (!ClientScenarios.isRequested()) {
      Assumptions.assumeTrue(
          StatusGetResult.from(CLIENT.status()).worldLoaded(),
          "The running client has no world loaded.");
      return;
    }

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static void assumeTheLocalPlayerMayChange() {
    ClientScenario scenario = ClientScenarios.requested();
    Assumptions.assumeFalse(
        ClientScenarios.isRequested() && !scenario.observableChanges(),
        "The " + scenario.id() + " scenario keeps the local player still.");
  }

  private static void assertUnavailableShape(
      boolean available, Optional<?> payload, String scope, String section) {
    Assertions.assertFalse(available, section);
    Assertions.assertEquals(Optional.empty(), payload, section);
    Assertions.assertEquals(SubjectScope.SELF.name(), scope, section);
  }

  private static void assertScenarioHotbar(StateHotbarGetResult result, ClientScenario scenario) {
    Assertions.assertTrue(result.available(), "The scenario client has no world loaded yet.");

    Hotbar hotbar = result.hotbar().orElseThrow();
    Assertions.assertEquals(scenario.selectedSlot(), hotbar.selectedSlot(), "Selected slot");

    Map<Long, ScenarioSlot> placed = new HashMap<>();
    for (ScenarioSlot slot : scenario.hotbar()) {
      placed.put((long) slot.slot(), slot);
    }

    Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, hotbar.slots().size());
    for (ItemStack described : hotbar.slots()) {
      ScenarioSlot expected = placed.get(described.slot());
      String slotName = "Slot " + described.slot();
      if (expected == null) {
        Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, described.item(), slotName);
        continue;
      }

      Assertions.assertEquals(expected.item(), described.item(), slotName);
      Assertions.assertEquals(expected.count(), described.count(), slotName);
    }
  }

  private static Optional<StatePlayerGetResult> pollPlayerState(
      Predicate<StatePlayerGetResult> condition) throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT.toMillis();
    while (System.currentTimeMillis() < deadline) {
      StatePlayerGetResult result = CLIENT.state().playerGet();
      if (result.available() && condition.test(result)) {
        return Optional.of(result);
      }

      Thread.sleep(POLL_INTERVAL.toMillis());
    }

    return Optional.empty();
  }

  private static StatePlayerGetResult requireObservedChange(
      Optional<StatePlayerGetResult> changed, String missingChange) {
    if (ClientScenarios.requested().observableChanges()) {
      Assertions.assertTrue(changed.isPresent(), missingChange);
    } else {
      Assumptions.assumeTrue(
          changed.isPresent(),
          missingChange + " Only a scenario that acts on its own moves the client by itself.");
    }

    return changed.orElseThrow();
  }

  private static long readUntilStoppedInAnOwnSession(
      CountDownLatch startSignal, AtomicBoolean stopped) throws Exception {
    startSignal.await();

    long readCount = 0L;
    try (GameClient reader = CLIENT.openSession()) {
      while (!stopped.get()) {
        StatePlayerGetResult result = reader.state().playerGet();
        if (result.available()) {
          Player player = result.player().orElseThrow();

          Assertions.assertTrue(result.sequence() > 0L, result.toString());
          Assertions.assertTrue(player.vitals().maxHealth() > 0.0d, result.toString());
          Assertions.assertTrue(Math.abs(player.rotation().yaw()) <= 180.0d, result.toString());
        }
        readCount++;
      }
    }

    return readCount;
  }

  @Test
  @DisplayName("TC-005 At the main menu player and hotbar answer with the unavailable shape")
  void stateIsUnavailableAtTheMenu() {
    assumeMenu();
    CLIENT.await(FIRST_CAPTURE_TIMEOUT, Until.sequenceAbove(0L));

    StatePlayerGetResult player = CLIENT.state().playerGet();
    assertUnavailableShape(player.available(), player.player(), player.scope(), "player");

    StateHotbarGetResult hotbar = CLIENT.state().hotbarGet();
    assertUnavailableShape(hotbar.available(), hotbar.hotbar(), hotbar.scope(), "hotbar");
  }

  @Test
  @DisplayName("TC-005 At the main menu the profile carries the session user without a skin URL")
  void profileIsAvailableAtTheMenu() {
    assumeMenu();
    CLIENT.await(FIRST_CAPTURE_TIMEOUT, Until.sequenceAbove(0L));

    StateProfileGetResult result = CLIENT.state().profileGet();
    Assertions.assertTrue(result.available(), result.toString());
    Assertions.assertEquals(SubjectScope.SELF.name(), result.scope());

    Profile profile = result.profile().orElseThrow();
    Assertions.assertFalse(profile.name().isBlank());
    Assertions.assertDoesNotThrow(() -> UUID.fromString(profile.uuid()));
    Assertions.assertEquals(Optional.empty(), profile.skin().url(), profile.toString());
    Assertions.assertEquals(SkinModel.CLASSIC.wireName(), profile.skin().model());
  }

  @Test
  @DisplayName("TC-006 In a world the player state carries position, rotation, vitals and movement")
  void playerStateIsAvailableInAWorld() {
    assumeWorldLoaded();

    StatePlayerGetResult result = CLIENT.state().playerGet();
    Assertions.assertTrue(result.available());
    Assertions.assertTrue(result.sequence() > 0L);
    Assertions.assertTrue(result.gameTick().orElseThrow() >= 0L);

    Player player = result.player().orElseThrow();
    Assertions.assertTrue(Math.abs(player.rotation().yaw()) <= 180.0d, result.toString());
    Assertions.assertTrue(Math.abs(player.rotation().pitch()) <= 90.0d, result.toString());
    Assertions.assertTrue(player.vitals().maxHealth() > 0.0d, result.toString());
    Assertions.assertTrue(player.dimension().contains(":"), result.toString());
    Assertions.assertFalse(player.gameMode().isBlank(), result.toString());
  }

  @Test
  @DisplayName("TC-006 The hotbar always carries nine slots and the selected slot")
  void hotbarCarriesNineSlots() {
    assumeWorldLoaded();

    Hotbar hotbar = CLIENT.state().hotbarGet().hotbar().orElseThrow();
    Assertions.assertTrue(
        hotbar.selectedSlot() >= 0L && hotbar.selectedSlot() < HotbarSnapshot.SLOT_COUNT);
    Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, hotbar.slots().size());

    for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      ItemStack described = hotbar.slots().get(slot);

      Assertions.assertEquals(slot, described.slot());
      Assertions.assertTrue(described.item().contains(":"), described.toString());
    }
  }

  @Test
  @DisplayName("TC-006 The hotbar reports exactly the items the client test scenario placed")
  void hotbarReportsTheScenarioItems() {
    ClientScenario scenario = ClientScenarios.HOTBAR;
    Assumptions.assumeTrue(
        scenario.equals(ClientScenarios.requested()),
        "The hotbar client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.HOTBAR.id());
    assumeWorldLoaded();

    List<Until> placed = new ArrayList<>();
    placed.add(Until.hotbarSlot(scenario.selectedSlot()));
    for (ScenarioSlot slot : scenario.hotbar()) {
      placed.add(Until.itemInSlot(slot.slot(), slot.item(), slot.count()));
    }

    CLIENT.await(SCENARIO_TIMEOUT, placed.toArray(Until[]::new));

    assertScenarioHotbar(CLIENT.state().hotbarGet(), scenario);
  }

  @Test
  @DisplayName("TC-006 The inventory carries forty one slots, the cursor and the selected slot")
  void inventoryCarriesEverySlot() {
    assumeWorldLoaded();

    Inventory inventory = CLIENT.state().inventoryGet().inventory().orElseThrow();
    Assertions.assertTrue(
        inventory.selectedSlot() >= 0L && inventory.selectedSlot() < HotbarSnapshot.SLOT_COUNT);
    Assertions.assertEquals(InventorySnapshot.SLOT_COUNT, inventory.slots().size());

    for (int slot = 0; slot < InventorySnapshot.SLOT_COUNT; slot++) {
      ItemStack described = inventory.slots().get(slot);

      Assertions.assertEquals(slot, described.slot());
      Assertions.assertTrue(described.item().contains(":"), described.toString());
    }

    Assertions.assertEquals(
        InventorySnapshot.CURSOR_SLOT, inventory.cursor().slot(), inventory.toString());
  }

  @Test
  @DisplayName("TC-006 Two inventory reads in a row are both answered in full")
  void twoInventoryReadsAreBothAnswered() {
    assumeWorldLoaded();

    for (int read = 1; read <= 2; read++) {
      Inventory inventory = CLIENT.state().inventoryGet().inventory().orElseThrow();

      Assertions.assertEquals(
          InventorySnapshot.SLOT_COUNT, inventory.slots().size(), "Read " + read);
    }
  }

  @Test
  @DisplayName("TC-006 A bundled read answers the same sections as the single commands")
  void bundledReadMatchesTheSingleCommands() {
    assumeWorldLoaded();

    JsonValue bundle =
        CLIENT.run(
            StateApi.COMMAND_GET, Parameters.of().withStrings(PARAMETER_INCLUDE, BUNDLED_SECTIONS));
    Assertions.assertTrue(bundle.flag("available"), bundle.toString());

    JsonValue state = bundle.get("state");
    Assertions.assertEquals(Set.copyOf(BUNDLED_SECTIONS), Set.copyOf(state.names()));

    for (Map.Entry<String, String> section : BUNDLED_SECTION_COMMANDS.entrySet()) {
      JsonValue single = CLIENT.run(section.getValue());

      Assertions.assertEquals(
          Set.copyOf(single.get(section.getKey()).names()),
          Set.copyOf(state.get(section.getKey()).names()),
          section.getKey());
    }

    Assertions.assertEquals(
        InventorySnapshot.SLOT_COUNT, state.get(SECTION_INVENTORY).list("slots").size());
  }

  @Test
  @DisplayName("TC-006 A bundled read of an unknown section is refused")
  void bundledReadOfAnUnknownSectionIsRefused() {
    CommandFailedException failure =
        Assertions.assertThrows(
            CommandFailedException.class,
            () ->
                CLIENT.run(
                    StateApi.COMMAND_GET,
                    Parameters.of().withStrings(PARAMETER_INCLUDE, List.of("weather"))));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), failure.errorCode(), failure.getMessage());
  }

  @Test
  @DisplayName("TC-006 The first nine inventory slots repeat the hotbar the scenario placed")
  void inventoryRepeatsTheHotbar() {
    assumeWorldLoaded();

    List<ItemStack> hotbarSlots = CLIENT.state().hotbarGet().hotbar().orElseThrow().slots();
    List<ItemStack> inventorySlots =
        CLIENT.state().inventoryGet().inventory().orElseThrow().slots();

    for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      Assertions.assertEquals(
          hotbarSlots.get(slot).item(), inventorySlots.get(slot).item(), "Slot " + slot);
    }
  }

  @Test
  @DisplayName("TC-006 The profile carries the local name, a parsable UUID and the skin model")
  void profileCarriesNameAndUuid() {
    assumeWorldLoaded();

    StateProfileGetResult result = CLIENT.state().profileGet();
    Assertions.assertTrue(result.available());

    Profile profile = result.profile().orElseThrow();
    Assertions.assertFalse(profile.name().isBlank());
    Assertions.assertDoesNotThrow(() -> UUID.fromString(profile.uuid()));
    Assertions.assertTrue(
        Set.of(SkinModel.CLASSIC.wireName(), SkinModel.SLIM.wireName())
            .contains(profile.skin().model()),
        profile.toString());
  }

  @Test
  @DisplayName("TC-006 The reported skin URL resolves with HTTP 200")
  void skinUrlResolves() throws Exception {
    assumeWorldLoaded();

    Optional<String> skinUrl = CLIENT.state().profileGet().profile().orElseThrow().skin().url();
    Assumptions.assumeTrue(
        skinUrl.isPresent(), "The account of the running client has no custom skin.");

    HttpResponse<Void> response =
        HTTP_CLIENT.send(
            HttpRequest.newBuilder(URI.create(skinUrl.orElseThrow()))
                .timeout(SKIN_TIMEOUT)
                .GET()
                .build(),
            HttpResponse.BodyHandlers.discarding());

    Assertions.assertEquals(200, response.statusCode(), skinUrl.orElseThrow());
  }

  @Test
  @DisplayName("TC-007 A position change becomes visible under a newer sequence")
  void positionChangeBecomesVisible() throws InterruptedException {
    assumeWorldLoaded();
    assumeTheLocalPlayerMayChange();

    StatePlayerGetResult first = CLIENT.state().playerGet();
    Position firstPosition = first.player().orElseThrow().position();

    StatePlayerGetResult changed =
        requireObservedChange(
            pollPlayerState(
                result -> !firstPosition.equals(result.player().orElseThrow().position())),
            "The local player did not move within the observation window.");

    Assertions.assertTrue(changed.sequence() > first.sequence(), changed.toString());
  }

  @Test
  @DisplayName("TC-008 A health change becomes visible under a newer sequence")
  void healthChangeBecomesVisible() throws InterruptedException {
    assumeWorldLoaded();
    assumeTheLocalPlayerMayChange();

    StatePlayerGetResult first = CLIENT.state().playerGet();
    double firstHealth = first.player().orElseThrow().vitals().health();

    StatePlayerGetResult changed =
        requireObservedChange(
            pollPlayerState(
                result -> result.player().orElseThrow().vitals().health() != firstHealth),
            "The local player health did not change within the observation window.");

    Assertions.assertTrue(changed.sequence() > first.sequence(), changed.toString());
  }

  @Test
  @DisplayName("TC-009 In multiplayer only the documented read-only capabilities are offered")
  void multiplayerOffersOnlyDocumentedCapabilities() {
    assumeConnectionMode(ConnectionMode.MULTIPLAYER);

    StatusGetResult status = StatusGetResult.from(CLIENT.status());
    Set<String> offered =
        status.capabilities().stream()
            .map(capability -> capability.id())
            .collect(Collectors.toSet());

    Assertions.assertEquals(DOCUMENTED_CAPABILITIES, offered);
    Assertions.assertTrue(status.playerAvailable(), status.toString());

    StatePlayerGetResult player = CLIENT.state().playerGet();
    Assertions.assertTrue(player.available());
    Assertions.assertEquals(SubjectScope.SELF.name(), player.scope());

    CommandFailedException failure =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.run(UNKNOWN_PLAYER_LIST_COMMAND));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.UNKNOWN_COMMAND), failure.errorCode(), failure.getMessage());
  }

  @Test
  @DisplayName("TC-011 Parallel readers up to the session limit see consistent snapshots")
  void parallelReadersSeeConsistentSnapshots() throws Exception {
    assumeWorldLoaded();

    AtomicBoolean stopped = new AtomicBoolean();
    CountDownLatch startSignal = new CountDownLatch(1);
    ExecutorService readers = Executors.newFixedThreadPool(PARALLEL_READER_COUNT);
    List<Future<Long>> results = new ArrayList<>(PARALLEL_READER_COUNT);
    for (int reader = 0; reader < PARALLEL_READER_COUNT; reader++) {
      results.add(readers.submit(() -> readUntilStoppedInAnOwnSession(startSignal, stopped)));
    }

    startSignal.countDown();
    Thread.sleep(PARALLEL_READER_DURATION.toMillis());
    stopped.set(true);

    try {
      for (Future<Long> result : results) {
        Assertions.assertTrue(
            result.get(READER_SHUTDOWN_TIMEOUT.toSeconds(), TimeUnit.SECONDS) > 0L);
      }
    } finally {
      readers.shutdownNow();
    }
  }
}
