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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import java.time.Duration;
import java.util.Objects;

public record WalkOptions(
    boolean sprint, boolean sneak, boolean jump, double radius, Duration timeout) {

  public static final WalkOptions DEFAULT =
      new WalkOptions(false, false, true, 0.5d, Duration.ofSeconds(30));

  private static final long MILLIS_PER_TICK = 50L;

  public WalkOptions {
    Objects.requireNonNull(timeout, "timeout");
  }

  public WalkOptions withSprint(boolean sprint) {
    return new WalkOptions(sprint, this.sneak, this.jump, this.radius, this.timeout);
  }

  public WalkOptions withSneak(boolean sneak) {
    return new WalkOptions(this.sprint, sneak, this.jump, this.radius, this.timeout);
  }

  public WalkOptions withJump(boolean jump) {
    return new WalkOptions(this.sprint, this.sneak, jump, this.radius, this.timeout);
  }

  public WalkOptions withRadius(double radius) {
    return new WalkOptions(this.sprint, this.sneak, this.jump, radius, this.timeout);
  }

  public WalkOptions withTimeout(Duration timeout) {
    return new WalkOptions(this.sprint, this.sneak, this.jump, this.radius, timeout);
  }

  public Parameters toWalk() {
    return Parameters.of()
        .with("sprint", this.sprint)
        .with("sneak", this.sneak)
        .with("jump", this.jump)
        .with("radius", this.radius)
        .with("timeoutTicks", Math.max(1L, this.timeout.toMillis() / MILLIS_PER_TICK));
  }
}
