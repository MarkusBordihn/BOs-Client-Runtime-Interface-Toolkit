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
import java.util.regex.Pattern;

public record GuiRegion(
    String id,
    WidgetRole role,
    String text,
    String translationKey,
    String tooltip,
    String tooltipTranslationKey,
    String value,
    WidgetBounds bounds,
    boolean enabled) {

  private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_]{1,63}:[a-z0-9_./-]+");

  public GuiRegion {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(bounds, "bounds");
    if (!ID_PATTERN.matcher(id).matches()) {
      throw new IllegalArgumentException(
          "A region id is a mod id and a path such as daily_rewards:day_3, not " + id + ".");
    }

    if (bounds.width() <= 0 || bounds.height() <= 0) {
      throw new IllegalArgumentException("The region " + id + " needs a positive size.");
    }
  }

  public static GuiRegion of(String id, int x, int y, int width, int height) {
    return new GuiRegion(
        id,
        WidgetRole.REGION,
        null,
        null,
        null,
        null,
        null,
        new WidgetBounds(x, y, width, height),
        true);
  }

  public GuiRegion withRole(WidgetRole role) {
    return new GuiRegion(
        this.id,
        role,
        this.text,
        this.translationKey,
        this.tooltip,
        this.tooltipTranslationKey,
        this.value,
        this.bounds,
        this.enabled);
  }

  public GuiRegion withText(String text, String translationKey) {
    return new GuiRegion(
        this.id,
        this.role,
        text,
        translationKey,
        this.tooltip,
        this.tooltipTranslationKey,
        this.value,
        this.bounds,
        this.enabled);
  }

  public GuiRegion withTooltip(String tooltip, String tooltipTranslationKey) {
    return new GuiRegion(
        this.id,
        this.role,
        this.text,
        this.translationKey,
        tooltip,
        tooltipTranslationKey,
        this.value,
        this.bounds,
        this.enabled);
  }

  public GuiRegion withValue(String value) {
    return new GuiRegion(
        this.id,
        this.role,
        this.text,
        this.translationKey,
        this.tooltip,
        this.tooltipTranslationKey,
        value,
        this.bounds,
        this.enabled);
  }

  public GuiRegion withEnabled(boolean enabled) {
    return new GuiRegion(
        this.id,
        this.role,
        this.text,
        this.translationKey,
        this.tooltip,
        this.tooltipTranslationKey,
        this.value,
        this.bounds,
        enabled);
  }
}
