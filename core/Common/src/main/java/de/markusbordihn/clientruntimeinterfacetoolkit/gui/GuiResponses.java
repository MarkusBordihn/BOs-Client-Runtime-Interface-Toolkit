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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiBoundsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiSlotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiTargetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.GuiWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PointField;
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
    result.addProperty(ResponseField.SEQUENCE.wireName(), sequence);
    result.addProperty(ResponseField.AVAILABLE.wireName(), gui.open());
    result.addProperty(ResponseField.SCOPE.wireName(), SubjectScope.SELF.name());
    result.addProperty(ResponseField.TRUNCATED.wireName(), gui.truncated());
    result.addProperty("frameObserved", gui.frameObserved());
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
    described.addProperty(GuiTargetField.ID.wireName(), target.id());
    described.addProperty(GuiTargetField.ROLE.wireName(), target.role().wireName());
    described.addProperty(GuiTargetField.SLOT.wireName(), target.slotIndex());
    described.addProperty(GuiTargetField.ENABLED.wireName(), target.enabled());
    described.add(GuiTargetField.BOUNDS.wireName(), describeBounds(target.bounds()));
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
    described.addProperty(GuiWidgetField.ID.wireName(), widget.id());
    described.addProperty(GuiWidgetField.ROLE.wireName(), widget.role().wireName());
    described.addProperty(GuiWidgetField.CLASS_NAME.wireName(), widget.className());
    described.addProperty(GuiWidgetField.TEXT.wireName(), widget.text());
    described.addProperty(GuiWidgetField.TEXT_WIDTH.wireName(), widget.textWidth());
    described.addProperty(GuiWidgetField.TRANSLATION_KEY.wireName(), widget.translationKey());
    described.addProperty(GuiWidgetField.TOOLTIP.wireName(), widget.tooltip());
    described.addProperty(
        GuiWidgetField.TOOLTIP_TRANSLATION_KEY.wireName(), widget.tooltipTranslationKey());
    described.add(GuiWidgetField.BOUNDS.wireName(), describeBounds(widget.bounds()));
    described.addProperty(GuiWidgetField.ENABLED.wireName(), widget.enabled());
    described.addProperty(GuiWidgetField.VISIBLE.wireName(), widget.visible());
    described.addProperty(GuiWidgetField.FOCUSED.wireName(), widget.focused());
    described.addProperty(GuiWidgetField.HOVERED.wireName(), widget.hovered());
    described.addProperty(GuiWidgetField.CLIPPED.wireName(), widget.clipped());
    described.addProperty(GuiWidgetField.VALUE.wireName(), widget.value());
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
    described.addProperty(GuiSlotField.INDEX.wireName(), slot.index());
    described.addProperty(GuiSlotField.ACTIVE.wireName(), slot.active());
    described.add(GuiSlotField.BOUNDS.wireName(), describeBounds(slot.bounds()));
    described.add(GuiSlotField.ITEM.wireName(), StateResponses.describeItemStack(slot.item()));
    return described;
  }

  private static JsonObject describeBounds(WidgetBounds bounds) {
    JsonObject center = new JsonObject();
    center.addProperty(PointField.X.wireName(), bounds.centerX());
    center.addProperty(PointField.Y.wireName(), bounds.centerY());

    JsonObject described = new JsonObject();
    described.addProperty(GuiBoundsField.X.wireName(), bounds.x());
    described.addProperty(GuiBoundsField.Y.wireName(), bounds.y());
    described.addProperty(GuiBoundsField.WIDTH.wireName(), bounds.width());
    described.addProperty(GuiBoundsField.HEIGHT.wireName(), bounds.height());
    described.add(GuiBoundsField.CENTER.wireName(), center);
    return described;
  }
}
