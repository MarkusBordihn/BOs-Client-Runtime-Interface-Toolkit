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

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutIssue;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class LayoutInspection {

  private static final String ID_SEPARATOR = ".";
  private static final Pattern TRANSLATION_KEY =
      Pattern.compile("^(?=.*[a-z])[a-z0-9_-]+(\\.[a-z0-9_/-]+){2,}$");
  // A server address or a file name has the shape of a key, but no key ends in a domain or a type.
  private static final Set<String> NON_KEY_LAST_SEGMENTS =
      Set.of(
          "com",
          "net",
          "org",
          "io",
          "gg",
          "de",
          "co",
          "uk",
          "eu",
          "me",
          "dev",
          "app",
          "info",
          "toml",
          "json",
          "json5",
          "properties",
          "cfg",
          "conf",
          "txt",
          "log",
          "png",
          "jpg",
          "ogg",
          "nbt",
          "snbt",
          "dat",
          "jar",
          "zip",
          "mcmeta",
          "yml",
          "yaml");
  private static final Set<WidgetRole> CONTAINER_ROLES =
      Set.of(WidgetRole.LIST, WidgetRole.CONTAINER, WidgetRole.IMAGE);
  private static final Set<WidgetRole> SCROLLING_TEXT_ROLES =
      Set.of(WidgetRole.BUTTON, WidgetRole.CYCLE, WidgetRole.SLIDER, WidgetRole.TAB);

  // AbstractWidget.renderScrollingString keeps 2 pixels free on each side and scrolls the rest.
  private static final int TEXT_MARGIN = 2;

  // An ImageButton only narrates its message, a PlainTextButton is exactly as wide as its text.
  // Matched by simple name, so the client class quarantine check stays free of string hits.
  private static final String VANILLA_PACKAGE = "net.minecraft.";
  private static final Set<String> VANILLA_BUTTONS_WITHOUT_SCROLLING_TEXT =
      Set.of("ImageButton", "PlainTextButton");

  private LayoutInspection() {}

  public static List<LayoutIssue> inspect(StateCondition.LayoutClean layoutClean, GuiSnapshot gui) {
    List<WidgetDescriptor> widgets = new ArrayList<>();
    for (WidgetDescriptor widget : gui.widgets()) {
      if (widget.visible() && !isIgnored(widget, layoutClean.ignoredWidgetIds())) {
        widgets.add(widget);
      }
    }

    Set<LayoutCheck> checks = layoutClean.checks();
    List<LayoutIssue> issues = new ArrayList<>();
    for (WidgetDescriptor widget : widgets) {
      if (checks.contains(LayoutCheck.OUTSIDE) && isOutside(widget, widgets)) {
        issues.add(new LayoutIssue(LayoutCheck.OUTSIDE, widget, null));
      }
      if (checks.contains(LayoutCheck.TEXT_OVERFLOW) && overflowsText(widget)) {
        issues.add(new LayoutIssue(LayoutCheck.TEXT_OVERFLOW, widget, null));
      }
      if (checks.contains(LayoutCheck.RAW_TRANSLATION_KEY) && showsRawTranslationKey(widget)) {
        issues.add(new LayoutIssue(LayoutCheck.RAW_TRANSLATION_KEY, widget, null));
      }
    }
    if (checks.contains(LayoutCheck.OVERLAP)) {
      addOverlaps(widgets, issues);
    }

    return List.copyOf(issues);
  }

  private static boolean isIgnored(WidgetDescriptor widget, Set<String> ignoredWidgetIds) {
    for (String ignoredWidgetId : ignoredWidgetIds) {
      if (isSelfOrDescendant(widget, ignoredWidgetId)) {
        return true;
      }
    }

    return false;
  }

  public static List<String> unmatchedIgnoredWidgetIds(
      StateCondition.LayoutClean layoutClean, GuiSnapshot gui) {
    return layoutClean.ignoredWidgetIds().stream()
        .filter(
            ignoredWidgetId ->
                gui.widgets().stream()
                    .noneMatch(widget -> isSelfOrDescendant(widget, ignoredWidgetId)))
        .sorted()
        .toList();
  }

  private static boolean isSelfOrDescendant(WidgetDescriptor widget, String ancestorId) {
    return widget.id().equals(ancestorId) || widget.id().startsWith(ancestorId + ID_SEPARATOR);
  }

  // A list clips its entries on purpose, a scrolled out row is not a layout fault.
  private static boolean isOutside(WidgetDescriptor widget, List<WidgetDescriptor> widgets) {
    if (!widget.clipped()) {
      return false;
    }

    for (WidgetDescriptor list : widgets) {
      if (list.role() == WidgetRole.LIST && widget.id().startsWith(list.id() + ID_SEPARATOR)) {
        return false;
      }
    }

    return true;
  }

  private static boolean overflowsText(WidgetDescriptor widget) {
    return scrollsText(widget) && widget.textWidth() > widget.bounds().width() - 2 * TEXT_MARGIN;
  }

  private static boolean scrollsText(WidgetDescriptor widget) {
    return SCROLLING_TEXT_ROLES.contains(widget.role())
        && !isVanillaButtonWithoutScrollingText(widget);
  }

  private static boolean isVanillaButtonWithoutScrollingText(WidgetDescriptor widget) {
    String className = widget.className();
    if (className == null || !className.startsWith(VANILLA_PACKAGE)) {
      return false;
    }

    return VANILLA_BUTTONS_WITHOUT_SCROLLING_TEXT.contains(
        className.substring(className.lastIndexOf('.') + 1));
  }

  private static boolean showsRawTranslationKey(WidgetDescriptor widget) {
    return isRawTranslationKey(widget.text(), widget.translationKey())
        || isRawTranslationKey(widget.tooltip(), widget.tooltipTranslationKey());
  }

  private static boolean isRawTranslationKey(String text, String translationKey) {
    if (text == null || text.isEmpty()) {
      return false;
    }

    return text.equals(translationKey) || looksLikeTranslationKey(text);
  }

  private static boolean looksLikeTranslationKey(String text) {
    return TRANSLATION_KEY.matcher(text).matches()
        && !NON_KEY_LAST_SEGMENTS.contains(
            text.substring(text.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
  }

  private static void addOverlaps(List<WidgetDescriptor> widgets, List<LayoutIssue> issues) {
    List<WidgetDescriptor> leaves = new ArrayList<>();
    for (WidgetDescriptor widget : widgets) {
      if (!CONTAINER_ROLES.contains(widget.role()) && !widget.clipped() && hasArea(widget)) {
        leaves.add(widget);
      }
    }
    for (int i = 0; i < leaves.size(); i++) {
      for (int j = i + 1; j < leaves.size(); j++) {
        WidgetDescriptor widget = leaves.get(i);
        WidgetDescriptor otherWidget = leaves.get(j);
        if (!isSelfOrDescendant(otherWidget, widget.id())
            && !isSelfOrDescendant(widget, otherWidget.id())
            && overlap(widget.bounds(), otherWidget.bounds())) {
          issues.add(new LayoutIssue(LayoutCheck.OVERLAP, widget, otherWidget));
        }
      }
    }
  }

  private static boolean hasArea(WidgetDescriptor widget) {
    return widget.bounds().width() > 0 && widget.bounds().height() > 0;
  }

  private static boolean overlap(WidgetBounds bounds, WidgetBounds otherBounds) {
    return bounds.x() < otherBounds.x() + otherBounds.width()
        && otherBounds.x() < bounds.x() + bounds.width()
        && bounds.y() < otherBounds.y() + otherBounds.height()
        && otherBounds.y() < bounds.y() + bounds.height();
  }
}
