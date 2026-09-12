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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RotationSnapshotTest {

  @ParameterizedTest
  @CsvSource({
    "0.0, 0.0",
    "90.0, 90.0",
    "179.9, 179.9",
    "180.0, -180.0",
    "-180.0, -180.0",
    "270.0, -90.0",
    "360.0, 0.0",
    "540.0, -180.0",
    "-450.0, -90.0"
  })
  @DisplayName("Yaw is normalized into the half open range from -180 to 180")
  void yawIsNormalized(float yaw, float expected) {
    Assertions.assertEquals(expected, new RotationSnapshot(yaw, 0.0f).yaw(), 1.0e-4f);
  }

  @ParameterizedTest
  @CsvSource({"0.0, 0.0", "-90.0, -90.0", "90.0, 90.0", "120.0, 90.0", "-120.0, -90.0"})
  @DisplayName("Pitch is clamped into the range from -90 to 90")
  void pitchIsClamped(float pitch, float expected) {
    Assertions.assertEquals(expected, new RotationSnapshot(0.0f, pitch).pitch(), 1.0e-4f);
  }

  @ParameterizedTest
  @CsvSource({"NaN", "Infinity", "-Infinity"})
  @DisplayName("Non finite rotations fall back to zero")
  void nonFiniteRotationsFallBackToZero(float value) {
    RotationSnapshot rotation = new RotationSnapshot(value, value);

    Assertions.assertEquals(0.0f, rotation.yaw());
    Assertions.assertEquals(0.0f, rotation.pitch());
  }
}
