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
import java.util.Objects;
import java.util.SplittableRandom;

public final class CursorPaths {

  public static final double MAX_BEND_GUI_PIXELS = 24.0d;

  private static final double BEND_PER_DISTANCE = 0.12d;
  private static final double MIN_BEND_SCALE = 0.6d;
  private static final double FIRST_CONTROL_POINT = 0.3d;
  private static final double SECOND_CONTROL_POINT = 0.7d;
  private static final double SECOND_CONTROL_BEND = 0.5d;

  private CursorPaths() {}

  public static CursorSnapshot positionAt(
      CursorPath path, CursorSnapshot from, CursorSnapshot to, double progress) {
    double deltaX = to.x() - from.x();
    double deltaY = to.y() - from.y();
    double distance = Math.hypot(deltaX, deltaY);
    if (path == CursorPath.STRAIGHT || distance == 0.0d) {
      return guiPoint(from.x() + deltaX * progress, from.y() + deltaY * progress);
    }

    // Seeded from both end points, so a scene replays the same curve on every take.
    SplittableRandom random =
        new SplittableRandom(Objects.hash(from.x(), from.y(), to.x(), to.y()));
    double side = random.nextBoolean() ? 1.0d : -1.0d;
    double scale = MIN_BEND_SCALE + (1.0d - MIN_BEND_SCALE) * random.nextDouble();
    double bend = side * scale * Math.min(distance * BEND_PER_DISTANCE, MAX_BEND_GUI_PIXELS);
    double normalX = -deltaY / distance;
    double normalY = deltaX / distance;
    double firstX = from.x() + deltaX * FIRST_CONTROL_POINT + normalX * bend;
    double firstY = from.y() + deltaY * FIRST_CONTROL_POINT + normalY * bend;
    double secondX =
        from.x() + deltaX * SECOND_CONTROL_POINT + normalX * bend * SECOND_CONTROL_BEND;
    double secondY =
        from.y() + deltaY * SECOND_CONTROL_POINT + normalY * bend * SECOND_CONTROL_BEND;
    return guiPoint(
        cubicBezier(from.x(), firstX, secondX, to.x(), progress),
        cubicBezier(from.y(), firstY, secondY, to.y(), progress));
  }

  private static double cubicBezier(
      double start, double firstControl, double secondControl, double end, double progress) {
    double remaining = 1.0d - progress;
    return remaining * remaining * remaining * start
        + 3.0d * remaining * remaining * progress * firstControl
        + 3.0d * remaining * progress * progress * secondControl
        + progress * progress * progress * end;
  }

  private static CursorSnapshot guiPoint(double x, double y) {
    return new CursorSnapshot(x, y, CoordinateSpace.GUI);
  }
}
