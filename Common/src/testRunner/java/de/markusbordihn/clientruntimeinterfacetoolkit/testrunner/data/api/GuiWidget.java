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
import java.util.Optional;

public record GuiWidget(
    Optional<String> id,
    String role,
    String className,
    Optional<String> text,
    long textWidth,
    Optional<String> translationKey,
    Optional<String> tooltip,
    Optional<String> tooltipTranslationKey,
    GuiBounds bounds,
    boolean enabled,
    boolean visible,
    boolean focused,
    boolean hovered,
    boolean clipped,
    Optional<String> value) {

  public static GuiWidget from(JsonValue value) {
    return new GuiWidget(
        value.optionalString("id"),
        value.string("role"),
        value.string("className"),
        value.optionalString("text"),
        value.integer("textWidth"),
        value.optionalString("translationKey"),
        value.optionalString("tooltip"),
        value.optionalString("tooltipTranslationKey"),
        GuiBounds.from(value.get("bounds")),
        value.flag("enabled"),
        value.flag("visible"),
        value.flag("focused"),
        value.flag("hovered"),
        value.flag("clipped"),
        value.optionalString("value"));
  }
}
