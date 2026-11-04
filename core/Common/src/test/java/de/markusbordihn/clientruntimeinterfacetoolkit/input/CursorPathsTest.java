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

package de.markusbordihn.clientruntimeinterfacetoolkit.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CursorPathsTest {

  private static final CursorSnapshot FROM = new CursorSnapshot(10.0d, 20.0d, CoordinateSpace.GUI);
  private static final CursorSnapshot TO = new CursorSnapshot(310.0d, 120.0d, CoordinateSpace.GUI);
  private static final int STEPS = 50;

  @Test
  @DisplayName("A natural path starts and ends exactly on the end points")
  void naturalPathHitsTheEndPoints() {
    Assertions.assertEquals(FROM, CursorPaths.positionAt(CursorPath.NATURAL, FROM, TO, 0.0d));
    Assertions.assertEquals(TO, CursorPaths.positionAt(CursorPath.NATURAL, FROM, TO, 1.0d));
  }

  @Test
  @DisplayName("A natural path bends away from the line, but never further than the cap")
  void naturalPathBendsWithinTheCap() {
    double largestDeviation = 0.0d;
    for (int i = 1; i < STEPS; i++) {
      CursorSnapshot point =
          CursorPaths.positionAt(CursorPath.NATURAL, FROM, TO, (double) i / STEPS);
      largestDeviation = Math.max(largestDeviation, distanceFromLine(point));
    }

    Assertions.assertTrue(largestDeviation > 1.0d, "deviation " + largestDeviation);
    Assertions.assertTrue(
        largestDeviation <= CursorPaths.MAX_BEND_GUI_PIXELS, "deviation " + largestDeviation);
  }

  @Test
  @DisplayName("A natural path repeats the same curve for the same end points")
  void naturalPathIsDeterministic() {
    for (int i = 0; i <= STEPS; i++) {
      double progress = (double) i / STEPS;
      Assertions.assertEquals(
          CursorPaths.positionAt(CursorPath.NATURAL, FROM, TO, progress),
          CursorPaths.positionAt(CursorPath.NATURAL, FROM, TO, progress));
    }
  }

  @Test
  @DisplayName("A straight path stays on the line")
  void straightPathStaysOnTheLine() {
    for (int i = 0; i <= STEPS; i++) {
      CursorSnapshot point =
          CursorPaths.positionAt(CursorPath.STRAIGHT, FROM, TO, (double) i / STEPS);
      Assertions.assertEquals(0.0d, distanceFromLine(point), 1.0e-9);
    }
  }

  @Test
  @DisplayName("A natural path without distance stays on the point")
  void naturalPathWithoutDistanceStays() {
    Assertions.assertEquals(FROM, CursorPaths.positionAt(CursorPath.NATURAL, FROM, FROM, 0.5d));
  }

  private static double distanceFromLine(CursorSnapshot point) {
    double deltaX = TO.x() - FROM.x();
    double deltaY = TO.y() - FROM.y();
    double cross = deltaX * (point.y() - FROM.y()) - deltaY * (point.x() - FROM.x());
    return Math.abs(cross) / Math.hypot(deltaX, deltaY);
  }
}
