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

import com.mojang.serialization.JsonOps;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class ItemStackCapture {

  private ItemStackCapture() {}

  @SuppressWarnings("deprecation")
  public static ItemStackSnapshot capture(int slot, ItemStack itemStack) {
    if (itemStack.isEmpty()) {
      return ItemStackSnapshot.empty(slot);
    }

    return new ItemStackSnapshot(
        slot,
        BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString(),
        itemStack.getCount(),
        itemStack.getHoverName().getString(),
        itemStack.getDamageValue(),
        itemStack.getMaxDamage());
  }

  public static ItemStackSnapshot captureWithNbt(
      int slot, ItemStack itemStack, HolderLookup.Provider registries) {
    ItemStackSnapshot snapshot = capture(slot, itemStack);
    if (itemStack.isEmpty() || itemStack.getComponentsPatch().isEmpty()) {
      return snapshot;
    }

    return DataComponentPatch.CODEC
        .encodeStart(
            registries.createSerializationContext(JsonOps.INSTANCE),
            itemStack.getComponentsPatch())
        .result()
        .map(json -> snapshot.withNbtJson(json.toString()))
        .orElse(snapshot);
  }
}
