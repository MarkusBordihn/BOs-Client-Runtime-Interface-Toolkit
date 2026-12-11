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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

public final class GuiRegionWidgets {

  private GuiRegionWidgets() {}

  public static List<WidgetDescriptor> widgetsOf(
      List<GuiRegion> regions,
      String screenClassName,
      CursorSnapshot cursor,
      WidgetBounds frameBounds,
      ToIntFunction<String> textWidth,
      Consumer<String> duplicateIdReporter) {
    Set<String> describedIds = new HashSet<>();
    List<WidgetDescriptor> widgets = new ArrayList<>(regions.size());
    for (GuiRegion region : regions) {
      if (!describedIds.add(region.id())) {
        duplicateIdReporter.accept(region.id());
        continue;
      }

      widgets.add(describe(region, screenClassName, cursor, frameBounds, textWidth));
    }

    return widgets;
  }

  private static WidgetDescriptor describe(
      GuiRegion region,
      String screenClassName,
      CursorSnapshot cursor,
      WidgetBounds frameBounds,
      ToIntFunction<String> textWidth) {
    WidgetBounds bounds = region.bounds();
    WidgetDescriptor descriptor =
        new WidgetDescriptor(
            region.id(),
            region.role(),
            screenClassName,
            region.text(),
            region.text() == null ? 0 : textWidth.applyAsInt(region.text()),
            region.translationKey(),
            null,
            null,
            bounds,
            region.enabled(),
            true,
            false,
            bounds.contains(cursor.x(), cursor.y()),
            frameBounds != null && !frameBounds.contains(bounds),
            region.value());
    if (region.tooltip() == null) {
      return descriptor;
    }

    return descriptor.withTooltip(region.tooltip(), region.tooltipTranslationKey());
  }
}
