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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.SlotDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetMatch;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class WidgetResolver {

  private static final int MAX_REPORTED_CANDIDATES = 8;
  private static final ApiError DISABLED_WIDGET =
      ApiError.policyDenied("The widget is disabled and does not accept the action.");

  private WidgetResolver() {}

  public static WidgetMatch resolve(
      GuiSnapshot snapshot, WidgetTarget target, boolean requireEnabled) {
    if (target instanceof WidgetTarget.ById byId) {
      return byIdentifier(snapshot, byId.id(), requireEnabled);
    }
    if (target instanceof WidgetTarget.ByText byText) {
      return byPredicate(
          snapshot,
          widget -> byText.text().equals(widget.text()),
          "text " + byText.text(),
          byText.index(),
          requireEnabled);
    }
    if (target instanceof WidgetTarget.ByTranslationKey byTranslationKey) {
      return byPredicate(
          snapshot,
          widget -> byTranslationKey.translationKey().equals(widget.translationKey()),
          "translationKey " + byTranslationKey.translationKey(),
          byTranslationKey.index(),
          requireEnabled);
    }
    if (target instanceof WidgetTarget.BySlot bySlot) {
      return bySlotIndex(snapshot, bySlot.slot());
    }

    WidgetTarget.ByPosition byPosition = (WidgetTarget.ByPosition) target;
    return WidgetMatch.of(GuiTarget.atPoint(byPosition.x(), byPosition.y()));
  }

  public static WidgetMatch resolveFocusedEditBox(GuiSnapshot snapshot) {
    for (WidgetDescriptor widget : snapshot.widgets()) {
      if (widget.focused() && widget.role() == WidgetRole.EDIT_BOX) {
        return WidgetMatch.of(widget);
      }
    }

    return WidgetMatch.refusedWith(
        ApiError.invalidParams("No edit box is focused, so a target is required."));
  }

  private static WidgetMatch byIdentifier(GuiSnapshot snapshot, String id, boolean requireEnabled) {
    for (WidgetDescriptor widget : snapshot.widgets()) {
      if (!widget.id().equals(id)) {
        continue;
      }

      if (requireEnabled && !widget.enabled()) {
        return WidgetMatch.refusedWith(DISABLED_WIDGET);
      }

      return WidgetMatch.of(widget);
    }

    return WidgetMatch.refusedWith(ApiError.invalidParams("No widget with id " + id + " is open."));
  }

  private static WidgetMatch byPredicate(
      GuiSnapshot snapshot,
      Predicate<WidgetDescriptor> matches,
      String description,
      int index,
      boolean requireEnabled) {
    List<WidgetDescriptor> visible =
        snapshot.widgets().stream().filter(WidgetDescriptor::visible).filter(matches).toList();
    if (visible.isEmpty()) {
      return WidgetMatch.refusedWith(
          ApiError.invalidParams("No visible widget with " + description + " is open."));
    }

    List<WidgetDescriptor> candidates =
        requireEnabled ? visible.stream().filter(WidgetDescriptor::enabled).toList() : visible;
    if (candidates.isEmpty()) {
      return WidgetMatch.refusedWith(DISABLED_WIDGET);
    }
    if (index != WidgetTarget.NO_INDEX) {
      if (index >= candidates.size()) {
        return WidgetMatch.refusedWith(
            ApiError.invalidParams(
                "Only "
                    + candidates.size()
                    + " widgets match "
                    + description
                    + ", so index "
                    + index
                    + " does not exist."));
      }

      return WidgetMatch.of(candidates.get(index));
    }
    if (candidates.size() > 1) {
      return WidgetMatch.refusedWith(
          ApiError.invalidParams(
              "More than one widget matches "
                  + description
                  + ": "
                  + identifiers(candidates)
                  + "."));
    }

    return WidgetMatch.of(candidates.get(0));
  }

  private static WidgetMatch bySlotIndex(GuiSnapshot snapshot, int index) {
    for (SlotDescriptor slot : snapshot.slots()) {
      if (slot.index() == index) {
        return WidgetMatch.of(GuiTarget.of(slot));
      }
    }

    return WidgetMatch.refusedWith(
        ApiError.invalidParams("No slot with index " + index + " is open."));
  }

  private static String identifiers(List<WidgetDescriptor> candidates) {
    String identifiers =
        candidates.stream()
            .limit(MAX_REPORTED_CANDIDATES)
            .map(WidgetDescriptor::id)
            .collect(Collectors.joining(", "));
    if (candidates.size() > MAX_REPORTED_CANDIDATES) {
      return identifiers + ", ...";
    }

    return identifiers;
  }
}
