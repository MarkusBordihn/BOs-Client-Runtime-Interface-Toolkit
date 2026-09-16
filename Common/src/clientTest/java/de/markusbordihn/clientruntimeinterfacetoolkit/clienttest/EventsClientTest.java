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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventsClientTest {

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";

  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long RESPONSE_TIMEOUT_MILLIS = 10_000L;
  private static final long SILENCE_TIMEOUT_MILLIS = 2_000L;
  private static final long FLOOD_MILLIS = 10_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;

  private final HttpClient httpClient = HttpClient.newHttpClient();
  private final List<JsonObject> pendingFrames = new ArrayList<>();

  private RunningClient client;
  private int nextRequestId;

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  private static boolean isResponseTo(JsonObject frame, String id) {
    return frame.has("id") && id.equals(frame.get("id").getAsString());
  }

  private static boolean isEvent(JsonObject frame, String name) {
    return "event".equals(frame.get("type").getAsString())
        && name.equals(frame.get("event").getAsString());
  }

  private static JsonObject acceptedResult(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    JsonObject result = message.getAsJsonObject("result");
    Assertions.assertTrue(result.get("accepted").getAsBoolean(), result.toString());

    return result;
  }

  private static String errorCode(JsonObject message) {
    Assertions.assertEquals("error", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("error").get("code").getAsString();
  }

  private static String screenId(JsonObject screen) {
    if (!screen.has("id")) {
      return "";
    }

    return screen.get("id").getAsString();
  }

  private static List<String> wireNames(JsonObject result) {
    return strings(result.getAsJsonArray("subscribed"));
  }

  private static List<String> eventNames(JsonObject result) {
    return strings(result.getAsJsonArray("events"));
  }

  private static List<String> strings(JsonArray array) {
    List<String> names = new ArrayList<>();
    for (JsonElement entry : array) {
      names.add(entry.getAsString());
    }

    return names;
  }

  private static JsonObject familyParams(EventFamily... families) {
    JsonArray names = new JsonArray();
    for (EventFamily family : families) {
      names.add(family.wireName());
    }
    JsonObject params = new JsonObject();
    params.add("families", names);
    return params;
  }

  private static JsonObject eventParams(EventName... events) {
    JsonArray names = new JsonArray();
    for (EventName event : events) {
      names.add(event.wireName());
    }
    JsonObject params = new JsonObject();
    params.add("events", names);
    return params;
  }

  private static JsonObject keyParams(String keyName) {
    JsonObject params = new JsonObject();
    params.addProperty("key", keyName);
    return params;
  }

  private static JsonObject hotbarSelectParams(int slot) {
    JsonObject params = new JsonObject();
    params.addProperty("slot", slot);
    return params;
  }

  private static JsonObject walkForwardParams(int ticks) {
    JsonObject params = new JsonObject();
    params.addProperty("forward", 1);
    params.addProperty("ticks", ticks);
    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("Subscribing answers with the sorted families and the queue capacity")
  void subscribingAnswersWithFamiliesAndCapacity() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result = this.subscribe(webSocket, EventFamily.HOTBAR, EventFamily.LIFECYCLE);

      Assertions.assertEquals(
          List.of(EventFamily.LIFECYCLE.wireName(), EventFamily.HOTBAR.wireName()),
          wireNames(result));
      Assertions.assertTrue(result.get("queueCapacity").getAsInt() > 0, result.toString());
    }
  }

  @Test
  @DisplayName("Unsubscribing without a family ends the subscription of the session")
  void unsubscribingWithoutFamilyEndsTheSubscription() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      this.subscribe(webSocket, EventFamily.HOTBAR, EventFamily.SCREEN);

      JsonObject message =
          this.exchange(webSocket, EventUnsubscribeCommandHandler.COMMAND, new JsonObject());
      Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
      Assertions.assertEquals(List.of(), wireNames(message.getAsJsonObject("result")));
    }
  }

  @Test
  @DisplayName("A screen change reaches a session subscribed to the screen family")
  void screenChangeReachesASubscribedSession() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.subscribe(webSocket, EventFamily.SCREEN);

      acceptedResult(
          this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(KeyNames.KEY_ESCAPE)));

      JsonObject event = this.awaitEvent(webSocket, EventName.SCREEN_CHANGED.wireName());
      JsonObject data = event.getAsJsonObject("data");
      Assertions.assertEquals(
          PAUSE_SCREEN_ID, screenId(data.getAsJsonObject("to")), event.toString());
      Assertions.assertFalse(
          data.getAsJsonObject("from").get("open").getAsBoolean(), event.toString());

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A hotbar change reaches a session subscribed to the hotbar family")
  void hotbarChangeReachesASubscribedSession() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.subscribe(webSocket, EventFamily.HOTBAR);

      int selectedSlot = this.selectAnotherHotbarSlot(webSocket);

      JsonObject event = this.awaitEvent(webSocket, EventName.HOTBAR_CHANGED.wireName());
      Assertions.assertEquals(
          selectedSlot,
          event.getAsJsonObject("data").get("selectedSlot").getAsInt(),
          event.toString());
    }
  }

  @Test
  @DisplayName("An event of a family the session did not subscribe to never arrives")
  void eventOfAnUnsubscribedFamilyNeverArrives() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.subscribe(webSocket, EventFamily.HOTBAR);

      this.selectAnotherHotbarSlot(webSocket);
      this.awaitEvent(webSocket, EventName.HOTBAR_CHANGED.wireName());

      acceptedResult(
          this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(KeyNames.KEY_ESCAPE)));
      this.awaitScreen(
          webSocket, screen -> PAUSE_SCREEN_ID.equals(screenId(screen)), "the pause screen open");

      Assertions.assertNull(
          this.pollFrame(
              webSocket,
              frame -> isEvent(frame, EventName.SCREEN_CHANGED.wireName()),
              SILENCE_TIMEOUT_MILLIS),
          "The client sent "
              + EventName.SCREEN_CHANGED.wireName()
              + " without a subscription for it.");

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A session subscribed to a single event name is spared its siblings")
  void sessionSubscribedToASingleNameIsSparedItsSiblings()
      throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result = this.subscribe(webSocket, EventName.WORLD_CHANGED);

      Assertions.assertEquals(List.of(EventFamily.WORLD.wireName()), wireNames(result));
      Assertions.assertEquals(List.of(EventName.WORLD_CHANGED.wireName()), eventNames(result));
      Assertions.assertNull(
          this.pollFrame(
              webSocket,
              frame -> isEvent(frame, EventName.WORLD_TIME_CHANGED.wireName()),
              SILENCE_TIMEOUT_MILLIS),
          "The client sent "
              + EventName.WORLD_TIME_CHANGED.wireName()
              + " to a session that only asked for "
              + EventName.WORLD_CHANGED.wireName()
              + ".");
    }
  }

  @Test
  @DisplayName("A movement flood leaves the connection usable")
  void movementFloodLeavesTheConnectionUsable() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.subscribe(webSocket, EventFamily.PLAYER_MOVEMENT);

      acceptedResult(
          this.exchange(
              webSocket, PlayerMoveAction.COMMAND, walkForwardParams(PlayerMoveAction.MAX_TICKS)));
      Thread.sleep(FLOOD_MILLIS);
      Assertions.assertTrue(webSocket.isOpen(), "The event flood closed the connection.");

      this.awaitEvent(webSocket, EventName.PLAYER_MOVEMENT_CHANGED.wireName());
      Assertions.assertTrue(
          this.screenState(webSocket).getAsJsonObject("screen").has("open"),
          "The connection stopped answering commands after the event flood.");
    }
  }

  private int selectAnotherHotbarSlot(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, HotbarStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    int selectedSlot = result.getAsJsonObject("hotbar").get("selectedSlot").getAsInt();
    int target = (selectedSlot + 1) % HotbarSnapshot.SLOT_COUNT;
    acceptedResult(
        this.exchange(webSocket, HotbarSelectAction.COMMAND, hotbarSelectParams(target)));

    return target;
  }

  private JsonObject subscribe(ClientWebSocket webSocket, EventFamily... families)
      throws InterruptedException {
    JsonObject message =
        this.exchange(webSocket, EventSubscribeCommandHandler.COMMAND, familyParams(families));
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private JsonObject subscribe(ClientWebSocket webSocket, EventName... events)
      throws InterruptedException {
    JsonObject message =
        this.exchange(webSocket, EventSubscribeCommandHandler.COMMAND, eventParams(events));
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private void closeOpenScreen(ClientWebSocket webSocket) throws InterruptedException {
    if (!this.screenState(webSocket).getAsJsonObject("screen").get("open").getAsBoolean()) {
      return;
    }

    JsonObject message = this.exchange(webSocket, GuiCloseAction.COMMAND);
    if (!"error".equals(message.get("type").getAsString())) {
      acceptedResult(message);
    } else {
      Assertions.assertEquals(ApiErrorCode.POLICY_DENIED.name(), errorCode(message));
    }

    this.awaitScreen(
        webSocket, screen -> !screen.get("open").getAsBoolean(), "every screen closed");
  }

  private void awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    JsonObject screen = this.screenState(webSocket).getAsJsonObject("screen");
    while (!matches.test(screen)) {
      if (System.currentTimeMillis() > deadline) {
        Assertions.fail("The client never reported " + expectation + ", last report " + screen);
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      screen = this.screenState(webSocket).getAsJsonObject("screen");
    }
  }

  private JsonObject awaitEvent(ClientWebSocket webSocket, String name)
      throws InterruptedException {
    JsonObject event =
        this.pollFrame(webSocket, frame -> isEvent(frame, name), OBSERVATION_TIMEOUT_MILLIS);
    Assertions.assertNotNull(event, "The client never sent the event " + name + ".");

    return event;
  }

  private JsonObject screenState(ClientWebSocket webSocket) throws InterruptedException {
    return this.result(webSocket, ScreenStateCommandHandler.COMMAND);
  }

  private JsonObject result(ClientWebSocket webSocket, String command) throws InterruptedException {
    JsonObject message = this.exchange(webSocket, command);
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    return this.exchange(webSocket, command, null);
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      String id = command + "-" + this.nextRequestId++;
      if (params == null) {
        webSocket.sendRequest(id, command);
      } else {
        webSocket.sendRequest(id, command, params);
      }

      JsonObject message =
          this.pollFrame(webSocket, frame -> isResponseTo(frame, id), RESPONSE_TIMEOUT_MILLIS);
      Assertions.assertNotNull(message, "The command " + command + " was never answered.");
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      return message;
    }

    return Assertions.fail("The command " + command + " stayed rate limited for every attempt.");
  }

  private JsonObject pollFrame(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, long timeoutMillis)
      throws InterruptedException {
    JsonObject stashed = this.takePendingFrame(matches);
    if (stashed != null) {
      return stashed;
    }

    long deadline = System.currentTimeMillis() + timeoutMillis;
    long remaining = timeoutMillis;
    while (remaining > 0L) {
      JsonObject frame = webSocket.receiveWithin(remaining);
      if (frame == null) {
        return null;
      }
      if (matches.test(frame)) {
        return frame;
      }

      this.pendingFrames.add(frame);
      remaining = deadline - System.currentTimeMillis();
    }

    return null;
  }

  private JsonObject takePendingFrame(Predicate<JsonObject> matches) {
    Iterator<JsonObject> frames = this.pendingFrames.iterator();
    while (frames.hasNext()) {
      JsonObject frame = frames.next();
      if (matches.test(frame)) {
        frames.remove();
        return frame;
      }
    }

    return null;
  }

  private ClientWebSocket openSession() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private void assumeInputScenario() throws IOException, InterruptedException {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
    while (!this.playerIsInAWorld()) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The input client test scenario did not load its world in time.");
      Thread.sleep(POLL_INTERVAL_MILLIS);
    }
  }

  private boolean playerIsInAWorld() throws IOException, InterruptedException {
    JsonObject status = this.status();

    return status.get("worldLoaded").getAsBoolean() && status.get("playerAvailable").getAsBoolean();
  }

  private JsonObject status() throws IOException, InterruptedException {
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
