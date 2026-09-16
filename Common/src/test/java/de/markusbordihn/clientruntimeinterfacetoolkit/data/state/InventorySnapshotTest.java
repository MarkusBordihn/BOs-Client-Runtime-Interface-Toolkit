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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InventorySnapshotTest {

  private static final ItemStackSnapshot EMPTY_CURSOR =
      ItemStackSnapshot.empty(InventorySnapshot.CURSOR_SLOT);

  private static List<ItemStackSnapshot> emptySlots(int count) {
    List<ItemStackSnapshot> slots = new ArrayList<>(count);
    for (int slot = 0; slot < count; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }

    return slots;
  }

  @Test
  @DisplayName("An inventory needs exactly forty one slots")
  void inventoryNeedsExactlyFortyOneSlots() {
    for (int count :
        new int[] {0, InventorySnapshot.SLOT_COUNT - 1, InventorySnapshot.SLOT_COUNT + 1}) {
      Assertions.assertThrows(
          IllegalArgumentException.class,
          () -> new InventorySnapshot(0, emptySlots(count), EMPTY_CURSOR),
          count + " slots were accepted.");
    }
  }

  @Test
  @DisplayName("Every slot sits at the index it names")
  void everySlotSitsAtTheIndexItNames() {
    List<ItemStackSnapshot> slots = emptySlots(InventorySnapshot.SLOT_COUNT);
    slots.set(9, ItemStackSnapshot.empty(10));

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> new InventorySnapshot(0, slots, EMPTY_CURSOR));
  }

  @Test
  @DisplayName("The carried stack sits outside the slot range")
  void carriedStackSitsOutsideTheSlotRange() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            new InventorySnapshot(
                0, emptySlots(InventorySnapshot.SLOT_COUNT), ItemStackSnapshot.empty(0)));
  }

  @Test
  @DisplayName("The index ranges follow the vanilla inventory layout")
  void indexRangesFollowTheVanillaLayout() {
    Assertions.assertEquals(0, InventorySnapshot.FIRST_HOTBAR_SLOT);
    Assertions.assertEquals(HotbarSnapshot.SLOT_COUNT, InventorySnapshot.FIRST_MAIN_SLOT);
    Assertions.assertEquals(36, InventorySnapshot.FIRST_ARMOR_SLOT);
    Assertions.assertEquals(40, InventorySnapshot.OFFHAND_SLOT);
    Assertions.assertEquals(InventorySnapshot.OFFHAND_SLOT + 1, InventorySnapshot.SLOT_COUNT);
  }

  @Test
  @DisplayName("The slot list is copied and cannot be changed afterwards")
  void slotListIsCopied() {
    List<ItemStackSnapshot> slots = emptySlots(InventorySnapshot.SLOT_COUNT);
    InventorySnapshot inventory = new InventorySnapshot(0, slots, EMPTY_CURSOR);
    slots.set(0, new ItemStackSnapshot(0, "minecraft:stone", 1, "Stone", 0, 0));

    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, inventory.slots().get(0).item());
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> inventory.slots().set(0, ItemStackSnapshot.empty(0)));
  }
}
