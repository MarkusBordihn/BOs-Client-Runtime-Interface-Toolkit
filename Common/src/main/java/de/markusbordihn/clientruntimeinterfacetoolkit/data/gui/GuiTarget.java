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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.gui;

import java.util.Objects;

public record GuiTarget(
    String id, WidgetRole role, WidgetBounds bounds, boolean enabled, Integer slotIndex) {

  public GuiTarget {
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(bounds, "bounds");
  }

  public static GuiTarget of(WidgetDescriptor widget) {
    return new GuiTarget(widget.id(), widget.role(), widget.bounds(), widget.enabled(), null);
  }

  public static GuiTarget of(SlotDescriptor slot) {
    return new GuiTarget(
        null, WidgetRole.CONTAINER, WidgetBounds.EMPTY, slot.active(), slot.index());
  }

  public static GuiTarget atPoint(double x, double y) {
    return new GuiTarget(null, WidgetRole.UNKNOWN, WidgetBounds.atPoint(x, y), true, null);
  }

  public boolean isSlot() {
    return this.slotIndex != null;
  }
}
