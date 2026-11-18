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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SnapshotJsonGoldenTest {

  private static JsonElement golden(String name) {
    try (InputStream stream = SnapshotJsonGoldenTest.class.getResourceAsStream("/golden/" + name)) {
      Assertions.assertNotNull(stream, "Missing golden file " + name);
      return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read the golden file " + name, e);
    }
  }

  @Test
  @DisplayName("Player state matches the golden file")
  void playerStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.player.json"), StateResponses.player(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("Player state at the menu matches the golden file")
  void playerStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.player.menu.json"), StateResponses.player(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("Hotbar state matches the golden file")
  void hotbarStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.hotbar.json"), StateResponses.hotbar(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("Hotbar state at the menu matches the golden file")
  void hotbarStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.hotbar.menu.json"), StateResponses.hotbar(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("Inventory state matches the golden file")
  void inventoryStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.inventory.json"), StateResponses.inventory(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("An item stack reports its tag as an object and leaves the field out without one")
  void itemStackReportsItsTagAsAnObject() {
    ItemStackSnapshot plain = new ItemStackSnapshot(0, "minecraft:stone", 1, "Stone", 0, 0);

    Assertions.assertFalse(StateResponses.describeItemStack(plain).has("nbt"));
    Assertions.assertEquals(
        JsonParser.parseString("{\"energy\":1234}"),
        StateResponses.describeItemStack(plain.withNbtJson("{\"energy\":1234}")).get("nbt"));
  }

  @Test
  @DisplayName("A block target reports its crack stage and leaves it out while not being mined")
  void blockTargetReportsItsCrackStage() {
    BlockPositionSnapshot position = new BlockPositionSnapshot(10, 63, -3);

    Assertions.assertEquals(
        4,
        StateResponses.describeTarget(
                new TargetSnapshot.Block("minecraft:stone", position, BlockSide.UP, 3.2d, 4))
            .get("destroyStage")
            .getAsInt());
    Assertions.assertFalse(
        StateResponses.describeTarget(
                new TargetSnapshot.Block("minecraft:stone", position, BlockSide.UP, 3.2d))
            .has("destroyStage"));
  }

  @Test
  @DisplayName("Inventory state at the menu matches the golden file")
  void inventoryStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.inventory.menu.json"), StateResponses.inventory(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("A block target matches the golden file")
  void blockTargetMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.target.block.json"), StateResponses.target(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("An entity target matches the golden file")
  void entityTargetMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.target.entity.json"),
        StateResponses.target(SnapshotFixtures.inWorldLookingAt(SnapshotFixtures.entityTarget())));
  }

  @Test
  @DisplayName("A target hitting nothing matches the golden file")
  void missedTargetMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.target.miss.json"),
        StateResponses.target(SnapshotFixtures.inWorldLookingAt(TargetSnapshot.MISS)));
  }

  @Test
  @DisplayName("Target state at the menu matches the golden file")
  void targetStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.target.menu.json"), StateResponses.target(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("World state matches the golden file")
  void worldStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.world.json"), StateResponses.world(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("World state at the menu matches the golden file")
  void worldStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.world.menu.json"), StateResponses.world(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("Screen state matches the golden file")
  void screenStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.screen.json"), StateResponses.screen(SnapshotFixtures.inWorld()));
  }

  @Test
  @DisplayName("Screen state at the menu matches the golden file")
  void screenStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.screen.menu.json"), StateResponses.screen(SnapshotFixtures.atMenu()));
  }

  @Test
  @DisplayName("Screen state before the first capture matches the golden file")
  void screenStateWithoutCaptureMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.screen.unavailable.json"), StateResponses.screen(RuntimeSnapshot.EMPTY));
  }

  @Test
  @DisplayName("Profile state matches the golden file")
  void profileStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.profile.json"), StateResponses.profile(SnapshotFixtures.profile()));
  }

  @Test
  @DisplayName("Profile state with undecoded textures matches the golden file")
  void pendingProfileStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.profile.pending.json"),
        StateResponses.profile(SnapshotFixtures.pendingProfile()));
  }

  @Test
  @DisplayName("Profile state before the first capture matches the golden file")
  void profileStateWithoutCaptureMatchesGoldenFile() {
    Assertions.assertEquals(golden("state.profile.unavailable.json"), StateResponses.profile(null));
  }

  @Test
  @DisplayName("A bundled read matches the golden file")
  void bundledStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("state.bundle.json"),
        StateResponses.bundle(
            EnumSet.of(
                StateSection.PLAYER, StateSection.WORLD, StateSection.SCREEN, StateSection.PROFILE),
            SnapshotFixtures.inWorld(),
            SnapshotFixtures.profile()));
  }

  @Test
  @DisplayName("Serialization keeps the null fields of the unavailable shape")
  void serializationKeepsNullFields() {
    JsonObject result = StateResponses.player(SnapshotFixtures.atMenu());

    String json = MessageCodec.toJson(result);
    Assertions.assertTrue(json.contains("\"player\":null"), json);
    Assertions.assertTrue(json.contains("\"gameTick\":null"), json);
  }
}
