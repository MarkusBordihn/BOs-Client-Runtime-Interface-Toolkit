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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;

public record PlayerWalkAction(
    List<PositionSnapshot> points,
    double radius,
    boolean sprint,
    boolean sneak,
    boolean jump,
    int timeoutTicks)
    implements ClientAction {

  public static final String COMMAND = "control.player.walk";
  public static final int MAX_POINTS = 64;
  public static final double DEFAULT_RADIUS = 0.5d;
  // A sprinting player covers 0.28 blocks per tick and would step over a smaller circle.
  public static final double MIN_RADIUS = 0.3d;
  public static final double MAX_RADIUS = 5.0d;
  public static final int DEFAULT_TIMEOUT_TICKS = 600;
  public static final int MAX_TIMEOUT_TICKS = 6000;

  public PlayerWalkAction {
    points = List.copyOf(points);
    if (points.isEmpty() || points.size() > MAX_POINTS) {
      throw new IllegalArgumentException("A walk takes 1 to " + MAX_POINTS + " points.");
    }
    if (!(radius >= MIN_RADIUS && radius <= MAX_RADIUS)) {
      throw new IllegalArgumentException(
          "radius must be between " + MIN_RADIUS + " and " + MAX_RADIUS + ".");
    }
    if (timeoutTicks < 1 || timeoutTicks > MAX_TIMEOUT_TICKS) {
      throw new IllegalArgumentException(
          "timeoutTicks must be between 1 and " + MAX_TIMEOUT_TICKS + ".");
    }
  }

  @Override
  public String command() {
    return COMMAND;
  }

  @Override
  public boolean batchable() {
    return false;
  }
}
