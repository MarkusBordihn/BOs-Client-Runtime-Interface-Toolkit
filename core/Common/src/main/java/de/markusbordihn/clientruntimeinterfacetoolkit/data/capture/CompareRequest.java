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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.capture;

import java.util.Objects;

public record CompareRequest(
    String baseline,
    int tolerance,
    int minimumClusterSize,
    CropRegion region,
    CropTarget regionTarget,
    int stableFrames,
    int stableTimeoutMillis,
    AwaitedRatio awaitedRatio,
    boolean retain) {

  public static final int MAXIMUM_TOLERANCE = 255;
  public static final int EVERY_CHANGED_PIXEL = 1;
  public static final int MAXIMUM_CLUSTER_SIZE = 65536;
  public static final int NO_STABLE_FRAMES = 0;
  public static final int MINIMUM_STABLE_FRAMES = 2;
  public static final int MAXIMUM_STABLE_FRAMES = 20;
  public static final int DEFAULT_STABLE_TIMEOUT_MILLIS = 3000;
  public static final int MAXIMUM_STABLE_TIMEOUT_MILLIS = 10000;

  public CompareRequest {
    Objects.requireNonNull(baseline, "baseline");
    if (tolerance < 0 || tolerance > MAXIMUM_TOLERANCE) {
      throw new IllegalArgumentException("tolerance must be within 0.." + MAXIMUM_TOLERANCE);
    }

    if (minimumClusterSize < EVERY_CHANGED_PIXEL || minimumClusterSize > MAXIMUM_CLUSTER_SIZE) {
      throw new IllegalArgumentException(
          "minimumClusterSize must be within "
              + EVERY_CHANGED_PIXEL
              + ".."
              + MAXIMUM_CLUSTER_SIZE);
    }

    if (region != null && regionTarget != null) {
      throw new IllegalArgumentException("region and regionTo exclude each other.");
    }

    if (stableFrames != NO_STABLE_FRAMES
        && (stableFrames < MINIMUM_STABLE_FRAMES || stableFrames > MAXIMUM_STABLE_FRAMES)) {
      throw new IllegalArgumentException("stableFrames out of range: " + stableFrames);
    }

    if (stableTimeoutMillis < 1 || stableTimeoutMillis > MAXIMUM_STABLE_TIMEOUT_MILLIS) {
      throw new IllegalArgumentException(
          "stableTimeoutMillis out of range: " + stableTimeoutMillis);
    }

    if (stableFrames != NO_STABLE_FRAMES && awaitedRatio != null) {
      throw new IllegalArgumentException("awaitStable and awaitRatio exclude each other.");
    }
  }

  public static CompareRequest of(String baseline) {
    return new CompareRequest(
        baseline,
        0,
        EVERY_CHANGED_PIXEL,
        null,
        null,
        NO_STABLE_FRAMES,
        DEFAULT_STABLE_TIMEOUT_MILLIS,
        null,
        false);
  }

  public boolean awaitsStableFrames() {
    return this.stableFrames != NO_STABLE_FRAMES;
  }

  public boolean awaitsRatio() {
    return this.awaitedRatio != null;
  }

  public CompareRequest withTolerance(int tolerance) {
    return new CompareRequest(
        this.baseline,
        tolerance,
        this.minimumClusterSize,
        this.region,
        this.regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        this.awaitedRatio,
        this.retain);
  }

  public CompareRequest withMinimumClusterSize(int minimumClusterSize) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        minimumClusterSize,
        this.region,
        this.regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        this.awaitedRatio,
        this.retain);
  }

  public CompareRequest withRegion(CropRegion region) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        this.minimumClusterSize,
        region,
        this.regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        this.awaitedRatio,
        this.retain);
  }

  public CompareRequest withRegionTarget(CropTarget regionTarget) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        this.awaitedRatio,
        this.retain);
  }

  public CompareRequest withStableFrames(int stableFrames, int stableTimeoutMillis) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.regionTarget,
        stableFrames,
        stableTimeoutMillis,
        this.awaitedRatio,
        this.retain);
  }

  public CompareRequest withAwaitedRatio(AwaitedRatio awaitedRatio) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        awaitedRatio,
        this.retain);
  }

  public CompareRequest withRetain(boolean retain) {
    return new CompareRequest(
        this.baseline,
        this.tolerance,
        this.minimumClusterSize,
        this.region,
        this.regionTarget,
        this.stableFrames,
        this.stableTimeoutMillis,
        this.awaitedRatio,
        retain);
  }
}
