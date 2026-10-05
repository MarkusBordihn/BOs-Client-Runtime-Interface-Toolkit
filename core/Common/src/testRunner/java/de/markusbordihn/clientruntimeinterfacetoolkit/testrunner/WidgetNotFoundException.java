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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public class WidgetNotFoundException extends RuntimeException {

  private static final int MAXIMUM_LISTED_WIDGETS = 40;
  private static final List<String> DESCRIBED_FIELDS =
      List.of(
          By.FIELD_ID,
          By.FIELD_TEXT,
          By.FIELD_TRANSLATION_KEY,
          By.FIELD_TOOLTIP,
          By.FIELD_TOOLTIP_TRANSLATION_KEY);

  private final By locator;
  private final Duration timeout;
  private final JsonValue screen;
  private final List<JsonValue> widgets;

  public WidgetNotFoundException(By locator, Duration timeout, JsonValue screen) {
    this(locator, timeout, screen, List.of());
  }

  public WidgetNotFoundException(
      By locator, Duration timeout, JsonValue screen, List<JsonValue> widgets) {
    super(
        "No widget matched "
            + locator
            + " within "
            + timeout.toMillis()
            + " ms on screen "
            + screenName(screen)
            + "."
            + listed(widgets));
    this.locator = locator;
    this.timeout = timeout;
    this.screen = screen;
    this.widgets = List.copyOf(widgets);
  }

  private static String listed(List<JsonValue> widgets) {
    if (widgets.isEmpty()) {
      return " The screen has no widgets.";
    }

    String separator = System.lineSeparator() + "  ";
    String listedWidgets =
        widgets.stream()
            .limit(MAXIMUM_LISTED_WIDGETS)
            .map(WidgetNotFoundException::describe)
            .collect(Collectors.joining(separator, separator, ""));
    if (widgets.size() <= MAXIMUM_LISTED_WIDGETS) {
      return " Widgets on the screen:" + listedWidgets;
    }

    return " First "
        + MAXIMUM_LISTED_WIDGETS
        + " of "
        + widgets.size()
        + " widgets on the screen:"
        + listedWidgets;
  }

  private static String describe(JsonValue widget) {
    return DESCRIBED_FIELDS.stream()
        .flatMap(field -> widget.optionalString(field).map(value -> field + "=" + value).stream())
        .collect(Collectors.joining(", ", "{", "}"));
  }

  private static String screenName(JsonValue screen) {
    return screen.optionalString(By.FIELD_ID).orElse(Until.NO_SCREEN_ID);
  }

  public By locator() {
    return this.locator;
  }

  public Duration timeout() {
    return this.timeout;
  }

  public JsonValue screen() {
    return this.screen;
  }

  public List<JsonValue> widgets() {
    return this.widgets;
  }
}
