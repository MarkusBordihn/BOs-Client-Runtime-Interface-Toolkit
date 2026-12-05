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

public record CaptureComparison(
    long changedPixels,
    long totalPixels,
    double changedRatio,
    Optional<CaptureCrop> changedBounds,
    long spaceWidth,
    long spaceHeight,
    Optional<String> frameId,
    Optional<Long> capturedFrames,
    Optional<Boolean> ratioReached) {

  public static CaptureComparison from(JsonValue value) {
    return new CaptureComparison(
        value.integer("changedPixels"),
        value.integer("totalPixels"),
        value.number("changedRatio"),
        value.find("changedBounds").map(CaptureCrop::from),
        value.integer("spaceWidth"),
        value.integer("spaceHeight"),
        value.optionalString("frameId"),
        value.find("capturedFrames").map(JsonValue::asLong),
        value.find("ratioReached").map(JsonValue::asBoolean));
  }
}
