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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StateResponsesTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final LocalProfileService localProfileService = new LocalProfileService();

  @AfterEach
  void stopProfileService() {
    this.localProfileService.stop();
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
  @DisplayName("A profile without textures carries the name, the UUID and the classic model")
  void profileWithoutTexturesCarriesNameAndUuid() {
    this.localProfileService.update(
        new ProfileSource(SnapshotFixtures.PROFILE_NAME, SnapshotFixtures.PROFILE_UUID, null));

    JsonObject result = StateResponses.profile(this.localProfileService.latest());
    JsonObject profile = result.getAsJsonObject("profile");

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.has("pending"));
    Assertions.assertEquals(SnapshotFixtures.PROFILE_NAME, profile.get("name").getAsString());
    Assertions.assertEquals(
        SnapshotFixtures.PROFILE_UUID.toString(), profile.get("uuid").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("skin").get("url").isJsonNull());
    Assertions.assertEquals(
        SkinModel.CLASSIC.wireName(), profile.getAsJsonObject("skin").get("model").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("cape").get("url").isJsonNull());
  }
}
