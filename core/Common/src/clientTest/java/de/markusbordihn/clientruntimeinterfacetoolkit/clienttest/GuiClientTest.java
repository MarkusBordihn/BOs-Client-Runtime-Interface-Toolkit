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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CursorPaths;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Cursor;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiClickResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiDragResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiHoverResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiTypeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiWidget;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Hotbar;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputMouseScrollResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Inventory;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Point;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateHotbarGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateInventoryGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@EnabledInScenario(ScenarioRequirement.INPUT)
class GuiClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String OPTIONS_SCREEN_ID = "minecraft:options";
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";
  private static final String LANGUAGE_SCREEN_ID = "minecraft:language_select";

  private static final String OPTIONS_TRANSLATION_KEY = "menu.options";
  private static final String LANGUAGE_TRANSLATION_KEY = "options.language";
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
  private static final String PARAMETER_DELTA = "delta";
  private static final String PARAMETER_DURATION_TICKS = "durationTicks";
  private static final String PARAMETER_EASING = "easing";
  private static final String PARAMETER_PATH = "path";
  private static final String PARAMETER_FROM = "from";
  private static final String PARAMETER_TO = "to";
  private static final String PARAMETER_X = "x";
  private static final String PARAMETER_Y = "y";
  private static final String PARAMETER_POINTER = "pointer";
  private static final String PARAMETER_KEYS = "keys";
  private static final String PARAMETER_SPACE = "space";
  private static final String PARAMETER_TRANSFER = "transfer";
  private static final String PARAMETER_FORMAT = "format";

  private static final int INVENTORY_SLOT_COUNT = 46;
  private static final int FIRST_STORAGE_MENU_SLOT = 9;
  private static final int FIRST_HOTBAR_MENU_SLOT = 36;
  private static final int HOTBAR_SLOT_COUNT = 9;
  private static final int NO_SLOT = -1;

  private static final double CURSOR_TOLERANCE_PIXELS = 1.0d;
  private static final double LIST_SCROLL_DELTA = -5.0d;
  private static final long GLIDE_TICKS = 10L;
  private static final Duration MINIMUM_GLIDE_ANSWER = Duration.ofMillis(GLIDE_TICKS * 25L);

  private static final int POINTER_X = 10;
  private static final int POINTER_Y = 10;
  private static final int POINTER_FILL_OFFSET_X = 2;
  private static final int POINTER_FILL_OFFSET_Y = 6;
  private static final int POINTER_FILL_MINIMUM_CHANNEL = 0xE0;
  private static final long POINTER_SETTLE_TICKS = 2L;

  private static final int PULSE_X = 40;
  private static final int PULSE_Y = 40;
  private static final int PULSE_PROBE_SIZE = 12;
  private static final int PULSE_MINIMUM_CHANNEL_CHANGE = 48;
  private static final long PULSE_GROWING_TICKS = PointerFrame.PULSE_TICKS / 2L - 1L;
  private static final long PULSE_FADED_TICKS = PointerFrame.PULSE_TICKS + 2L;

  private static final double GLIDE_FROM_X = 40.0d;
  private static final double GLIDE_FROM_Y = 40.0d;
  private static final double GLIDE_TO_X = 200.0d;
  private static final double GLIDE_TO_Y = 120.0d;
  private static final long GLIDE_PATH_TICKS = 40L;
  private static final long GLIDE_SAMPLE_TICKS = 3L;
  private static final int GLIDE_SCREENSHOT_SAMPLE = 5;
  private static final int MINIMUM_SAMPLES_ON_THE_WAY = 3;
  private static final double PATH_TOLERANCE_PIXELS = 1.5d;
  private static final double NATURAL_BEND_MINIMUM_PIXELS = 4.0d;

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

  private static void openLanguageScreen() {
    openPauseScreen();
    click(target(By.translationKey(OPTIONS_TRANSLATION_KEY)));
    GuiClickResult clicked = click(target(By.translationKey(LANGUAGE_TRANSLATION_KEY)));
    Assertions.assertEquals(
        Optional.of(LANGUAGE_SCREEN_ID), screenAfter(clicked).id(), clicked.toString());
  }

  private static void closeLanguageScreen() {
    Assertions.assertTrue(CLIENT.gui().close().accepted());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(OPTIONS_SCREEN_ID));
    Assertions.assertTrue(CLIENT.gui().close().accepted());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screenNot(OPTIONS_SCREEN_ID));
  }

  private static GuiWidget fieldOfViewSlider() {
    return guiState().widgets().stream()
        .filter(widget -> WidgetRole.SLIDER.wireName().equals(widget.role()))
        .findFirst()
        .orElseGet(() -> Assertions.fail("The options screen carries no slider."));
  }

  private static void drag(By from, Parameters to) {
    GuiDragResult dragged =
        CLIENT
            .gui()
            .drag(
                Parameters.of()
                    .with(PARAMETER_FROM, from.asTarget())
                    .with(PARAMETER_TO, to)
                    .with(PARAMETER_DURATION_TICKS, GLIDE_TICKS));
    Assertions.assertTrue(dragged.accepted(), dragged.toString());
  }

  private static Screenshot guiScreenshot() {
    return CLIENT.screenshot(
        Parameters.of(PARAMETER_SPACE, CoordinateSpace.GUI.wireName())
            .with(PARAMETER_TRANSFER, ImageTransfer.BINARY.wireName())
            .with(PARAMETER_FORMAT, ImageFormat.PNG.wireName()));
  }

  private static BufferedImage imageOf(Screenshot screenshot) throws IOException {
    return ImageIO.read(new ByteArrayInputStream(screenshot.imageBytes()));
  }

  private static int pointerProbe() throws IOException {
    return imageOf(guiScreenshot())
        .getRGB(POINTER_X + POINTER_FILL_OFFSET_X, POINTER_Y + POINTER_FILL_OFFSET_Y);
  }

  private static void moveCursor(double x, double y) {
    CLIENT.input().mouseMove(Parameters.of().with(PARAMETER_X, x).with(PARAMETER_Y, y));
  }

  private static long pulsePixelsAboveLeftOfThePointer(BufferedImage before, BufferedImage after) {
    long changed = 0;
    for (int x = PULSE_X - PULSE_PROBE_SIZE; x < PULSE_X; x++) {
      for (int y = PULSE_Y - PULSE_PROBE_SIZE; y < PULSE_Y; y++) {
        if (largestChannelChange(before.getRGB(x, y), after.getRGB(x, y))
            >= PULSE_MINIMUM_CHANNEL_CHANGE) {
          changed++;
        }
      }
    }

    return changed;
  }

  private static int largestChannelChange(int rgbBefore, int rgbAfter) {
    int largest = 0;
    for (int shift = 0; shift <= 16; shift += 8) {
      largest =
          Math.max(largest, Math.abs(((rgbBefore >> shift) & 0xFF) - ((rgbAfter >> shift) & 0xFF)));
    }

    return largest;
  }

  private static boolean isPointerFill(int rgb) {
    return ((rgb >> 16) & 0xFF) >= POINTER_FILL_MINIMUM_CHANNEL
        && ((rgb >> 8) & 0xFF) >= POINTER_FILL_MINIMUM_CHANNEL
        && (rgb & 0xFF) >= POINTER_FILL_MINIMUM_CHANNEL;
  }

  private static List<String> visibleListEntries() {
    return guiState().widgets().stream()
        .filter(widget -> WidgetRole.LIST_ENTRY.wireName().equals(widget.role()))
        .filter(GuiWidget::visible)
        .map(widget -> widget.text().orElseThrow())
        .toList();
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

  private static void awaitScenarioWorld() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  @AfterEach
  void leaveEveryScreenClosed() {
    closeOpenScreen();
  }

  @Test
  @DisplayName("The pause screen lists its buttons with their labels and translation keys")
  void listsTheButtonsOfThePauseScreen() {
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
    openPauseScreen();

    String label =
        widgetByTranslationKey(guiState(), RETURN_TO_GAME_TRANSLATION_KEY).text().orElseThrow();
    GuiClickResult clicked = click(target(By.text(label)));

    Assertions.assertFalse(screenAfter(clicked).open(), clicked.toString());
  }

  @Test
  @DisplayName("The open inventory reports every menu slot with the item it carries")
  void listsTheSlotsOfTheOpenInventory() {
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
    openInventory();

    GuiHoverResult hovered = CLIENT.gui().hover(target(By.slot(FIRST_STORAGE_MENU_SLOT)));
    Assertions.assertTrue(hovered.accepted(), hovered.toString());

    Point center = hovered.target().orElseThrow().bounds().center();
    Cursor cursor = cursor();
    Assertions.assertEquals(center.x(), cursor.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(center.y(), cursor.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
  }

  @Test
  @DisplayName("A gliding hover answers after its ticks and ends on the widget")
  void glidesOntoAWidget() {
    awaitScenarioWorld();
    openPauseScreen();
    long startNanos = System.nanoTime();

    GuiHoverResult glided =
        CLIENT
            .gui()
            .hover(
                target(By.translationKey(OPTIONS_TRANSLATION_KEY))
                    .with(PARAMETER_DURATION_TICKS, GLIDE_TICKS));
    Duration answeredAfter = Duration.ofNanos(System.nanoTime() - startNanos);
    Assertions.assertTrue(glided.accepted(), glided.toString());
    Assertions.assertTrue(
        answeredAfter.compareTo(MINIMUM_GLIDE_ANSWER) >= 0, "Answered after " + answeredAfter);
    Point center = glided.target().orElseThrow().bounds().center();
    Cursor cursor = cursor();
    Assertions.assertEquals(center.x(), cursor.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(center.y(), cursor.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
  }

  @Test
  @DisplayName("A drag along the field of view slider changes it, a drag onto its center resets it")
  void dragsTheFieldOfViewSlider() {
    awaitScenarioWorld();
    openPauseScreen();
    click(target(By.translationKey(OPTIONS_TRANSLATION_KEY)));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(OPTIONS_SCREEN_ID));
    By slider = By.role(WidgetRole.SLIDER.wireName());
    GuiWidget before = fieldOfViewSlider();
    GuiBounds bounds = before.bounds();

    drag(
        slider,
        Parameters.of()
            .with(PARAMETER_X, bounds.x() + bounds.width() - 1)
            .with(PARAMETER_Y, bounds.center().y()));
    Assertions.assertNotEquals(before.text(), fieldOfViewSlider().text());

    drag(slider, slider.asTarget());
    Assertions.assertEquals(
        before.text(),
        fieldOfViewSlider().text(),
        "Only the default field of view sits at the center of the slider.");

    click(target(By.translationKey(DONE_TRANSLATION_KEY)));
  }

  @Test
  @DisplayName("The pointer setting draws the pointer where the toolkit moved the cursor")
  void drawsThePointerWhereTheCursorWasMoved() throws IOException {
    awaitScenarioWorld();
    openPauseScreen();
    CLIENT
        .input()
        .mouseMove(Parameters.of().with(PARAMETER_X, POINTER_X).with(PARAMETER_Y, POINTER_Y));
    try {
      CLIENT.render().settingsSet(Parameters.of().with(PARAMETER_POINTER, true));
      CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(POINTER_SETTLE_TICKS));
      Assertions.assertTrue(isPointerFill(pointerProbe()), "No pointer under the cursor");
      CLIENT.saveScreenshot("pointer");

      CLIENT.render().settingsSet(Parameters.of().with(PARAMETER_POINTER, false));
      Assertions.assertFalse(isPointerFill(pointerProbe()), "The hidden pointer is still drawn");
    } finally {
      CLIENT
          .render()
          .settingsReset(
              Parameters.of().withStrings(PARAMETER_KEYS, List.of(PARAMETER_POINTER)));
    }
  }

  @Test
  @DisplayName("A click draws a pulse around the clicked point that fades within its ticks")
  void drawsAFadingPulseWhereTheToolkitClicked() throws IOException {
    awaitScenarioWorld();
    openPauseScreen();
    moveCursor(PULSE_X, PULSE_Y);
    try {
      CLIENT.render().settingsSet(Parameters.of().with(PARAMETER_POINTER, true));
      CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(PULSE_FADED_TICKS));
      BufferedImage before = imageOf(guiScreenshot());

      CLIENT
          .input()
          .mouseButton(Parameters.of().with(PARAMETER_X, PULSE_X).with(PARAMETER_Y, PULSE_Y));
      Screenshot pulsing = guiScreenshot();
      CLIENT.saveScreenshot("pointer pulse", pulsing);
      Assertions.assertTrue(
          pulsePixelsAboveLeftOfThePointer(before, imageOf(pulsing)) > 0,
          "No pulse around the clicked point");

      CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(PULSE_GROWING_TICKS));
      Screenshot growing = guiScreenshot();
      CLIENT.saveScreenshot("pointer pulse growing", growing);
      Assertions.assertTrue(
          pulsePixelsAboveLeftOfThePointer(before, imageOf(growing)) > 0,
          "The pulse vanished before it grew");

      CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(PULSE_FADED_TICKS));
      Screenshot faded = guiScreenshot();
      CLIENT.saveScreenshot("pointer pulse faded", faded);
      Assertions.assertEquals(
          0L, pulsePixelsAboveLeftOfThePointer(before, imageOf(faded)), "The pulse never faded");
    } finally {
      CLIENT
          .render()
          .settingsReset(
              Parameters.of().withStrings(PARAMETER_KEYS, List.of(PARAMETER_POINTER)));
    }
  }

  @Test
  @DisplayName("An eased gliding move passes along the straight line and starts slowly")
  void glidesEasedAlongTheStraightLineToItsTarget() throws IOException {
    List<Cursor> samples =
        sampleGlide(CursorPath.STRAIGHT, Easing.EASE_IN_OUT, "pointer glide");

    assertOnTheGlideLine(samples);
    assertStartsSlowly(samples);
    assertArrivedAtTheGlideTarget();
  }

  @Test
  @DisplayName("A natural gliding move bends away from the straight line and lands exactly")
  void glidesNaturallyAlongABendToItsTarget() throws IOException {
    List<Cursor> samples = sampleGlide(CursorPath.NATURAL, Easing.LINEAR, "natural pointer glide");

    double largestDistanceAside =
        samples.stream()
            .mapToDouble(GuiClientTest::distanceAsideTheGlideLine)
            .max()
            .orElseThrow();
    Assertions.assertTrue(
        largestDistanceAside > NATURAL_BEND_MINIMUM_PIXELS,
        "The natural glide stayed on the line, " + samples);
    Assertions.assertTrue(
        largestDistanceAside <= CursorPaths.MAX_BEND_GUI_PIXELS + PATH_TOLERANCE_PIXELS,
        "The natural glide bent too far, " + samples);
    assertArrivedAtTheGlideTarget();
  }

  private static List<Cursor> sampleGlide(CursorPath path, Easing easing, String screenshotLabel)
      throws IOException {
    awaitScenarioWorld();
    openPauseScreen();
    moveCursor(GLIDE_FROM_X, GLIDE_FROM_Y);
    try (GameClient glider = CLIENT.openSession()) {
      CLIENT.render().settingsSet(Parameters.of().with(PARAMETER_POINTER, true));
      CompletableFuture<Void> gliding =
          CompletableFuture.runAsync(
              () ->
                  glider
                      .input()
                      .mouseMove(
                          Parameters.of()
                              .with(PARAMETER_X, GLIDE_TO_X)
                              .with(PARAMETER_Y, GLIDE_TO_Y)
                              .with(PARAMETER_DURATION_TICKS, GLIDE_PATH_TICKS)
                              .with(PARAMETER_EASING, easing.wireName())
                              .with(PARAMETER_PATH, path.wireName())));
      List<Cursor> samples = new ArrayList<>();
      while (!gliding.isDone()) {
        CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(GLIDE_SAMPLE_TICKS));
        samples.add(cursor());
        if (samples.size() == GLIDE_SCREENSHOT_SAMPLE) {
          CLIENT.saveScreenshot(screenshotLabel, guiScreenshot());
        }
      }
      gliding.join();

      return samples;
    } finally {
      CLIENT
          .render()
          .settingsReset(
              Parameters.of().withStrings(PARAMETER_KEYS, List.of(PARAMETER_POINTER)));
    }
  }

  private static void assertArrivedAtTheGlideTarget() {
    Cursor arrived = cursor();
    Assertions.assertEquals(GLIDE_TO_X, arrived.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(GLIDE_TO_Y, arrived.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
  }

  private static void assertOnTheGlideLine(List<Cursor> samples) {
    double lineLength = Math.hypot(GLIDE_TO_X - GLIDE_FROM_X, GLIDE_TO_Y - GLIDE_FROM_Y);
    double previousDistanceAlong = 0.0d;
    int samplesOnTheWay = 0;
    for (Cursor sample : samples) {
      double distanceAlong = distanceAlongTheGlideLine(sample);
      Assertions.assertTrue(
          distanceAsideTheGlideLine(sample) <= PATH_TOLERANCE_PIXELS,
          sample + " left the line, " + samples);
      Assertions.assertTrue(
          distanceAlong >= previousDistanceAlong - PATH_TOLERANCE_PIXELS,
          sample + " moved back towards the start, " + samples);
      previousDistanceAlong = distanceAlong;
      if (distanceAlong > PATH_TOLERANCE_PIXELS
          && distanceAlong < lineLength - PATH_TOLERANCE_PIXELS) {
        samplesOnTheWay++;
      }
    }
    Assertions.assertTrue(
        samplesOnTheWay >= MINIMUM_SAMPLES_ON_THE_WAY, "The cursor jumped, " + samples);
  }

  private static void assertStartsSlowly(List<Cursor> samples) {
    double firstStep = distanceAlongTheGlideLine(samples.get(0));
    double longestStep = 0.0d;
    for (int i = 1; i < samples.size(); i++) {
      longestStep =
          Math.max(
              longestStep,
              distanceAlongTheGlideLine(samples.get(i))
                  - distanceAlongTheGlideLine(samples.get(i - 1)));
    }
    Assertions.assertTrue(
        firstStep * 2.0d < longestStep, "The eased glide did not start slowly, " + samples);
  }

  private static double distanceAlongTheGlideLine(Cursor sample) {
    double lineX = GLIDE_TO_X - GLIDE_FROM_X;
    double lineY = GLIDE_TO_Y - GLIDE_FROM_Y;
    return ((sample.x() - GLIDE_FROM_X) * lineX + (sample.y() - GLIDE_FROM_Y) * lineY)
        / Math.hypot(lineX, lineY);
  }

  private static double distanceAsideTheGlideLine(Cursor sample) {
    double lineX = GLIDE_TO_X - GLIDE_FROM_X;
    double lineY = GLIDE_TO_Y - GLIDE_FROM_Y;
    return Math.abs((sample.x() - GLIDE_FROM_X) * lineY - (sample.y() - GLIDE_FROM_Y) * lineX)
        / Math.hypot(lineX, lineY);
  }

  @Test
  @DisplayName("A mouse wheel turn over the language list scrolls other entries into view")
  void scrollsAListWithTheMouseWheel() {
    awaitScenarioWorld();
    openLanguageScreen();

    List<String> entriesBefore = visibleListEntries();
    Assertions.assertFalse(entriesBefore.isEmpty(), guiState().toString());

    GuiHoverResult hovered = CLIENT.gui().hover(target(By.role(WidgetRole.LIST.wireName())));
    Assertions.assertTrue(hovered.accepted(), hovered.toString());
    InputMouseScrollResult scrolled =
        CLIENT.input().mouseScroll(Parameters.of().with(PARAMETER_DELTA, LIST_SCROLL_DELTA));
    Assertions.assertTrue(scrolled.accepted(), scrolled.toString());

    Assertions.assertNotEquals(entriesBefore, visibleListEntries());

    closeLanguageScreen();
  }

  @Test
  @DisplayName("A container slot takes only the shift modifier")
  void refusesAControlClickOnAContainerSlot() {
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
    awaitScenarioWorld();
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
