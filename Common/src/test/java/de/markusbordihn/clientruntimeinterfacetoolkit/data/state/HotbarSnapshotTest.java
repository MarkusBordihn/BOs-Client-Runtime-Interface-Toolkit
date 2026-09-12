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

class HotbarSnapshotTest {

  private static List<ItemStackSnapshot> emptySlots(int count) {
    List<ItemStackSnapshot> slots = new ArrayList<>(count);
    for (int slot = 0; slot < count; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }

    return slots;
  }

  @Test
  @DisplayName("A hotbar needs exactly nine slots")
  void hotbarNeedsExactlyNineSlots() {
    for (int count : new int[] {0, HotbarSnapshot.SLOT_COUNT - 1, HotbarSnapshot.SLOT_COUNT + 1}) {
      Assertions.assertThrows(
          IllegalArgumentException.class,
          () -> new HotbarSnapshot(0, emptySlots(count)),
          count + " slots were accepted.");
    }
  }

  @Test
  @DisplayName("The slot list is copied and cannot be changed afterwards")
  void slotListIsCopied() {
    List<ItemStackSnapshot> slots = emptySlots(HotbarSnapshot.SLOT_COUNT);
    HotbarSnapshot hotbar = new HotbarSnapshot(0, slots);
    slots.set(0, new ItemStackSnapshot(0, "minecraft:stone", 1, "Stone", 0, 0));

    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, hotbar.slots().get(0).item());
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> hotbar.slots().set(0, ItemStackSnapshot.empty(0)));
  }

  @Test
  @DisplayName("An empty slot is normalized to air without a count or damage")
  void emptySlotIsNormalizedToAir() {
    ItemStackSnapshot empty = ItemStackSnapshot.empty(7);

    Assertions.assertEquals(7, empty.slot());
    Assertions.assertEquals(ItemStackSnapshot.AIR_ITEM, empty.item());
    Assertions.assertEquals(0, empty.count());
    Assertions.assertEquals("", empty.displayName());
    Assertions.assertEquals(0, empty.damage());
    Assertions.assertEquals(0, empty.maxDamage());
  }
}
