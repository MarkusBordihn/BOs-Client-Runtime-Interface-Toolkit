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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ClientScenario;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ScenarioSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ProfileStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LocalStateClientTest {

  private static final Set<String> DOCUMENTED_CAPABILITIES =
      ToolkitCapability.ALL.stream().map(Capability::id).collect(Collectors.toSet());
  private static final Map<String, String> BUNDLED_SECTION_COMMANDS =
      Map.of(
          "player", PlayerStateCommandHandler.COMMAND,
          "hotbar", HotbarStateCommandHandler.COMMAND,
          "inventory", InventoryStateCommandHandler.COMMAND,
          "profile", ProfileStateCommandHandler.COMMAND,
          "world", WorldStateCommandHandler.COMMAND);
  private static final int PARALLEL_READER_COUNT = 8;
  private static final long PARALLEL_READER_DURATION_MILLIS = 30_000L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long FIRST_CAPTURE_TIMEOUT_MILLIS = 120_000L;
  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long SCENARIO_POLL_INTERVAL_MILLIS = 500L;
  private static final long SKIN_TIMEOUT_SECONDS = 15L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static void assertUnavailableShape(JsonObject result, String payloadField) {
    Assertions.assertFalse(result.get("available").getAsBoolean(), result.toString());
    Assertions.assertTrue(result.get(payloadField).isJsonNull(), result.toString());
    Assertions.assertEquals(SubjectScope.SELF.name(), result.get("scope").getAsString());
  }

  private static float rotation(JsonObject player, String field) {
    return player.getAsJsonObject("rotation").get(field).getAsFloat();
  }

  private static float health(JsonObject result) {
    return result.getAsJsonObject("player").getAsJsonObject("vitals").get("health").getAsFloat();
  }

  private static void requireObservedChange(JsonObject changed, String missingChange) {
    if (ClientScenarios.requested().observableChanges()) {
      Assertions.assertNotNull(changed, missingChange);
      return;
    }

    Assumptions.assumeTrue(
        changed != null,
        missingChange + " Only a scenario that acts on its own moves the client by itself.");
  }

  private static void assertScenarioHotbar(JsonObject result, ClientScenario scenario) {
    Assertions.assertTrue(
        result.get("available").getAsBoolean(), "The scenario client has no world loaded yet.");

    JsonObject hotbar = result.getAsJsonObject("hotbar");
    Assertions.assertEquals(
        scenario.selectedSlot(), hotbar.get("selectedSlot").getAsInt(), "Selected slot");

    Map<Integer, ScenarioSlot> placed = new HashMap<>();
    for (ScenarioSlot slot : scenario.hotbar()) {
      placed.put(slot.slot(), slot);
    }

    JsonArray slots = hotbar.getAsJsonArray("slots");
    Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, slots.size());
    for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      JsonObject described = slots.get(slot).getAsJsonObject();
      ScenarioSlot expected = placed.get(slot);
      if (expected == null) {
        Assertions.assertEquals(
            ItemStackSnapshot.AIR_ITEM, described.get("item").getAsString(), "Slot " + slot);
        continue;
      }

      Assertions.assertEquals(expected.item(), described.get("item").getAsString(), "Slot " + slot);
      Assertions.assertEquals(expected.count(), described.get("count").getAsInt(), "Slot " + slot);
    }
  }

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  private static JsonObject include(String... sections) {
    JsonArray include = new JsonArray();
    for (String section : sections) {
      include.add(section);
    }
    JsonObject params = new JsonObject();
    params.add("include", include);

    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-005 At the main menu player and hotbar answer with the unavailable shape")
  void stateIsUnavailableAtTheMenu() throws IOException, InterruptedException {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");
    this.assumeConnectionMode(ConnectionMode.MENU);

    try (ClientWebSocket webSocket = this.openSession()) {
      this.awaitFirstCapture(webSocket);
      assertUnavailableShape(this.request(webSocket, PlayerStateCommandHandler.COMMAND), "player");
      assertUnavailableShape(this.request(webSocket, HotbarStateCommandHandler.COMMAND), "hotbar");
    }
  }

  @Test
  @DisplayName("TC-005 At the main menu the profile carries the session user without a skin URL")
  void profileIsAvailableAtTheMenu() throws IOException, InterruptedException {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");
    this.assumeConnectionMode(ConnectionMode.MENU);

    try (ClientWebSocket webSocket = this.openSession()) {
      this.awaitFirstCapture(webSocket);

      JsonObject result = this.request(webSocket, ProfileStateCommandHandler.COMMAND);
      Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());
      Assertions.assertEquals(SubjectScope.SELF.name(), result.get("scope").getAsString());

      JsonObject profile = result.getAsJsonObject("profile");
      Assertions.assertFalse(profile.get("name").getAsString().isBlank());
      Assertions.assertDoesNotThrow(() -> UUID.fromString(profile.get("uuid").getAsString()));
      Assertions.assertTrue(
          profile.getAsJsonObject("skin").get("url").isJsonNull(), profile.toString());
      Assertions.assertEquals(
          SkinModel.CLASSIC.wireName(), profile.getAsJsonObject("skin").get("model").getAsString());
    }
  }

  @Test
  @DisplayName("TC-006 In a world the player state carries position, rotation, vitals and movement")
  void playerStateIsAvailableInAWorld() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result = this.request(webSocket, PlayerStateCommandHandler.COMMAND);
      Assertions.assertTrue(result.get("available").getAsBoolean());
      Assertions.assertTrue(result.get("sequence").getAsLong() > 0L);
      Assertions.assertTrue(result.get("gameTick").getAsLong() >= 0L);

      JsonObject player = result.getAsJsonObject("player");
      Assertions.assertTrue(player.getAsJsonObject("position").has("x"));
      Assertions.assertTrue(Math.abs(rotation(player, "yaw")) <= 180.0f);
      Assertions.assertTrue(Math.abs(rotation(player, "pitch")) <= 90.0f);
      Assertions.assertTrue(player.getAsJsonObject("vitals").get("maxHealth").getAsFloat() > 0.0f);
      Assertions.assertTrue(player.getAsJsonObject("movement").has("onGround"));
      Assertions.assertTrue(player.get("dimension").getAsString().contains(":"));
      Assertions.assertFalse(player.get("gameMode").getAsString().isBlank());
    }
  }

  @Test
  @DisplayName("TC-006 The hotbar always carries nine slots and the selected slot")
  void hotbarCarriesNineSlots() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject hotbar =
          this.request(webSocket, HotbarStateCommandHandler.COMMAND).getAsJsonObject("hotbar");

      int selectedSlot = hotbar.get("selectedSlot").getAsInt();
      Assertions.assertTrue(selectedSlot >= 0 && selectedSlot < HotbarSnapshot.SLOT_COUNT);

      JsonArray slots = hotbar.getAsJsonArray("slots");
      Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, slots.size());
      for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
        JsonObject described = slots.get(slot).getAsJsonObject();
        Assertions.assertEquals(slot, described.get("slot").getAsInt());
        Assertions.assertTrue(described.get("item").getAsString().contains(":"));
      }
    }
  }

  @Test
  @DisplayName("TC-006 The hotbar reports exactly the items the client test scenario placed")
  void hotbarReportsTheScenarioItems() throws InterruptedException {
    ClientScenario scenario = ClientScenarios.HOTBAR;
    Assumptions.assumeTrue(
        scenario.equals(ClientScenarios.requested()),
        "The hotbar client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.HOTBAR.id());

    try (ClientWebSocket webSocket = this.openSession()) {
      long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
      AssertionError lastFailure;
      do {
        try {
          assertScenarioHotbar(
              this.request(webSocket, HotbarStateCommandHandler.COMMAND), scenario);
          return;
        } catch (AssertionError e) {
          lastFailure = e;
        }

        Thread.sleep(SCENARIO_POLL_INTERVAL_MILLIS);
      } while (System.currentTimeMillis() < deadline);

      throw lastFailure;
    }
  }

  @Test
  @DisplayName("TC-006 The inventory carries forty one slots, the cursor and the selected slot")
  void inventoryCarriesEverySlot() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result = this.request(webSocket, InventoryStateCommandHandler.COMMAND);
      Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

      JsonObject inventory = result.getAsJsonObject("inventory");
      int selectedSlot = inventory.get("selectedSlot").getAsInt();
      Assertions.assertTrue(selectedSlot >= 0 && selectedSlot < HotbarSnapshot.SLOT_COUNT);

      JsonArray slots = inventory.getAsJsonArray("slots");
      Assertions.assertEquals(InventorySnapshot.SLOT_COUNT, slots.size());
      for (int slot = 0; slot < InventorySnapshot.SLOT_COUNT; slot++) {
        JsonObject described = slots.get(slot).getAsJsonObject();
        Assertions.assertEquals(slot, described.get("slot").getAsInt());
        Assertions.assertTrue(
            described.get("item").getAsString().contains(":"), described.toString());
      }

      Assertions.assertEquals(
          InventorySnapshot.CURSOR_SLOT,
          inventory.getAsJsonObject("cursor").get("slot").getAsInt(),
          inventory.toString());
    }
  }

  @Test
  @DisplayName("TC-006 Two inventory reads in a row are both answered in full")
  void twoInventoryReadsAreBothAnswered() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      for (int read = 1; read <= 2; read++) {
        JsonObject result = this.request(webSocket, InventoryStateCommandHandler.COMMAND);

        Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());
        Assertions.assertEquals(
            InventorySnapshot.SLOT_COUNT,
            result.getAsJsonObject("inventory").getAsJsonArray("slots").size(),
            "Read " + read);
      }
    }
  }

  @Test
  @DisplayName("TC-006 A bundled read answers the same sections as the single commands")
  void bundledReadMatchesTheSingleCommands() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject bundle =
          this.request(
              webSocket,
              BundledStateCommandHandler.COMMAND,
              include("player", "hotbar", "inventory", "target", "world", "profile"));

      Assertions.assertTrue(bundle.get("available").getAsBoolean(), bundle.toString());
      JsonObject state = bundle.getAsJsonObject("state");
      Assertions.assertEquals(
          Set.of("player", "hotbar", "inventory", "target", "world", "profile"), state.keySet());
      for (Map.Entry<String, String> section : BUNDLED_SECTION_COMMANDS.entrySet()) {
        JsonObject single = this.request(webSocket, section.getValue());

        Assertions.assertEquals(
            single.getAsJsonObject(section.getKey()).keySet(),
            state.getAsJsonObject(section.getKey()).keySet(),
            section.getKey());
      }
      Assertions.assertEquals(
          InventorySnapshot.SLOT_COUNT,
          state.getAsJsonObject("inventory").getAsJsonArray("slots").size());
    }
  }

  @Test
  @DisplayName("TC-006 A bundled read of an unknown section is refused")
  void bundledReadOfAnUnknownSectionIsRefused() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      webSocket.sendRequest("bundle", BundledStateCommandHandler.COMMAND, include("weather"));

      JsonObject message = webSocket.receive();

      Assertions.assertEquals("error", message.get("type").getAsString(), message.toString());
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS.name(),
          message.getAsJsonObject("error").get("code").getAsString());
    }
  }

  @Test
  @DisplayName("TC-006 The first nine inventory slots repeat the hotbar the scenario placed")
  void inventoryRepeatsTheHotbar() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonArray hotbarSlots =
          this.request(webSocket, HotbarStateCommandHandler.COMMAND)
              .getAsJsonObject("hotbar")
              .getAsJsonArray("slots");
      JsonArray inventorySlots =
          this.request(webSocket, InventoryStateCommandHandler.COMMAND)
              .getAsJsonObject("inventory")
              .getAsJsonArray("slots");

      for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
        Assertions.assertEquals(
            hotbarSlots.get(slot).getAsJsonObject().get("item").getAsString(),
            inventorySlots.get(slot).getAsJsonObject().get("item").getAsString(),
            "Slot " + slot);
      }
    }
  }

  @Test
  @DisplayName("TC-006 The profile carries the local name, a parsable UUID and the skin model")
  void profileCarriesNameAndUuid() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result = this.request(webSocket, ProfileStateCommandHandler.COMMAND);
      Assertions.assertTrue(result.get("available").getAsBoolean());

      JsonObject profile = result.getAsJsonObject("profile");
      Assertions.assertFalse(profile.get("name").getAsString().isBlank());
      Assertions.assertDoesNotThrow(() -> UUID.fromString(profile.get("uuid").getAsString()));
      Assertions.assertTrue(
          Set.of(SkinModel.CLASSIC.wireName(), SkinModel.SLIM.wireName())
              .contains(profile.getAsJsonObject("skin").get("model").getAsString()));
    }
  }

  @Test
  @DisplayName("TC-006 The reported skin URL resolves with HTTP 200")
  void skinUrlResolves() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject profile =
          this.request(webSocket, ProfileStateCommandHandler.COMMAND).getAsJsonObject("profile");
      JsonElement skinUrl = profile.getAsJsonObject("skin").get("url");
      Assumptions.assumeFalse(
          skinUrl.isJsonNull(), "The account of the running client has no custom skin.");

      HttpResponse<Void> response =
          this.httpClient.send(
              HttpRequest.newBuilder(URI.create(skinUrl.getAsString()))
                  .timeout(Duration.ofSeconds(SKIN_TIMEOUT_SECONDS))
                  .GET()
                  .build(),
              HttpResponse.BodyHandlers.discarding());

      Assertions.assertEquals(200, response.statusCode(), skinUrl.getAsString());
    }
  }

  @Test
  @DisplayName("TC-007 A position change becomes visible under a newer sequence")
  void positionChangeBecomesVisible() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject first = this.request(webSocket, PlayerStateCommandHandler.COMMAND);
      JsonObject firstPosition = first.getAsJsonObject("player").getAsJsonObject("position");

      JsonObject changed =
          this.pollPlayerState(
              webSocket,
              result ->
                  !firstPosition.equals(
                      result.getAsJsonObject("player").getAsJsonObject("position")));

      requireObservedChange(
          changed, "The local player did not move within the observation window.");
      Assertions.assertTrue(
          changed.get("sequence").getAsLong() > first.get("sequence").getAsLong());
    }
  }

  @Test
  @DisplayName("TC-008 A health change becomes visible under a newer sequence")
  void healthChangeBecomesVisible() throws IOException, InterruptedException {
    this.assumeWorldLoaded();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject first = this.request(webSocket, PlayerStateCommandHandler.COMMAND);
      float firstHealth = health(first);

      JsonObject changed = this.pollPlayerState(webSocket, result -> health(result) != firstHealth);

      requireObservedChange(
          changed, "The local player health did not change within the observation window.");
      Assertions.assertTrue(
          changed.get("sequence").getAsLong() > first.get("sequence").getAsLong());
    }
  }

  @Test
  @DisplayName("TC-009 In multiplayer only the documented read-only capabilities are offered")
  void multiplayerOffersOnlyDocumentedCapabilities() throws IOException, InterruptedException {
    this.assumeConnectionMode(ConnectionMode.MULTIPLAYER);

    JsonObject status = this.requestStatus();
    Set<String> offered = new HashSet<>();
    for (JsonElement capability : status.getAsJsonArray("capabilities")) {
      offered.add(capability.getAsJsonObject().get("id").getAsString());
    }

    Assertions.assertEquals(DOCUMENTED_CAPABILITIES, offered);
    Assertions.assertTrue(status.get("playerAvailable").getAsBoolean());

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject player = this.request(webSocket, PlayerStateCommandHandler.COMMAND);
      Assertions.assertTrue(player.get("available").getAsBoolean());
      Assertions.assertEquals(SubjectScope.SELF.name(), player.get("scope").getAsString());

      webSocket.sendRequest("player-list", "state.players.list");
      JsonObject message = webSocket.receive();
      Assertions.assertEquals("error", message.get("type").getAsString());
      Assertions.assertEquals(
          ApiErrorCode.UNKNOWN_COMMAND.name(),
          message.getAsJsonObject("error").get("code").getAsString());
    }
  }

  @Test
  @DisplayName("TC-011 Eight parallel readers see consistent snapshots for thirty seconds")
  void parallelReadersSeeConsistentSnapshots() throws Exception {
    this.assumeWorldLoaded();

    AtomicBoolean stopped = new AtomicBoolean();
    CountDownLatch startSignal = new CountDownLatch(1);
    ExecutorService readers = Executors.newFixedThreadPool(PARALLEL_READER_COUNT);
    List<Future<Long>> results = new ArrayList<>(PARALLEL_READER_COUNT);
    for (int reader = 0; reader < PARALLEL_READER_COUNT; reader++) {
      int readerIndex = reader;
      results.add(readers.submit(() -> this.readUntilStopped(readerIndex, startSignal, stopped)));
    }

    startSignal.countDown();
    Thread.sleep(PARALLEL_READER_DURATION_MILLIS);
    stopped.set(true);

    for (Future<Long> result : results) {
      Assertions.assertTrue(result.get(30, TimeUnit.SECONDS) > 0L);
    }

    readers.shutdownNow();
  }

  private long readUntilStopped(int readerIndex, CountDownLatch startSignal, AtomicBoolean stopped)
      throws Exception {
    startSignal.await();

    long readCount = 0L;
    try (ClientWebSocket webSocket = this.openSession()) {
      while (!stopped.get()) {
        webSocket.sendRequest(readerIndex + "-" + readCount, PlayerStateCommandHandler.COMMAND);

        JsonObject message = webSocket.receive();
        if (isRateLimited(message)) {
          Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
          continue;
        }

        Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
        JsonObject result = message.getAsJsonObject("result");
        if (result.get("available").getAsBoolean()) {
          JsonObject player = result.getAsJsonObject("player");
          Assertions.assertTrue(player.getAsJsonObject("position").has("y"));
          Assertions.assertTrue(player.getAsJsonObject("rotation").has("yaw"));
          Assertions.assertTrue(player.getAsJsonObject("vitals").has("health"));
        }
        readCount++;
      }
    }

    return readCount;
  }

  private JsonObject pollPlayerState(ClientWebSocket webSocket, Predicate<JsonObject> condition)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    while (System.currentTimeMillis() < deadline) {
      JsonObject result = this.request(webSocket, PlayerStateCommandHandler.COMMAND);
      if (result.get("available").getAsBoolean() && condition.test(result)) {
        return result;
      }
      Thread.sleep(100L);
    }

    return null;
  }

  private void awaitFirstCapture(ClientWebSocket webSocket) throws InterruptedException {
    long deadline = System.currentTimeMillis() + FIRST_CAPTURE_TIMEOUT_MILLIS;
    while (this.request(webSocket, PlayerStateCommandHandler.COMMAND).get("sequence").getAsLong()
        == 0L) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The running client published no snapshot, so it never reached its client tick loop.");
      Thread.sleep(SCENARIO_POLL_INTERVAL_MILLIS);
    }
  }

  private ClientWebSocket openSession() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private JsonObject request(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    return this.request(webSocket, command, command);
  }

  private JsonObject request(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    webSocket.sendRequest(command, command, params);

    return this.response(webSocket, command);
  }

  private JsonObject request(ClientWebSocket webSocket, String id, String command)
      throws InterruptedException {
    webSocket.sendRequest(id, command);

    return this.response(webSocket, command);
  }

  private JsonObject response(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    JsonObject message = webSocket.receive();
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
    Assertions.assertEquals(command, message.get("command").getAsString());

    return message.getAsJsonObject("result");
  }

  private void assumeWorldLoaded() throws IOException, InterruptedException {
    if (!ClientScenarios.isRequested()) {
      Assumptions.assumeTrue(
          this.requestStatus().get("worldLoaded").getAsBoolean(),
          "The running client has no world loaded.");
      return;
    }

    long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
    while (!this.playerIsInAWorld()) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The client test scenario did not load its world in time.");
      Thread.sleep(SCENARIO_POLL_INTERVAL_MILLIS);
    }
  }

  private boolean playerIsInAWorld() throws IOException, InterruptedException {
    JsonObject status = this.requestStatus();

    return status.get("worldLoaded").getAsBoolean() && status.get("playerAvailable").getAsBoolean();
  }

  private void assumeConnectionMode(ConnectionMode expected)
      throws IOException, InterruptedException {
    Assumptions.assumeTrue(
        expected.name().equals(this.requestStatus().get("connectionMode").getAsString()),
        "The running client is not in " + expected.name() + " mode.");
  }

  private JsonObject requestStatus() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.statusUri())
                .header("Authorization", this.client.bearerHeader())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    Assertions.assertEquals(200, response.statusCode());

    return JsonParser.parseString(response.body()).getAsJsonObject();
  }
}
