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

public record CaptureImage(
    String format,
    long width,
    long height,
    String space,
    double scale,
    Optional<CaptureCrop> crop,
    String transfer,
    Optional<Long> byteCount,
    Optional<String> base64,
    Optional<String> frameId,
    Optional<String> path,
    Optional<String> url) {

  public static CaptureImage from(JsonValue value) {
    return new CaptureImage(
        value.string("format"),
        value.integer("width"),
        value.integer("height"),
        value.string("space"),
        value.number("scale"),
        value.find("crop").map(CaptureCrop::from),
        value.string("transfer"),
        value.find("byteCount").map(JsonValue::asLong),
        value.optionalString("base64"),
        value.optionalString("frameId"),
        value.optionalString("path"),
        value.optionalString("url"));
  }
}
