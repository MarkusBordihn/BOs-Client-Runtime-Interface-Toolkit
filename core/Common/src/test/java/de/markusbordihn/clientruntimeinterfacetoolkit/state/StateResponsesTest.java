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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StateResponsesTest {

  private static final String NAME = "Steve";
  private static final UUID UUID_VALUE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final LocalProfileService localProfileService = new LocalProfileService();

  @AfterEach
  void stopProfileService() {
    this.localProfileService.stop();
  }

  @Test
  @DisplayName("Without a captured player the result is unavailable but well formed")
  void playerIsUnavailableWithoutPlayer() {
    JsonObject result = StateResponses.player(this.runtimeStateService.latest());

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("player").isJsonNull());
    Assertions.assertTrue(result.get("gameTick").isJsonNull());
    Assertions.assertEquals(SubjectScope.SELF.name(), result.get("scope").getAsString());
  }

  @Test
  @DisplayName("The player result serves the latest published snapshot")
  void playerServesLatestSnapshot() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result = StateResponses.player(this.runtimeStateService.latest());

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertEquals(1L, result.get("sequence").getAsLong());
    Assertions.assertEquals(SnapshotFixtures.GAME_TICK, result.get("gameTick").getAsLong());
    Assertions.assertEquals(
        "minecraft:overworld", result.getAsJsonObject("player").get("dimension").getAsString());
  }

  @Test
  @DisplayName("Without a captured hotbar the result is unavailable but well formed")
  void hotbarIsUnavailableWithoutHotbar() {
    JsonObject result = StateResponses.hotbar(this.runtimeStateService.latest());

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("hotbar").isJsonNull());
  }

  @Test
  @DisplayName("The hotbar carries the selected slot and all nine slots in order")
  void hotbarCarriesSelectedSlotAndAllSlots() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject hotbar =
        StateResponses.hotbar(this.runtimeStateService.latest()).getAsJsonObject("hotbar");

    Assertions.assertEquals(2, hotbar.get("selectedSlot").getAsInt());
    Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, hotbar.getAsJsonArray("slots").size());
    for (int slot = 0; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      Assertions.assertEquals(
          slot, hotbar.getAsJsonArray("slots").get(slot).getAsJsonObject().get("slot").getAsInt());
    }
    Assertions.assertEquals(
        "minecraft:stone_sword",
        hotbar.getAsJsonArray("slots").get(0).getAsJsonObject().get("item").getAsString());
  }

  @Test
  @DisplayName("Before the first tick the screen result is unavailable but well formed")
  void screenIsUnavailableBeforeTheFirstTick() {
    JsonObject result = StateResponses.screen(this.runtimeStateService.latest());

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.getAsJsonObject("screen").get("open").getAsBoolean());
    Assertions.assertEquals(0, result.getAsJsonObject("window").get("width").getAsInt());
  }

  @Test
  @DisplayName("An open screen carries its identifier, title and kind")
  void openScreenCarriesIdentifierTitleAndKind() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject screen =
        StateResponses.screen(this.runtimeStateService.latest()).getAsJsonObject("screen");

    Assertions.assertTrue(screen.get("open").getAsBoolean());
    Assertions.assertEquals("minecraft:inventory", screen.get("id").getAsString());
    Assertions.assertEquals("Crafting", screen.get("title").getAsString());
    Assertions.assertEquals("container.crafting", screen.get("titleKey").getAsString());
    Assertions.assertFalse(screen.get("isPauseScreen").getAsBoolean());
    Assertions.assertTrue(screen.get("isContainerScreen").getAsBoolean());
  }

  @Test
  @DisplayName("A closed screen is reported as available without any screen details")
  void closedScreenIsReportedWithoutDetails() {
    this.runtimeStateService.publish(
        RuntimeSnapshot.captured(
            ConnectionMode.SINGLEPLAYER,
            SnapshotFixtures.GAME_TICK,
            SnapshotFixtures.player(),
            SnapshotFixtures.hotbar(),
            ScreenSnapshot.CLOSED,
            SnapshotFixtures.window(),
            SnapshotFixtures.cursor()));

    JsonObject result = StateResponses.screen(this.runtimeStateService.latest());
    JsonObject screen = result.getAsJsonObject("screen");

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(screen.get("open").getAsBoolean());
    Assertions.assertFalse(screen.get("loadingOverlay").getAsBoolean());
    Assertions.assertEquals(2, screen.size());
  }

  @Test
  @DisplayName("The window and the cursor travel with the screen state")
  void windowAndCursorTravelWithTheScreenState() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result = StateResponses.screen(this.runtimeStateService.latest());
    JsonObject window = result.getAsJsonObject("window");
    JsonObject cursor = result.getAsJsonObject("cursor");

    Assertions.assertEquals(1920, window.get("width").getAsInt());
    Assertions.assertEquals(3, window.get("guiScale").getAsInt());
    Assertions.assertEquals(640, window.get("guiWidth").getAsInt());
    Assertions.assertTrue(window.get("focused").getAsBoolean());
    Assertions.assertFalse(window.get("minimized").getAsBoolean());
    Assertions.assertEquals(320.0d, cursor.get("x").getAsDouble());
    Assertions.assertEquals(180.5d, cursor.get("y").getAsDouble());
    Assertions.assertEquals("gui", cursor.get("space").getAsString());
  }

  @Test
  @DisplayName("Before the first capture the profile result is unavailable but well formed")
  void profileIsUnavailableWithoutProfile() {
    JsonObject result = StateResponses.profile(this.localProfileService.latest());

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("profile").isJsonNull());
  }

  @Test
  @DisplayName("A profile without textures carries the name, the UUID and the classic model")
  void profileWithoutTexturesCarriesNameAndUuid() {
    this.localProfileService.update(new ProfileSource(NAME, UUID_VALUE, null));

    JsonObject result = StateResponses.profile(this.localProfileService.latest());
    JsonObject profile = result.getAsJsonObject("profile");

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.has("pending"));
    Assertions.assertEquals(NAME, profile.get("name").getAsString());
    Assertions.assertEquals(UUID_VALUE.toString(), profile.get("uuid").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("skin").get("url").isJsonNull());
    Assertions.assertEquals(
        SkinModel.CLASSIC.wireName(), profile.getAsJsonObject("skin").get("model").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("cape").get("url").isJsonNull());
  }
}
