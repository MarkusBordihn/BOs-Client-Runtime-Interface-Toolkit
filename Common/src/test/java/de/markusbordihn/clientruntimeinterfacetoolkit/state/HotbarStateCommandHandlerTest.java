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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HotbarStateCommandHandlerTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final HotbarStateCommandHandler handler =
      new HotbarStateCommandHandler(this.runtimeStateService);

  @Test
  @DisplayName("The handler requires the self hotbar capability")
  void handlerRequiresHotbarCapability() {
    Assertions.assertEquals("state.hotbar.get", HotbarStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_HOTBAR_SELF.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Without a captured hotbar the result is unavailable but well formed")
  void resultIsUnavailableWithoutHotbar() {
    JsonObject result = CommandFixtures.result(this.handler);

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("hotbar").isJsonNull());
  }

  @Test
  @DisplayName("The hotbar carries the selected slot and all nine slots in order")
  void hotbarCarriesSelectedSlotAndAllSlots() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject hotbar = CommandFixtures.result(this.handler).getAsJsonObject("hotbar");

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
}
