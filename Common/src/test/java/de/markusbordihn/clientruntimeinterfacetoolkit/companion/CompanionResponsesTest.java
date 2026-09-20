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

package de.markusbordihn.clientruntimeinterfacetoolkit.companion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CompanionStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemStackField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompanionResponsesTest {

  private static final int SELECTED_SLOT_WITH_SWORD = 0;

  private static JsonElement golden(String name) {
    try (InputStream stream = CompanionResponsesTest.class.getResourceAsStream("/golden/" + name)) {
      Assertions.assertNotNull(stream, "Missing golden file " + name);
      return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read the golden file " + name, e);
    }
  }

  @Test
  @DisplayName("Companion state matches the golden file")
  void companionStateMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("companion.state.json"),
        CompanionResponses.state(SnapshotFixtures.inWorld(), SnapshotFixtures.profile()));
  }

  @Test
  @DisplayName("Companion state at the menu matches the golden file")
  void companionStateAtMenuMatchesGoldenFile() {
    Assertions.assertEquals(
        golden("companion.state.menu.json"),
        CompanionResponses.state(SnapshotFixtures.atMenu(), SnapshotFixtures.profile()));
  }

  @Test
  @DisplayName("The held item is the selected hotbar slot")
  void heldItemIsTheSelectedHotbarSlot() {
    HotbarSnapshot hotbar =
        new HotbarSnapshot(SELECTED_SLOT_WITH_SWORD, SnapshotFixtures.hotbar().slots());
    RuntimeSnapshot snapshot =
        SnapshotFixtures.snapshot(
            SnapshotFixtures.SEQUENCE,
            ConnectionMode.SINGLEPLAYER,
            SnapshotFixtures.player(),
            hotbar,
            SnapshotFixtures.containerScreen());

    JsonObject heldItem =
        CompanionResponses.state(snapshot, SnapshotFixtures.profile())
            .getAsJsonObject(CompanionStateField.HELD_ITEM.wireName());

    Assertions.assertEquals(
        "minecraft:stone_sword", heldItem.get(ItemStackField.ITEM.wireName()).getAsString());
  }

  @Test
  @DisplayName("Serialization keeps the null fields of the menu shape")
  void serializationKeepsNullFields() {
    String json =
        MessageCodec.toJson(
            CompanionResponses.state(SnapshotFixtures.atMenu(), SnapshotFixtures.profile()));

    Assertions.assertTrue(json.contains("\"vitals\":null"), json);
    Assertions.assertTrue(json.contains("\"heldItem\":null"), json);
    Assertions.assertTrue(json.contains("\"target\":null"), json);
  }
}
