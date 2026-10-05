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

import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.ConditionNotMetException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.WidgetNotFoundException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class TestRunnerHelpersClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String OPTIONS_SCREEN_ID = "minecraft:options";
  private static final String OPTIONS_BUTTON_KEY = "menu.options";
  private static final String VIDEO_SETTINGS_BUTTON_KEY = "options.video";
  private static final String RETURN_TO_GAME_BUTTON_KEY = "menu.returnToGame";
  private static final String CHAT_BINDING = "key.chat";
  private static final String INVENTORY_BINDING = "key.inventory";
  private static final String SNEAK_KEY = "left_shift";

  private static final String CHAT_SCREEN_CLASS = "net.minecraft.client.gui.screens.ChatScreen";
  private static final String VIDEO_SETTINGS_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.options.VideoSettingsScreen";
  private static final String CONTAINER_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.inventory.ContainerScreen";
  private static final String ABSTRACT_CONTAINER_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen";

  private static final String CHEST_BLOCK = "minecraft:chest";
  private static final String GLASS_BLOCK = "minecraft:glass";
  private static final String AIR_BLOCK = "minecraft:air";
  private static final String GIVEN_ITEM = "minecraft:oak_planks";
  private static final String FIRST_HOTBAR_ITEM = "minecraft:stone";
  private static final String COMMAND_OUTSIDE_THE_ALLOWLIST = "weather clear";
  private static final String VANILLA_PACKAGE = "net.minecraft";
  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String FIELD_CAPABILITIES = "capabilities";
  private static final String FIELD_CAPABILITY_ID = "id";
  private static final String FIELD_ENABLED = "enabled";

  private static final int GIVEN_ITEM_COUNT = 3;
  private static final int HOTBAR_SIZE = 9;
  private static final int CHEST_DISTANCE_BLOCKS = 2;
  private static final int GLASS_DISTANCE_BLOCKS = 3;
  private static final double TELEPORT_DISTANCE_BLOCKS = 2.0d;
  private static final double POSITION_TOLERANCE_BLOCKS = 0.5d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SHORT_TIMEOUT = Duration.ofMillis(500);
  private static final Duration NEVER_DURATION = Duration.ofSeconds(1);
  private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    awaitPlayer(
        SCENARIO_TIMEOUT,
        player -> player.movement().onGround(),
        "a player standing on the ground, so the chunk below it never reached the client");
  }

  private static void awaitWorldSetupGrant() {
    long deadline = System.nanoTime() + SCENARIO_TIMEOUT.toNanos();
    List<String> granted = grantedCapabilityIds();
    while (!granted.contains(WORLD_SETUP_CAPABILITY)) {
      if (System.nanoTime() > deadline) {
        Assertions.fail(
            "The hosting server never granted " + WORLD_SETUP_CAPABILITY + ", granted " + granted);
      }

      CLIENT.await(Until.ticksElapsed(2L));
      granted = grantedCapabilityIds();
    }
  }

  private static List<String> grantedCapabilityIds() {
    return CLIENT.status().list(FIELD_CAPABILITIES).stream()
        .map(capability -> capability.string(FIELD_CAPABILITY_ID))
        .toList();
  }

  private static Player player() {
    StatePlayerGetResult state = CLIENT.state().playerGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.player().orElseThrow();
  }

  private static Player awaitPlayer(
      Duration timeout, Predicate<Player> matches, String expectation) {
    long deadline = System.nanoTime() + timeout.toNanos();
    Player state = player();
    while (!matches.test(state)) {
      if (System.nanoTime() > deadline) {
        return Assertions.fail(
            "The client never reported " + expectation + ", last report " + state);
      }

      sleep(POLL_INTERVAL);
      state = player();
    }

    return state;
  }

  private static void sleep(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the client.", e);
    }
  }

  private static int blockX(Position position) {
    return (int) Math.floor(position.x());
  }

  private static int blockY(Position position) {
    return (int) Math.floor(position.y());
  }

  private static int blockZ(Position position) {
    return (int) Math.floor(position.z());
  }

  private static void setBlock(int x, int y, int z, String block) {
    CLIENT.runCommand(
        "setblock " + x + " " + y + " " + z + " " + block, Until.blockState(x, y, z, block));
  }

  private static void openPauseScreen() {
    CLIENT.closeAllScreens();
    CLIENT.pressKey(KeyNames.KEY_ESCAPE);
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));
  }

  @Test
  @DisplayName("ensureWorld keeps a loaded world instead of creating a new one")
  void ensureWorldKeepsTheLoadedWorld() {
    assumeInputScenario();
    World before = CLIENT.state().worldGet().world().orElseThrow();

    CLIENT.ensureWorld();

    World after = CLIENT.state().worldGet().world().orElseThrow();
    Assertions.assertEquals(before.dimension(), after.dimension());
    Assertions.assertTrue(after.gameTime() >= before.gameTime(), before + " -> " + after);
  }

  @Test
  @DisplayName("runCommand waits for the effect the command has on the world")
  void runCommandWaitsForItsEffect() {
    assumeInputScenario();
    Position position = player().position();
    int x = blockX(position) + GLASS_DISTANCE_BLOCKS;
    int y = blockY(position);
    int z = blockZ(position);

    try {
      CommandRunResult result =
          CLIENT.runCommand(
              "setblock " + x + " " + y + " " + z + " " + GLASS_BLOCK,
              Until.blockState(x, y, z, GLASS_BLOCK));

      Assertions.assertTrue(result.sent(), result.toString());
      CLIENT.assertState(Until.blockState(x, y, z, GLASS_BLOCK));
    } finally {
      setBlock(x, y, z, AIR_BLOCK);
    }
  }

  @Test
  @DisplayName("runCommand names the allowlist option when the policy refuses a command")
  void runCommandHintsAtTheAllowlist() {
    assumeInputScenario();

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.runCommand(COMMAND_OUTSIDE_THE_ALLOWLIST));

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED, refused.errorCode().orElseThrow(), refused.getMessage());
    Assertions.assertTrue(
        refused.getMessage().contains("withAllowedCommands(\"weather\")"), refused.getMessage());
  }

  @Test
  @DisplayName("closeAllScreens closes stacked screens until none is open")
  void closeAllScreensClosesStackedScreens() {
    assumeInputScenario();
    openPauseScreen();
    CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY), Until.screen(OPTIONS_SCREEN_ID));

    CLIENT.closeAllScreens();

    Assertions.assertEquals(Until.NO_SCREEN_ID, CLIENT.screenId());
  }

  @Test
  @DisplayName("clickAndAwait refuses a click without a condition to wait for")
  void clickAndAwaitNeedsACondition() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY)));
  }

  @Test
  @DisplayName("pressBindingAndAwaitScreen waits for a screen of the expected class")
  void pressBindingAndAwaitScreenMatchesTheScreenClass() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    CLIENT.pressBindingAndAwaitScreen(CHAT_BINDING, Until.screenInstanceOf(CHAT_SCREEN_CLASS));

    Assertions.assertTrue(
        CLIENT.state().screenGet().screen().classHierarchy().contains(CHAT_SCREEN_CLASS));
  }

  @Test
  @DisplayName("The inventory reports its container superclass in the class hierarchy")
  void inventoryReportsItsContainerSuperclass() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    CLIENT.pressBindingAndAwaitScreen(
        INVENTORY_BINDING, Until.screenInstanceOf(ABSTRACT_CONTAINER_SCREEN_CLASS));

    List<String> classHierarchy = CLIENT.state().screenGet().screen().classHierarchy();
    Assertions.assertTrue(
        classHierarchy.contains(ABSTRACT_CONTAINER_SCREEN_CLASS), classHierarchy.toString());
  }

  @Test
  @DisplayName("holdKey keeps the player sneaking until the held key is released")
  void holdKeySneaksUntilReleased() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    try (HeldInput sneak = CLIENT.holdKey(SNEAK_KEY)) {
      awaitPlayer(OBSERVATION_TIMEOUT, player -> player.movement().sneaking(), "a sneaking player");
    }

    awaitPlayer(
        OBSERVATION_TIMEOUT,
        player -> !player.movement().sneaking(),
        "a player standing up after the key was released");
  }

  @Test
  @DisplayName("teleport moves the player and waits until the client arrived")
  void teleportMovesThePlayer() {
    assumeInputScenario();
    awaitWorldSetupGrant();
    Position start = player().position();

    try {
      CLIENT.teleport(start.x() + TELEPORT_DISTANCE_BLOCKS, start.y(), start.z());

      Position moved = player().position();
      Assertions.assertEquals(
          start.x() + TELEPORT_DISTANCE_BLOCKS,
          moved.x(),
          POSITION_TOLERANCE_BLOCKS,
          moved.toString());
    } finally {
      CLIENT.teleport(start.x(), start.y(), start.z());
    }
  }

  @Test
  @DisplayName("giveItem and equip put an item into the hand of the player")
  void giveItemAndEquipSelectTheItem() {
    assumeInputScenario();
    awaitWorldSetupGrant();

    try {
      int givenSlot = CLIENT.giveItem(GIVEN_ITEM, GIVEN_ITEM_COUNT);
      int equippedSlot = CLIENT.equip(GIVEN_ITEM);

      Assertions.assertEquals(givenSlot, equippedSlot);
      Assertions.assertTrue(equippedSlot < HOTBAR_SIZE, "Slot " + equippedSlot);
      CLIENT.assertState(
          Until.hotbarSlot(equippedSlot), Until.itemInSlot(equippedSlot, GIVEN_ITEM));
    } finally {
      CLIENT.equip(FIRST_HOTBAR_ITEM);
    }
  }

  @Test
  @DisplayName("openBlockScreen aims at a chest, uses it and waits for its container screen")
  void openBlockScreenOpensAChest() {
    assumeInputScenario();
    CLIENT.closeAllScreens();
    Position position = player().position();
    int x = blockX(position) + CHEST_DISTANCE_BLOCKS;
    int y = blockY(position);
    int z = blockZ(position);
    setBlock(x, y, z, CHEST_BLOCK);

    try {
      CLIENT.openBlockScreen(x, y, z, Until.screenInstanceOf(CONTAINER_SCREEN_CLASS));

      CLIENT.assertState(Until.targetBlockAt(x, y, z));
    } finally {
      CLIENT.closeAllScreens();
      setBlock(x, y, z, AIR_BLOCK);
    }
  }

  @Test
  @DisplayName("assertNever passes while the violation stays absent")
  void assertNeverPassesWithoutTheViolation() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    CLIENT.assertNever(NEVER_DURATION, Until.screen(PAUSE_SCREEN_ID));
  }

  @Test
  @DisplayName("assertNever fails as soon as the violation holds")
  void assertNeverFailsOnTheViolation() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    AssertionError failure =
        Assertions.assertThrows(
            AssertionError.class, () -> CLIENT.assertNever(NEVER_DURATION, Until.noScreen()));

    Assertions.assertTrue(failure.getMessage().contains(Until.NO_SCREEN_ID), failure.getMessage());
  }

  @Test
  @DisplayName("clickAndAwait clicks a button and waits for the screen it opens")
  void clickAndAwaitOpensTheOptions() {
    assumeInputScenario();
    openPauseScreen();

    CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY), Until.screen(OPTIONS_SCREEN_ID));

    Assertions.assertEquals(OPTIONS_SCREEN_ID, CLIENT.screenId());
  }

  @Test
  @DisplayName("isEnabled, isVisible and awaitWidget read the buttons of the pause screen")
  void widgetStateHelpersReadThePauseScreen() {
    assumeInputScenario();
    openPauseScreen();

    Assertions.assertTrue(CLIENT.isEnabled(By.translationKey(OPTIONS_BUTTON_KEY)));
    Assertions.assertTrue(CLIENT.isVisible(By.translationKey(OPTIONS_BUTTON_KEY)));
    JsonValue returnToGame =
        CLIENT.awaitWidget(
            By.translationKey(RETURN_TO_GAME_BUTTON_KEY), widget -> widget.flag(FIELD_ENABLED));
    Assertions.assertTrue(returnToGame.flag(FIELD_ENABLED), returnToGame.toString());
  }

  @Test
  @DisplayName("withIndex picks the same widget as the list of all matches")
  void withIndexPicksTheNthMatch() {
    assumeInputScenario();
    openPauseScreen();
    List<JsonValue> vanillaWidgets = CLIENT.findWidgets(By.fromPackage(VANILLA_PACKAGE));
    Assumptions.assumeTrue(vanillaWidgets.size() > 1, vanillaWidgets.toString());

    JsonValue second = CLIENT.widget(By.fromPackage(VANILLA_PACKAGE).withIndex(1));

    Assertions.assertEquals(vanillaWidgets.get(1).string(By.FIELD_ID), second.string(By.FIELD_ID));
  }

  @Test
  @DisplayName("By.tooltip finds an option of the video settings by its tooltip")
  void tooltipLocatorFindsAVideoOption() {
    assumeInputScenario();
    openPauseScreen();
    CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY), Until.screen(OPTIONS_SCREEN_ID));
    CLIENT.clickAndAwait(
        By.translationKey(VIDEO_SETTINGS_BUTTON_KEY),
        Until.screenInstanceOf(VIDEO_SETTINGS_SCREEN_CLASS));
    List<JsonValue> widgets = CLIENT.widgets();
    JsonValue withTooltip =
        widgets.stream()
            .filter(
                widget ->
                    widget
                        .optionalString(By.FIELD_TOOLTIP)
                        .filter(text -> !text.isBlank())
                        .isPresent())
            .findFirst()
            .orElseGet(() -> Assertions.fail("No video option carries a tooltip: " + widgets));
    String tooltip = withTooltip.string(By.FIELD_TOOLTIP);

    JsonValue located = CLIENT.widget(By.tooltip(tooltip));

    Assertions.assertEquals(withTooltip.string(By.FIELD_ID), located.string(By.FIELD_ID));
  }

  @Test
  @DisplayName("A missing widget lists the widgets the screen offered instead")
  void missingWidgetListsTheOfferedWidgets() {
    assumeInputScenario();
    openPauseScreen();

    WidgetNotFoundException missing =
        Assertions.assertThrows(
            WidgetNotFoundException.class,
            () -> CLIENT.widget(By.text("No widget carries this text"), SHORT_TIMEOUT));

    Assertions.assertTrue(missing.getMessage().contains(PAUSE_SCREEN_ID), missing.getMessage());
    Assertions.assertTrue(missing.getMessage().contains(OPTIONS_BUTTON_KEY), missing.getMessage());
  }

  @Test
  @DisplayName("A timed-out wait lists the actual value of every condition and the open screen")
  void timedOutWaitListsTheActualValues() {
    assumeInputScenario();
    CLIENT.closeAllScreens();

    ConditionNotMetException timedOut =
        Assertions.assertThrows(
            ConditionNotMetException.class,
            () -> CLIENT.await(SHORT_TIMEOUT, Until.screen(OPTIONS_SCREEN_ID)));

    Assertions.assertTrue(timedOut.getMessage().contains("not held"), timedOut.getMessage());
    Assertions.assertTrue(
        timedOut.getMessage().contains("open screen: " + Until.NO_SCREEN_ID),
        timedOut.getMessage());
  }
}
