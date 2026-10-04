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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Cursor;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiClickResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiHoverResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiTypeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiWidget;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Hotbar;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Inventory;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Point;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateHotbarGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateInventoryGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class GuiClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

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

  private static final String PARAMETER_KEY = "key";
  private static final String PARAMETER_TARGET = "target";
  private static final String PARAMETER_MODIFIERS = "modifiers";
  private static final String PARAMETER_TEXT = "text";
  private static final String PARAMETER_CLEAR = "clear";
  private static final String PARAMETER_SUBMIT = "submit";

  private static final int INVENTORY_SLOT_COUNT = 46;
  private static final int FIRST_STORAGE_MENU_SLOT = 9;
  private static final int FIRST_HOTBAR_MENU_SLOT = 36;
  private static final int HOTBAR_SLOT_COUNT = 9;
  private static final int NO_SLOT = -1;

  private static final double CURSOR_TOLERANCE_PIXELS = 1.0d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final long POLL_TICKS = 5L;

  private static StateGuiGetResult guiState() {
    return CLIENT.state().guiGet();
  }

  private static Screen screen() {
    return CLIENT.state().screenGet().screen();
  }

  private static Cursor cursor() {
    return CLIENT.state().screenGet().cursor();
  }

  private static Hotbar hotbar() {
    StateHotbarGetResult state = CLIENT.state().hotbarGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.hotbar().orElseThrow();
  }

  private static Inventory inventory() {
    StateInventoryGetResult state = CLIENT.state().inventoryGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.inventory().orElseThrow();
  }

  private static String hotbarItem(int slot) {
    return hotbar().slots().get(slot).item();
  }

  private static String inventoryItem(int slot) {
    return inventory().slots().get(slot).item();
  }

  private static Parameters target(By locator) {
    return Parameters.of().with(PARAMETER_TARGET, locator.asTarget());
  }

  private static Parameters target(By locator, KeyModifier modifier) {
    return target(locator).withStrings(PARAMETER_MODIFIERS, List.of(modifier.wireName()));
  }

  private static GuiClickResult click(Parameters parameters) {
    GuiClickResult clicked = CLIENT.gui().click(parameters);
    Assertions.assertTrue(clicked.accepted(), clicked.toString());

    return clicked;
  }

  private static Screen screenAfter(GuiClickResult clicked) {
    return clicked.screenAfter().orElseThrow();
  }

  private static GuiWidget widgetByTranslationKey(StateGuiGetResult gui, String translationKey) {
    return gui.widgets().stream()
        .filter(widget -> Optional.of(translationKey).equals(widget.translationKey()))
        .findFirst()
        .orElseGet(
            () -> Assertions.fail("The open screen carries no widget for " + translationKey + "."));
  }

  private static GuiWidget focusedWidget(StateGuiGetResult gui) {
    return gui.widgets().stream()
        .filter(GuiWidget::focused)
        .findFirst()
        .orElseGet(() -> Assertions.fail("The open screen carries no focused widget: " + gui));
  }

  private static GuiSlot slotByIndex(StateGuiGetResult gui, int index) {
    return gui.slots().stream()
        .filter(slot -> slot.index() == index)
        .findFirst()
        .orElseGet(() -> Assertions.fail("The open menu carries no slot " + index + "."));
  }

  private static String slotItem(StateGuiGetResult gui, int index) {
    return slotByIndex(gui, index).item().item();
  }

  private static int storageSlotCarrying(StateGuiGetResult gui, String item) {
    for (int index = FIRST_STORAGE_MENU_SLOT; index < FIRST_HOTBAR_MENU_SLOT; index++) {
      if (item.equals(slotItem(gui, index))) {
        return index;
      }
    }

    return Assertions.fail("No storage slot carries " + item + " after the quick move.");
  }

  private static int hotbarSlotMatching(Predicate<String> matches) {
    Hotbar hotbar = hotbar();
    for (int slot = 0; slot < HOTBAR_SLOT_COUNT; slot++) {
      if (matches.test(hotbar.slots().get(slot).item())) {
        return slot;
      }
    }

    return NO_SLOT;
  }

  private static int inventorySlotCarrying(String item) {
    Inventory inventory = inventory();
    for (int slot = 0; slot < HOTBAR_SLOT_COUNT; slot++) {
      if (item.equals(inventory.slots().get(slot).item())) {
        return slot;
      }
    }

    return NO_SLOT;
  }

  private static void awaitHotbarCarrying(String item) {
    CLIENT.awaitAny(
        OBSERVATION_TIMEOUT,
        IntStream.range(0, HOTBAR_SLOT_COUNT)
            .mapToObj(slot -> Until.itemInSlot(slot, item))
            .toArray(Until[]::new));
  }

  private static void awaitItemInSlot(int hotbarSlot, String item) {
    CLIENT.await(OBSERVATION_TIMEOUT, Until.itemInSlot(hotbarSlot, item));
  }

  private static int menuSlotOfFilledHotbarSlot() {
    long deadline = System.nanoTime() + SCENARIO_TIMEOUT.toNanos();
    int slot = hotbarSlotMatching(carried -> !ItemStackSnapshot.AIR_ITEM.equals(carried));
    while (slot == NO_SLOT) {
      Assertions.assertTrue(
          System.nanoTime() < deadline,
          "The client test scenario never seeded an item into the hotbar.");
      CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(POLL_TICKS));
      slot = hotbarSlotMatching(carried -> !ItemStackSnapshot.AIR_ITEM.equals(carried));
    }

    return FIRST_HOTBAR_MENU_SLOT + slot;
  }

  private static int menuSlotOfFreeHotbarSlot() {
    int slot = hotbarSlotMatching(ItemStackSnapshot.AIR_ITEM::equals);
    Assertions.assertTrue(slot != NO_SLOT, "The hotbar has no free slot to move an item into.");

    return FIRST_HOTBAR_MENU_SLOT + slot;
  }

  private static void openPauseScreen() {
    closeOpenScreen();
    CLIENT.input().key(Parameters.of(PARAMETER_KEY, KeyNames.KEY_ESCAPE));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));
  }

  private static void openInventory() {
    closeOpenScreen();
    CLIENT.input().key(Parameters.of(PARAMETER_KEY, INVENTORY_KEY));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(INVENTORY_SCREEN_ID));
  }

  private static void closeOpenScreen() {
    if (!screen().open()) {
      return;
    }

    try {
      Assertions.assertTrue(CLIENT.gui().close().accepted());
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
  @DisplayName("The pause screen lists its buttons with their labels and translation keys")
  void listsTheButtonsOfThePauseScreen() {
    assumeInputScenario();
    openPauseScreen();

    StateGuiGetResult gui = guiState();
    Assertions.assertTrue(gui.available(), gui.toString());
    Assertions.assertFalse(gui.truncated(), gui.toString());
    Assertions.assertEquals(Optional.of(PAUSE_SCREEN_ID), gui.screen().id());

    GuiWidget options = widgetByTranslationKey(gui, OPTIONS_TRANSLATION_KEY);
    Assertions.assertEquals(WidgetRole.BUTTON.wireName(), options.role());
    Assertions.assertTrue(options.enabled(), options.toString());
    Assertions.assertTrue(options.visible(), options.toString());
    Assertions.assertFalse(options.text().orElseThrow().isBlank(), options.toString());
    Assertions.assertTrue(options.bounds().width() > 0, options.toString());

    widgetByTranslationKey(gui, RETURN_TO_GAME_TRANSLATION_KEY);
  }

  @Test
  @DisplayName("A click by translation key opens the options and Done returns to the pause")
  void clicksAButtonByItsTranslationKey() {
    assumeInputScenario();
    openPauseScreen();

    GuiClickResult clicked = click(target(By.translationKey(OPTIONS_TRANSLATION_KEY)));
    Assertions.assertEquals(
        Optional.of(OPTIONS_SCREEN_ID), screenAfter(clicked).id(), clicked.toString());

    GuiClickResult done = click(target(By.translationKey(DONE_TRANSLATION_KEY)));
    Assertions.assertEquals(Optional.of(PAUSE_SCREEN_ID), screenAfter(done).id(), done.toString());
  }

  @Test
  @DisplayName("A click by the button label leaves the pause screen")
  void clicksAButtonByItsLabel() {
    assumeInputScenario();
    openPauseScreen();

    String label =
        widgetByTranslationKey(guiState(), RETURN_TO_GAME_TRANSLATION_KEY).text().orElseThrow();
    GuiClickResult clicked = click(target(By.text(label)));

    Assertions.assertFalse(screenAfter(clicked).open(), clicked.toString());
  }

  @Test
  @DisplayName("The open inventory reports every menu slot with the item it carries")
  void listsTheSlotsOfTheOpenInventory() {
    assumeInputScenario();
    openInventory();

    int filledMenuSlot = menuSlotOfFilledHotbarSlot();
    int freeMenuSlot = menuSlotOfFreeHotbarSlot();
    StateGuiGetResult gui = guiState();
    Assertions.assertEquals(INVENTORY_SLOT_COUNT, gui.slots().size(), gui.toString());
    Assertions.assertEquals(
        hotbarItem(filledMenuSlot - FIRST_HOTBAR_MENU_SLOT), slotItem(gui, filledMenuSlot));
    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, slotItem(gui, freeMenuSlot));
    Assertions.assertTrue(slotByIndex(gui, filledMenuSlot).active(), gui.toString());
  }

  @Test
  @DisplayName("Two slot clicks carry an item into a free slot and back again")
  void carriesAnItemBetweenTwoSlots() {
    assumeInputScenario();
    openInventory();

    int sourceMenuSlot = menuSlotOfFilledHotbarSlot();
    int targetMenuSlot = menuSlotOfFreeHotbarSlot();
    int sourceSlot = sourceMenuSlot - FIRST_HOTBAR_MENU_SLOT;
    int targetSlot = targetMenuSlot - FIRST_HOTBAR_MENU_SLOT;
    String item = hotbarItem(sourceSlot);

    click(target(By.slot(sourceMenuSlot)));
    click(target(By.slot(targetMenuSlot)));
    awaitItemInSlot(targetSlot, item);
    awaitItemInSlot(sourceSlot, ItemStackSnapshot.AIR_ITEM);

    click(target(By.slot(targetMenuSlot)));
    click(target(By.slot(sourceMenuSlot)));
    awaitItemInSlot(sourceSlot, item);
    awaitItemInSlot(targetSlot, ItemStackSnapshot.AIR_ITEM);
  }

  @Test
  @DisplayName("A shift click moves an item out of the hotbar and back again")
  void quickMovesAnItemOutOfTheHotbar() {
    assumeInputScenario();
    openInventory();

    int menuSlot = menuSlotOfFilledHotbarSlot();
    String item = hotbarItem(menuSlot - FIRST_HOTBAR_MENU_SLOT);

    click(target(By.slot(menuSlot), KeyModifier.SHIFT));
    awaitItemInSlot(menuSlot - FIRST_HOTBAR_MENU_SLOT, ItemStackSnapshot.AIR_ITEM);

    int storageSlot = storageSlotCarrying(guiState(), item);
    click(target(By.slot(storageSlot), KeyModifier.SHIFT));
    awaitHotbarCarrying(item);
  }

  @Test
  @DisplayName("A shift click moves an item between the slots state.inventory.get reports")
  void quickMoveShowsUpInTheInventoryState() {
    assumeInputScenario();
    openInventory();

    int menuSlot = menuSlotOfFilledHotbarSlot();
    int hotbarSlot = menuSlot - FIRST_HOTBAR_MENU_SLOT;
    String item = hotbarItem(hotbarSlot);
    Assertions.assertEquals(item, inventoryItem(hotbarSlot));

    click(target(By.slot(menuSlot), KeyModifier.SHIFT));
    awaitItemInSlot(hotbarSlot, ItemStackSnapshot.AIR_ITEM);
    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, inventoryItem(hotbarSlot));

    int storageSlot = storageSlotCarrying(guiState(), item);
    Assertions.assertEquals(item, inventoryItem(storageSlot));

    click(target(By.slot(storageSlot), KeyModifier.SHIFT));
    awaitHotbarCarrying(item);
    Assertions.assertTrue(
        inventorySlotCarrying(item) != NO_SLOT,
        "No hotbar slot of the inventory carries " + item + " again.");
    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, inventoryItem(storageSlot));
  }

  @Test
  @DisplayName("A hover carries the virtual cursor onto the widget")
  void hoversAWidget() {
    assumeInputScenario();
    openPauseScreen();

    GuiHoverResult hovered = CLIENT.gui().hover(target(By.translationKey(OPTIONS_TRANSLATION_KEY)));
    Assertions.assertTrue(hovered.accepted(), hovered.toString());

    Point center = hovered.target().orElseThrow().bounds().center();
    Cursor cursor = cursor();
    Assertions.assertEquals(center.x(), cursor.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(center.y(), cursor.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
  }

  @Test
  @DisplayName("A hover carries the virtual cursor onto the center of a container slot")
  void hoversAContainerSlot() {
    assumeInputScenario();
    openInventory();

    GuiHoverResult hovered = CLIENT.gui().hover(target(By.slot(FIRST_STORAGE_MENU_SLOT)));
    Assertions.assertTrue(hovered.accepted(), hovered.toString());

    Point center = hovered.target().orElseThrow().bounds().center();
    Cursor cursor = cursor();
    Assertions.assertEquals(center.x(), cursor.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(center.y(), cursor.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
  }

  @Test
  @DisplayName("A container slot takes only the shift modifier")
  void refusesAControlClickOnAContainerSlot() {
    assumeInputScenario();
    openInventory();

    CommandFailedException clicked =
        Assertions.assertThrows(
            CommandFailedException.class,
            () ->
                CLIENT.gui().click(target(By.slot(FIRST_STORAGE_MENU_SLOT), KeyModifier.CONTROL)));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), clicked.errorCode(), clicked.getMessage());
  }

  @Test
  @DisplayName("Typing replaces the content of the focused text field without submitting it")
  void typesIntoTheFocusedTextField() {
    assumeInputScenario();
    closeOpenScreen();

    CLIENT.input().key(Parameters.of(PARAMETER_KEY, CHAT_KEY));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(CHAT_SCREEN_ID));

    GuiTypeResult typed =
        CLIENT
            .gui()
            .type(
                Parameters.of(PARAMETER_TEXT, TYPED_TEXT)
                    .with(PARAMETER_CLEAR, true)
                    .with(PARAMETER_SUBMIT, false));
    Assertions.assertTrue(typed.accepted(), typed.toString());
    Assertions.assertEquals(
        Optional.of(CHAT_SCREEN_ID), typed.screenAfter().orElseThrow().id(), typed.toString());

    GuiWidget field = focusedWidget(guiState());
    Assertions.assertEquals(WidgetRole.EDIT_BOX.wireName(), field.role());
    Assertions.assertEquals(TYPED_TEXT, field.value().orElseThrow());
  }

  @Test
  @DisplayName("Typing into a located field appends, and with clear replaces its content")
  void typingIntoLocatedFieldAppendsOrReplaces() {
    assumeInputScenario();
    closeOpenScreen();

    CLIENT.input().key(Parameters.of(PARAMETER_KEY, CHAT_KEY));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(CHAT_SCREEN_ID));
    By field = By.id(focusedWidget(guiState()).id().orElseThrow());

    CLIENT.type(field, TYPED_TEXT);
    CLIENT.type(field, TYPED_TEXT);
    Assertions.assertEquals(
        TYPED_TEXT + TYPED_TEXT, focusedWidget(guiState()).value().orElseThrow());

    CLIENT.type(field, TYPED_TEXT, true);
    Assertions.assertEquals(TYPED_TEXT, focusedWidget(guiState()).value().orElseThrow());
  }
}
