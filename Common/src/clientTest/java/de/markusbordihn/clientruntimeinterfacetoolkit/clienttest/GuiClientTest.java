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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GuiClientTest {

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String OPTIONS_SCREEN_ID = "minecraft:options";
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";

  private static final String OPTIONS_TRANSLATION_KEY = "menu.options";
  private static final String DONE_TRANSLATION_KEY = "gui.done";
  private static final String RETURN_TO_GAME_TRANSLATION_KEY = "menu.returnToGame";
  private static final String INVENTORY_KEY = "e";
  private static final String CHAT_KEY = "t";
  private static final String TYPED_TEXT = "toolkit";

  private static final int INVENTORY_SLOT_COUNT = 46;
  private static final int FIRST_STORAGE_MENU_SLOT = 9;
  private static final int FIRST_HOTBAR_MENU_SLOT = 36;
  private static final int HOTBAR_SLOT_COUNT = 9;

  private static final double CURSOR_TOLERANCE_PIXELS = 1.0d;

  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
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

  private static JsonObject screenAfter(JsonObject result) {
    return result.getAsJsonObject("screenAfter");
  }

  private static JsonObject widgetByTranslationKey(JsonObject gui, String translationKey) {
    for (JsonElement element : gui.getAsJsonArray("widgets")) {
      JsonObject widget = element.getAsJsonObject();
      if (translationKey.equals(widget.get("translationKey").getAsString())) {
        return widget;
      }
    }

    return Assertions.fail("The open screen carries no widget for " + translationKey + ".");
  }

  private static JsonObject focusedWidget(JsonObject gui) {
    for (JsonElement element : gui.getAsJsonArray("widgets")) {
      JsonObject widget = element.getAsJsonObject();
      if (widget.get("focused").getAsBoolean()) {
        return widget;
      }
    }

    return Assertions.fail("The open screen carries no focused widget: " + gui);
  }

  private static JsonObject slotByIndex(JsonObject gui, int index) {
    for (JsonElement element : gui.getAsJsonArray("slots")) {
      JsonObject slot = element.getAsJsonObject();
      if (slot.get("index").getAsInt() == index) {
        return slot;
      }
    }

    return Assertions.fail("The open menu carries no slot " + index + ".");
  }

  private static String slotItem(JsonObject gui, int index) {
    return slotByIndex(gui, index).getAsJsonObject("item").get("item").getAsString();
  }

  private static int storageSlotCarrying(JsonObject gui, String item) {
    for (int index = FIRST_STORAGE_MENU_SLOT; index < FIRST_HOTBAR_MENU_SLOT; index++) {
      if (item.equals(slotItem(gui, index))) {
        return index;
      }
    }

    return Assertions.fail("No storage slot carries " + item + " after the quick move.");
  }

  private static JsonObject keyParams(String keyName) {
    JsonObject params = new JsonObject();
    params.addProperty("key", keyName);
    return params;
  }

  private static JsonObject translationKeyParams(String translationKey) {
    JsonObject params = new JsonObject();
    params.addProperty("translationKey", translationKey);
    return params;
  }

  private static JsonObject textParams(String text) {
    JsonObject params = new JsonObject();
    params.addProperty("text", text);
    return params;
  }

  private static JsonObject slotParams(int slot) {
    JsonObject params = new JsonObject();
    params.addProperty("slot", slot);
    return params;
  }

  private static JsonObject slotParams(int slot, KeyModifier modifier) {
    JsonObject params = slotParams(slot);
    params.add("modifiers", JsonParser.parseString("[\"" + modifier.wireName() + "\"]"));
    return params;
  }

  private static JsonObject typeParams(String text) {
    JsonObject params = textParams(text);
    params.addProperty("clear", true);
    params.addProperty("submit", false);
    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("The pause screen lists its buttons with their labels and translation keys")
  void listsTheButtonsOfThePauseScreen() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openPauseScreen(webSocket);

      JsonObject gui = this.guiState(webSocket);
      Assertions.assertTrue(gui.get("available").getAsBoolean(), gui.toString());
      Assertions.assertFalse(gui.get("truncated").getAsBoolean(), gui.toString());
      Assertions.assertEquals(PAUSE_SCREEN_ID, screenId(gui.getAsJsonObject("screen")));

      JsonObject options = widgetByTranslationKey(gui, OPTIONS_TRANSLATION_KEY);
      Assertions.assertEquals(WidgetRole.BUTTON.wireName(), options.get("role").getAsString());
      Assertions.assertTrue(options.get("enabled").getAsBoolean(), options.toString());
      Assertions.assertTrue(options.get("visible").getAsBoolean(), options.toString());
      Assertions.assertFalse(options.get("text").getAsString().isBlank(), options.toString());
      Assertions.assertTrue(
          options.getAsJsonObject("bounds").get("width").getAsInt() > 0, options.toString());

      widgetByTranslationKey(gui, RETURN_TO_GAME_TRANSLATION_KEY);
      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A click by translation key opens the options and Done returns to the pause")
  void clicksAButtonByItsTranslationKey() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openPauseScreen(webSocket);

      JsonObject clicked =
          acceptedResult(
              this.exchange(
                  webSocket,
                  GuiClickAction.COMMAND,
                  translationKeyParams(OPTIONS_TRANSLATION_KEY)));
      Assertions.assertEquals(
          OPTIONS_SCREEN_ID, screenId(screenAfter(clicked)), clicked.toString());

      JsonObject done =
          acceptedResult(
              this.exchange(
                  webSocket, GuiClickAction.COMMAND, translationKeyParams(DONE_TRANSLATION_KEY)));
      Assertions.assertEquals(PAUSE_SCREEN_ID, screenId(screenAfter(done)), done.toString());

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A click by the button label leaves the pause screen")
  void clicksAButtonByItsLabel() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openPauseScreen(webSocket);

      String label =
          widgetByTranslationKey(this.guiState(webSocket), RETURN_TO_GAME_TRANSLATION_KEY)
              .get("text")
              .getAsString();
      JsonObject clicked =
          acceptedResult(this.exchange(webSocket, GuiClickAction.COMMAND, textParams(label)));

      Assertions.assertFalse(screenAfter(clicked).get("open").getAsBoolean(), clicked.toString());
    }
  }

  @Test
  @DisplayName("The open inventory reports every menu slot with the item it carries")
  void listsTheSlotsOfTheOpenInventory() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      int filledMenuSlot = this.menuSlotOfFilledHotbarSlot(webSocket);
      int freeMenuSlot = this.menuSlotOfFreeHotbarSlot(webSocket);
      JsonObject gui = this.guiState(webSocket);
      Assertions.assertEquals(
          INVENTORY_SLOT_COUNT, gui.getAsJsonArray("slots").size(), gui.toString());
      Assertions.assertEquals(
          this.hotbarItem(webSocket, filledMenuSlot - FIRST_HOTBAR_MENU_SLOT),
          slotItem(gui, filledMenuSlot));
      Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, slotItem(gui, freeMenuSlot));
      Assertions.assertTrue(
          slotByIndex(gui, filledMenuSlot).get("active").getAsBoolean(), gui.toString());

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("Two slot clicks carry an item into a free slot and back again")
  void carriesAnItemBetweenTwoSlots() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      int sourceMenuSlot = this.menuSlotOfFilledHotbarSlot(webSocket);
      int targetMenuSlot = this.menuSlotOfFreeHotbarSlot(webSocket);
      String item = this.hotbarItem(webSocket, sourceMenuSlot - FIRST_HOTBAR_MENU_SLOT);

      this.clickSlot(webSocket, slotParams(sourceMenuSlot));
      this.clickSlot(webSocket, slotParams(targetMenuSlot));
      this.awaitHotbarItem(webSocket, targetMenuSlot - FIRST_HOTBAR_MENU_SLOT, item);
      this.awaitHotbarItem(
          webSocket, sourceMenuSlot - FIRST_HOTBAR_MENU_SLOT, ItemStackSnapshot.AIR_ITEM);

      this.clickSlot(webSocket, slotParams(targetMenuSlot));
      this.clickSlot(webSocket, slotParams(sourceMenuSlot));
      this.awaitHotbarItem(webSocket, sourceMenuSlot - FIRST_HOTBAR_MENU_SLOT, item);
      this.awaitHotbarItem(
          webSocket, targetMenuSlot - FIRST_HOTBAR_MENU_SLOT, ItemStackSnapshot.AIR_ITEM);

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A shift click moves an item out of the hotbar and back again")
  void quickMovesAnItemOutOfTheHotbar() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      int menuSlot = this.menuSlotOfFilledHotbarSlot(webSocket);
      String item = this.hotbarItem(webSocket, menuSlot - FIRST_HOTBAR_MENU_SLOT);

      this.clickSlot(webSocket, slotParams(menuSlot, KeyModifier.SHIFT));
      this.awaitHotbarItem(
          webSocket, menuSlot - FIRST_HOTBAR_MENU_SLOT, ItemStackSnapshot.AIR_ITEM);

      int storageSlot = storageSlotCarrying(this.guiState(webSocket), item);
      this.clickSlot(webSocket, slotParams(storageSlot, KeyModifier.SHIFT));
      this.awaitHotbarCarrying(webSocket, item);

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A shift click moves an item between the slots state.inventory.get reports")
  void quickMoveShowsUpInTheInventoryState() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      int menuSlot = this.menuSlotOfFilledHotbarSlot(webSocket);
      int hotbarSlot = menuSlot - FIRST_HOTBAR_MENU_SLOT;
      String item = this.hotbarItem(webSocket, hotbarSlot);
      Assertions.assertEquals(item, this.inventoryItem(webSocket, hotbarSlot));

      this.clickSlot(webSocket, slotParams(menuSlot, KeyModifier.SHIFT));
      this.awaitInventoryItem(webSocket, hotbarSlot, ItemStackSnapshot.AIR_ITEM);

      int storageSlot = storageSlotCarrying(this.guiState(webSocket), item);
      Assertions.assertEquals(item, this.inventoryItem(webSocket, storageSlot));

      this.clickSlot(webSocket, slotParams(storageSlot, KeyModifier.SHIFT));
      this.awaitInventoryCarrying(webSocket, item);
      Assertions.assertEquals(
          ItemStackSnapshot.AIR_ITEM, this.inventoryItem(webSocket, storageSlot));

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A hover carries the virtual cursor onto the widget")
  void hoversAWidget() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openPauseScreen(webSocket);

      JsonObject hovered =
          acceptedResult(
              this.exchange(
                  webSocket,
                  GuiHoverAction.COMMAND,
                  translationKeyParams(OPTIONS_TRANSLATION_KEY)));
      JsonObject center =
          hovered.getAsJsonObject("target").getAsJsonObject("bounds").getAsJsonObject("center");
      JsonObject cursor = this.screenState(webSocket).getAsJsonObject("cursor");

      Assertions.assertEquals(
          center.get("x").getAsDouble(),
          cursor.get("x").getAsDouble(),
          CURSOR_TOLERANCE_PIXELS,
          "Cursor x");
      Assertions.assertEquals(
          center.get("y").getAsDouble(),
          cursor.get("y").getAsDouble(),
          CURSOR_TOLERANCE_PIXELS,
          "Cursor y");

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A container slot has no bounds to hover and takes only the shift modifier")
  void refusesWhatAContainerSlotCannotDo() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS.name(),
          errorCode(
              this.exchange(
                  webSocket, GuiHoverAction.COMMAND, slotParams(FIRST_STORAGE_MENU_SLOT))));
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS.name(),
          errorCode(
              this.exchange(
                  webSocket,
                  GuiClickAction.COMMAND,
                  slotParams(FIRST_STORAGE_MENU_SLOT, KeyModifier.CONTROL))));

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("Typing replaces the content of the focused text field without submitting it")
  void typesIntoTheFocusedTextField() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      acceptedResult(this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(CHAT_KEY)));
      this.awaitScreen(
          webSocket, screen -> CHAT_SCREEN_ID.equals(screenId(screen)), "the chat open");

      JsonObject typed =
          acceptedResult(this.exchange(webSocket, GuiTypeAction.COMMAND, typeParams(TYPED_TEXT)));
      Assertions.assertEquals(CHAT_SCREEN_ID, screenId(screenAfter(typed)), typed.toString());

      JsonObject field = focusedWidget(this.guiState(webSocket));
      Assertions.assertEquals(WidgetRole.EDIT_BOX.wireName(), field.get("role").getAsString());
      Assertions.assertEquals(TYPED_TEXT, field.get("value").getAsString());

      this.closeOpenScreen(webSocket);
    }
  }

  private void clickSlot(ClientWebSocket webSocket, JsonObject params) throws InterruptedException {
    acceptedResult(this.exchange(webSocket, GuiClickAction.COMMAND, params));
  }

  private void openPauseScreen(ClientWebSocket webSocket) throws InterruptedException {
    this.closeOpenScreen(webSocket);
    acceptedResult(
        this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(KeyNames.KEY_ESCAPE)));
    this.awaitScreen(
        webSocket, screen -> PAUSE_SCREEN_ID.equals(screenId(screen)), "the pause screen open");
  }

  private void openInventory(ClientWebSocket webSocket) throws InterruptedException {
    this.closeOpenScreen(webSocket);
    acceptedResult(this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(INVENTORY_KEY)));
    this.awaitScreen(
        webSocket, screen -> INVENTORY_SCREEN_ID.equals(screenId(screen)), "the inventory open");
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

  private <T> T awaitState(
      ClientWebSocket webSocket,
      StateSource<T> source,
      Predicate<T> matches,
      Function<T, String> failure)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    T state = source.read(webSocket);
    while (!matches.test(state)) {
      if (System.currentTimeMillis() > deadline) {
        return Assertions.fail(failure.apply(state));
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      state = source.read(webSocket);
    }

    return state;
  }

  private void awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.screenState(connection).getAsJsonObject("screen"),
        matches,
        screen -> "The client never reported " + expectation + ", last report " + screen);
  }

  private void awaitHotbarItem(ClientWebSocket webSocket, int slot, String expectedItem)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.hotbarItem(connection, slot),
        expectedItem::equals,
        item -> "Slot " + slot + " carries " + item + " instead of " + expectedItem + ".");
  }

  private void awaitHotbarCarrying(ClientWebSocket webSocket, String item)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.hotbarSlotCarrying(connection, item),
        slot -> slot >= 0,
        slot -> "No hotbar slot carries " + item + " again.");
  }

  private void awaitInventoryItem(ClientWebSocket webSocket, int slot, String expectedItem)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.inventoryItem(connection, slot),
        expectedItem::equals,
        item ->
            "Inventory slot " + slot + " carries " + item + " instead of " + expectedItem + ".");
  }

  private void awaitInventoryCarrying(ClientWebSocket webSocket, String item)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.hotbarSlotOfInventoryCarrying(connection, item),
        slot -> slot >= 0,
        slot -> "No hotbar slot of the inventory carries " + item + " again.");
  }

  private int hotbarSlotOfInventoryCarrying(ClientWebSocket webSocket, String item)
      throws InterruptedException {
    for (int slot = 0; slot < HOTBAR_SLOT_COUNT; slot++) {
      if (item.equals(this.inventoryItem(webSocket, slot))) {
        return slot;
      }
    }

    return -1;
  }

  private String inventoryItem(ClientWebSocket webSocket, int slot) throws InterruptedException {
    JsonObject result = this.result(webSocket, InventoryStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result
        .getAsJsonObject("inventory")
        .getAsJsonArray("slots")
        .get(slot)
        .getAsJsonObject()
        .get("item")
        .getAsString();
  }

  private int menuSlotOfFilledHotbarSlot(ClientWebSocket webSocket) throws InterruptedException {
    int slot =
        this.awaitState(
            webSocket,
            connection ->
                this.hotbarSlotMatching(
                    connection, carried -> !ItemStackSnapshot.AIR_ITEM.equals(carried)),
            filled -> filled >= 0,
            filled -> "The client test scenario never seeded an item into the hotbar.");

    return FIRST_HOTBAR_MENU_SLOT + slot;
  }

  private int menuSlotOfFreeHotbarSlot(ClientWebSocket webSocket) throws InterruptedException {
    int slot = this.hotbarSlotMatching(webSocket, ItemStackSnapshot.AIR_ITEM::equals);
    Assertions.assertTrue(slot >= 0, "The hotbar has no free slot to move an item into.");

    return FIRST_HOTBAR_MENU_SLOT + slot;
  }

  private int hotbarSlotCarrying(ClientWebSocket webSocket, String item)
      throws InterruptedException {
    return this.hotbarSlotMatching(webSocket, item::equals);
  }

  private int hotbarSlotMatching(ClientWebSocket webSocket, Predicate<String> matches)
      throws InterruptedException {
    for (int slot = 0; slot < HOTBAR_SLOT_COUNT; slot++) {
      if (matches.test(this.hotbarItem(webSocket, slot))) {
        return slot;
      }
    }

    return -1;
  }

  private String hotbarItem(ClientWebSocket webSocket, int slot) throws InterruptedException {
    JsonObject result = this.result(webSocket, HotbarStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result
        .getAsJsonObject("hotbar")
        .getAsJsonArray("slots")
        .get(slot)
        .getAsJsonObject()
        .get("item")
        .getAsString();
  }

  private JsonObject guiState(ClientWebSocket webSocket) throws InterruptedException {
    return this.result(webSocket, GuiStateCommandHandler.COMMAND);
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
    return this.exchangeWith(webSocket, command, () -> webSocket.sendRequest(command, command));
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    return this.exchangeWith(
        webSocket, command, () -> webSocket.sendRequest(command, command, params));
  }

  private JsonObject exchangeWith(ClientWebSocket webSocket, String command, Runnable sender)
      throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      sender.run();

      JsonObject message = webSocket.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      return message;
    }

    return Assertions.fail("The command " + command + " stayed rate limited for every attempt.");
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

  @FunctionalInterface
  private interface StateSource<T> {
    T read(ClientWebSocket webSocket) throws InterruptedException;
  }
}
