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

public record ItemStackSnapshot(
    int slot,
    String item,
    int count,
    String displayName,
    int damage,
    int maxDamage,
    String nbtJson) {

  public static final String AIR_ITEM = "minecraft:air";
  public static final String NO_NBT = "";

  public ItemStackSnapshot(
      int slot, String item, int count, String displayName, int damage, int maxDamage) {
    this(slot, item, count, displayName, damage, maxDamage, NO_NBT);
  }

  public static ItemStackSnapshot empty(int slot) {
    return new ItemStackSnapshot(slot, AIR_ITEM, 0, "", 0, 0);
  }

  public ItemStackSnapshot withNbtJson(String json) {
    return new ItemStackSnapshot(
        this.slot, this.item, this.count, this.displayName, this.damage, this.maxDamage, json);
  }
}
