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

public class WidgetNotFoundException extends RuntimeException {

  public static final String NO_SCREEN = "none";

  private final By locator;
  private final Duration timeout;
  private final JsonValue screen;

  public WidgetNotFoundException(By locator, Duration timeout, JsonValue screen) {
    super(
        "No widget matched "
            + locator
            + " within "
            + timeout.toMillis()
            + " ms on screen "
            + screenName(screen)
            + ".");
    this.locator = locator;
    this.timeout = timeout;
    this.screen = screen;
  }

  private static String screenName(JsonValue screen) {
    return screen.optionalString(By.FIELD_ID).orElse(NO_SCREEN);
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
}
