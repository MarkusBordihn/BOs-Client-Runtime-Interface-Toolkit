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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.List;
import java.util.Optional;

public record Screen(
    boolean open,
    boolean loadingOverlay,
    Optional<String> className,
    List<String> classHierarchy,
    Optional<String> id,
    Optional<String> title,
    Optional<String> titleKey,
    Optional<Boolean> isPauseScreen,
    Optional<Boolean> isContainerScreen) {

  public static Screen from(JsonValue value) {
    return new Screen(
        value.flag("open"),
        value.flag("loadingOverlay"),
        value.optionalString("className"),
        value.list("classHierarchy").stream().map(JsonValue::asString).toList(),
        value.optionalString("id"),
        value.optionalString("title"),
        value.optionalString("titleKey"),
        value.find("isPauseScreen").map(JsonValue::asBoolean),
        value.find("isContainerScreen").map(JsonValue::asBoolean));
  }
}
