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
import java.util.List;
import java.util.Optional;

public class AmbiguousWidgetException extends RuntimeException {

  private final By locator;
  private final JsonValue screen;
  private final List<JsonValue> matches;

  public AmbiguousWidgetException(By locator, JsonValue screen, List<JsonValue> matches) {
    super(
        matches.size()
            + " widgets matched "
            + locator
            + " on screen "
            + screen.optionalString(By.FIELD_ID).orElse(WidgetNotFoundException.NO_SCREEN)
            + " (ids "
            + String.join(", ", idsOf(matches))
            + "), pick one with an index or a narrower locator.");
    this.locator = locator;
    this.screen = screen;
    this.matches = List.copyOf(matches);
  }

  private static List<String> idsOf(List<JsonValue> matches) {
    return matches.stream()
        .map(match -> match.optionalString(By.FIELD_ID))
        .flatMap(Optional::stream)
        .toList();
  }

  public By locator() {
    return this.locator;
  }

  public JsonValue screen() {
    return this.screen;
  }

  public List<JsonValue> matches() {
    return this.matches;
  }
}
