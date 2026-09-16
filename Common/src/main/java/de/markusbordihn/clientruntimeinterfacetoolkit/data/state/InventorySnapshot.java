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

import java.util.List;
import java.util.Objects;

public record InventorySnapshot(
    int selectedSlot, List<ItemStackSnapshot> slots, ItemStackSnapshot cursor) {

  public static final int FIRST_HOTBAR_SLOT = 0;
  public static final int FIRST_MAIN_SLOT = 9;
  public static final int FIRST_ARMOR_SLOT = 36;
  public static final int OFFHAND_SLOT = 40;
  public static final int SLOT_COUNT = 41;
  public static final int CURSOR_SLOT = -1;

  public InventorySnapshot {
    slots = List.copyOf(slots);
    Objects.requireNonNull(cursor, "cursor");
    if (slots.size() != SLOT_COUNT) {
      throw new IllegalArgumentException(
          "An inventory snapshot needs exactly " + SLOT_COUNT + " slots.");
    }
    for (int index = 0; index < SLOT_COUNT; index++) {
      if (slots.get(index).slot() != index) {
        throw new IllegalArgumentException(
            "An inventory snapshot needs slot " + index + " at index " + index + ".");
      }
    }
    if (cursor.slot() != CURSOR_SLOT) {
      throw new IllegalArgumentException(
          "The carried stack of an inventory snapshot needs slot " + CURSOR_SLOT + ".");
    }
  }
}
