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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class InventoryCapture {

  private static final int CURSOR_INDEX = InventorySnapshot.SLOT_COUNT;

  private final ItemStack[] capturedStacks = new ItemStack[InventorySnapshot.SLOT_COUNT + 1];
  private final ItemStackSnapshot[] capturedSnapshots =
      new ItemStackSnapshot[InventorySnapshot.SLOT_COUNT + 1];

  private InventorySnapshot captured;

  public InventorySnapshot capture(Inventory inventory, ItemStack carried) {
    boolean changed =
        this.captured == null || this.captured.selectedSlot() != inventory.getSelectedSlot();
    RegistryAccess registries = inventory.player.registryAccess();
    for (int slot = 0; slot < InventorySnapshot.SLOT_COUNT; slot++) {
      changed |= this.refresh(slot, slot, inventory.getItem(slot), registries);
    }
    changed |= this.refresh(CURSOR_INDEX, InventorySnapshot.CURSOR_SLOT, carried, registries);

    if (!changed) {
      return this.captured;
    }

    List<ItemStackSnapshot> slots =
        List.of(Arrays.copyOf(this.capturedSnapshots, InventorySnapshot.SLOT_COUNT));
    this.captured =
        new InventorySnapshot(
            inventory.getSelectedSlot(), slots, this.capturedSnapshots[CURSOR_INDEX]);
    return this.captured;
  }

  private boolean refresh(int index, int slot, ItemStack itemStack, RegistryAccess registries) {
    ItemStack capturedStack = this.capturedStacks[index];
    if (capturedStack != null && ItemStack.matches(capturedStack, itemStack)) {
      return false;
    }

    this.capturedStacks[index] = itemStack.copy();
    this.capturedSnapshots[index] = ItemStackCapture.captureWithNbt(slot, itemStack, registries);
    return true;
  }
}
