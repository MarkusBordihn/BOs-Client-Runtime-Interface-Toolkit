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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.input;

import java.util.Objects;

public record CursorMotion(
    int durationTicks, Easing easing, CursorPath path, boolean durationRequested) {

  public static final int MAX_DURATION_TICKS = 200;
  public static final CursorMotion JUMP = new CursorMotion(0, Easing.LINEAR);

  public CursorMotion {
    Objects.requireNonNull(easing, "easing");
    Objects.requireNonNull(path, "path");
    if (durationTicks < 0 || durationTicks > MAX_DURATION_TICKS) {
      throw new IllegalArgumentException(
          "A cursor motion runs for 0 to " + MAX_DURATION_TICKS + " ticks.");
    }
  }

  public CursorMotion(int durationTicks, Easing easing) {
    this(durationTicks, easing, CursorPath.STRAIGHT, true);
  }

  public boolean glides() {
    return this.durationTicks > 0;
  }
}
