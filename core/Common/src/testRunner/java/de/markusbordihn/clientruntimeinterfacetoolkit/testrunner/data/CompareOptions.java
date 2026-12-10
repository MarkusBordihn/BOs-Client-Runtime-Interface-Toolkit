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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions.CropRegion;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record CompareOptions(
    int tolerance,
    int minimumClusterSize,
    Optional<CropRegion> region,
    boolean limitsToScreen,
    Optional<StableFrames> awaitStable,
    Optional<AwaitedRatio> awaitRatio,
    boolean retainsFrame) {

  public static final int EXACT = 0;
  public static final int MAXIMUM_TOLERANCE = 255;
  public static final int EVERY_CHANGED_PIXEL = 1;
  public static final int MAXIMUM_CLUSTER_SIZE = 65536;
  public static final CompareOptions DEFAULT =
      new CompareOptions(
          EXACT,
          EVERY_CHANGED_PIXEL,
          Optional.empty(),
          false,
          Optional.empty(),
          Optional.empty(),
          false);

  public CompareOptions {
    Objects.requireNonNull(region, "region");
    Objects.requireNonNull(awaitStable, "awaitStable");
    Objects.requireNonNull(awaitRatio, "awaitRatio");
    if (tolerance < EXACT || tolerance > MAXIMUM_TOLERANCE) {
      throw new IllegalArgumentException(
          "A tolerance is a difference per color channel, from 0 to 255, not " + tolerance + ".");
    }
    if (minimumClusterSize < EVERY_CHANGED_PIXEL || minimumClusterSize > MAXIMUM_CLUSTER_SIZE) {
      throw new IllegalArgumentException(
          "A minimum cluster size counts touching frame pixels, from 1 to "
              + MAXIMUM_CLUSTER_SIZE
              + ", not "
              + minimumClusterSize
              + ".");
    }
    if (region.isPresent() && limitsToScreen) {
      throw new IllegalArgumentException("A region and a limit to the screen exclude each other.");
    }
    if (awaitStable.isPresent() && awaitRatio.isPresent()) {
      throw new IllegalArgumentException("awaitStable and awaitRatio exclude each other.");
    }
  }

  public CompareOptions withTolerance(int tolerance) {
    return new CompareOptions(
        tolerance,
        this.minimumClusterSize,
        this.region,
        this.limitsToScreen,
        this.awaitStable,
        this.awaitRatio,
        this.retainsFrame);
  }

  public CompareOptions withMinimumClusterSize(int minimumClusterSize) {
    return new CompareOptions(
        this.tolerance,
        minimumClusterSize,
        this.region,
        this.limitsToScreen,
        this.awaitStable,
        this.awaitRatio,
        this.retainsFrame);
  }

  public CompareOptions withRegion(int x, int y, int width, int height) {
    return new CompareOptions(
        this.tolerance,
        this.minimumClusterSize,
        Optional.of(new CropRegion(x, y, width, height)),
        false,
        this.awaitStable,
        this.awaitRatio,
        this.retainsFrame);
  }

  public CompareOptions withRegionToScreen() {
    return new CompareOptions(
        this.tolerance,
        this.minimumClusterSize,
        Optional.empty(),
        true,
        this.awaitStable,
        this.awaitRatio,
        this.retainsFrame);
  }

  public CompareOptions withAwaitStable(int frames) {
    return this.withAwaitStable(new StableFrames(frames, Optional.empty()));
  }

  public CompareOptions withAwaitStable(int frames, Duration timeout) {
    return this.withAwaitStable(new StableFrames(frames, Optional.of(timeout)));
  }

  private CompareOptions withAwaitStable(StableFrames awaitStable) {
    return new CompareOptions(
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.limitsToScreen,
        Optional.of(awaitStable),
        Optional.empty(),
        this.retainsFrame);
  }

  public CompareOptions withAwaitChangedRatioAbove(double ratio, Duration timeout) {
    return this.withAwaitRatio(new AwaitedRatio(RatioBound.ABOVE, ratio, Optional.of(timeout)));
  }

  public CompareOptions withAwaitChangedRatioAtMost(double ratio, Duration timeout) {
    return this.withAwaitRatio(new AwaitedRatio(RatioBound.AT_MOST, ratio, Optional.of(timeout)));
  }

  private CompareOptions withAwaitRatio(AwaitedRatio awaitRatio) {
    return new CompareOptions(
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.limitsToScreen,
        Optional.empty(),
        Optional.of(awaitRatio),
        this.retainsFrame);
  }

  public CompareOptions withRetainedFrame(boolean retainsFrame) {
    return new CompareOptions(
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.limitsToScreen,
        this.awaitStable,
        this.awaitRatio,
        retainsFrame);
  }

  public enum RatioBound {
    ABOVE,
    AT_MOST
  }

  public record AwaitedRatio(RatioBound bound, double ratio, Optional<Duration> timeout) {

    public AwaitedRatio {
      Objects.requireNonNull(bound, "bound");
      Objects.requireNonNull(timeout, "timeout");
      if (ratio < 0.0 || ratio > 1.0) {
        throw new IllegalArgumentException(
            "A changed ratio lies within 0 and 1, not " + ratio + ".");
      }
      if (timeout.isPresent() && (timeout.get().isNegative() || timeout.get().isZero())) {
        throw new IllegalArgumentException("A changed ratio timeout must be positive.");
      }
    }
  }

  public record StableFrames(int frames, Optional<Duration> timeout) {

    public static final int MINIMUM_FRAMES = 2;

    public StableFrames {
      Objects.requireNonNull(timeout, "timeout");
      if (frames < MINIMUM_FRAMES) {
        throw new IllegalArgumentException(
            "Holding still takes at least "
                + MINIMUM_FRAMES
                + " equal frames, not "
                + frames
                + ".");
      }
      if (timeout.isPresent() && (timeout.get().isNegative() || timeout.get().isZero())) {
        throw new IllegalArgumentException("A stable frame timeout must be positive.");
      }
    }
  }
}
