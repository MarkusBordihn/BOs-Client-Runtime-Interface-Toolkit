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
import org.junit.jupiter.api.Test;

class MovementSnapshotTest {

  @Test
  @DisplayName("The moving threshold is the documented squared delta movement of 1.0e-4")
  void movingThresholdIsDocumentedValue() {
    Assertions.assertEquals(1.0e-4, MovementSnapshot.MOVING_THRESHOLD_SQUARED);
  }

  @Test
  @DisplayName("A delta movement below the threshold does not count as moving")
  void movementBelowThresholdDoesNotCount() {
    Assertions.assertFalse(MovementSnapshot.isMoving(0.0, 0.0, 0.0));
    Assertions.assertFalse(MovementSnapshot.isMoving(0.009, 0.0, 0.0));
    Assertions.assertFalse(MovementSnapshot.isMoving(0.0, 0.005, 0.005));
  }

  @Test
  @DisplayName("A delta movement above the threshold counts as moving on every axis")
  void movementAboveThresholdCounts() {
    Assertions.assertTrue(MovementSnapshot.isMoving(0.02, 0.0, 0.0));
    Assertions.assertTrue(MovementSnapshot.isMoving(0.0, -0.02, 0.0));
    Assertions.assertTrue(MovementSnapshot.isMoving(0.0, 0.0, 0.02));
  }
}
