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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.SlotDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;

public final class GuiResponses {

  private GuiResponses() {}

  public static JsonObject gui(long sequence, GuiSnapshot gui) {
    JsonObject result = new JsonObject();
    result.addProperty("sequence", sequence);
    result.addProperty("available", gui.open());
    result.addProperty("scope", SubjectScope.SELF.name());
    result.addProperty("truncated", gui.truncated());
    result.add("screen", StateResponses.describeScreen(gui.screen()));
    result.add("widgets", describeWidgets(gui));
    result.add("slots", describeSlots(gui));
    return result;
  }

  public static JsonElement describeTarget(GuiTarget target) {
    if (target == null) {
      return JsonNull.INSTANCE;
    }

    JsonObject described = new JsonObject();
    described.addProperty("id", target.id());
    described.addProperty("role", target.role().wireName());
    described.addProperty("slot", target.slotIndex());
    described.addProperty("enabled", target.enabled());
    described.add("bounds", describeBounds(target.bounds()));
    return described;
  }

  private static JsonArray describeWidgets(GuiSnapshot gui) {
    JsonArray widgets = new JsonArray();
    for (WidgetDescriptor widget : gui.widgets()) {
      widgets.add(describeWidget(widget));
    }

    return widgets;
  }

  private static JsonObject describeWidget(WidgetDescriptor widget) {
    JsonObject described = new JsonObject();
    described.addProperty("id", widget.id());
    described.addProperty("role", widget.role().wireName());
    described.addProperty("className", widget.className());
    described.addProperty("text", widget.text());
    described.addProperty("translationKey", widget.translationKey());
    described.addProperty("tooltip", widget.tooltip());
    described.addProperty("tooltipTranslationKey", widget.tooltipTranslationKey());
    described.add("bounds", describeBounds(widget.bounds()));
    described.addProperty("enabled", widget.enabled());
    described.addProperty("visible", widget.visible());
    described.addProperty("focused", widget.focused());
    described.addProperty("hovered", widget.hovered());
    described.addProperty("value", widget.value());
    return described;
  }

  private static JsonArray describeSlots(GuiSnapshot gui) {
    JsonArray slots = new JsonArray();
    for (SlotDescriptor slot : gui.slots()) {
      slots.add(describeSlot(slot));
    }

    return slots;
  }

  private static JsonObject describeSlot(SlotDescriptor slot) {
    JsonObject described = new JsonObject();
    described.addProperty("index", slot.index());
    described.addProperty("active", slot.active());
    described.add("item", StateResponses.describeItemStack(slot.item()));
    return described;
  }

  private static JsonObject describeBounds(WidgetBounds bounds) {
    JsonObject center = new JsonObject();
    center.addProperty("x", bounds.centerX());
    center.addProperty("y", bounds.centerY());

    JsonObject described = new JsonObject();
    described.addProperty("x", bounds.x());
    described.addProperty("y", bounds.y());
    described.addProperty("width", bounds.width());
    described.addProperty("height", bounds.height());
    described.add("center", center);
    return described;
  }
}
