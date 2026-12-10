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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions;
import java.util.Objects;

final class CaptureParameters {

  private static final String PARAM_SPACE = "space";
  private static final String PARAM_MAX_WIDTH = "maxWidth";
  private static final String PARAM_CROP = "crop";
  private static final String PARAM_CROP_TO = "cropTo";
  private static final String PARAM_BASELINE = "baseline";
  private static final String PARAM_TOLERANCE = "tolerance";
  private static final String PARAM_MINIMUM_CLUSTER_SIZE = "minimumClusterSize";
  private static final String PARAM_RETAIN = "retain";
  private static final String PARAM_REGION = "region";
  private static final String PARAM_REGION_TO = "regionTo";
  private static final String CROP_TARGET_SCREEN = "screen";
  private static final String PARAM_AWAIT_STABLE = "awaitStable";
  private static final String PARAM_AWAIT_RATIO = "awaitRatio";
  private static final String PARAM_ABOVE = "above";
  private static final String PARAM_AT_MOST = "atMost";
  private static final String PARAM_FRAMES = "frames";
  private static final String PARAM_TIMEOUT_MILLIS = "timeoutMillis";
  private static final String PARAM_X = "x";
  private static final String PARAM_Y = "y";
  private static final String PARAM_WIDTH = "width";
  private static final String PARAM_HEIGHT = "height";

  private CaptureParameters() {}

  static Parameters screenshot(ScreenshotOptions options) {
    Parameters parameters = Parameters.of().with(PARAM_SPACE, options.space().wireName());
    if (options.maximumWidth() > ScreenshotOptions.UNSCALED) {
      parameters = parameters.with(PARAM_MAX_WIDTH, options.maximumWidth());
    }
    if (options.cropRegion().isPresent()) {
      parameters = parameters.with(PARAM_CROP, region(options.cropRegion().get()));
    }
    if (options.cropsToScreen()) {
      parameters = parameters.with(PARAM_CROP_TO, CROP_TARGET_SCREEN);
    }

    return parameters;
  }

  static Parameters compare(String baselineFrameId, CompareOptions options) {
    Parameters parameters =
        Parameters.of(PARAM_BASELINE, Objects.requireNonNull(baselineFrameId, "baselineFrameId"))
            .with(PARAM_TOLERANCE, options.tolerance())
            .with(PARAM_RETAIN, options.retainsFrame());
    if (options.minimumClusterSize() > CompareOptions.EVERY_CHANGED_PIXEL) {
      parameters = parameters.with(PARAM_MINIMUM_CLUSTER_SIZE, options.minimumClusterSize());
    }
    if (options.region().isPresent()) {
      parameters = parameters.with(PARAM_REGION, region(options.region().get()));
    }
    if (options.limitsToScreen()) {
      parameters = parameters.with(PARAM_REGION_TO, CROP_TARGET_SCREEN);
    }
    if (options.awaitStable().isPresent()) {
      CompareOptions.StableFrames awaitStable = options.awaitStable().get();
      Parameters stableParameters = Parameters.of().with(PARAM_FRAMES, awaitStable.frames());
      if (awaitStable.timeout().isPresent()) {
        stableParameters =
            stableParameters.with(PARAM_TIMEOUT_MILLIS, awaitStable.timeout().get().toMillis());
      }
      parameters = parameters.with(PARAM_AWAIT_STABLE, stableParameters);
    }
    if (options.awaitRatio().isPresent()) {
      CompareOptions.AwaitedRatio awaitRatio = options.awaitRatio().get();
      String boundName =
          awaitRatio.bound() == CompareOptions.RatioBound.ABOVE ? PARAM_ABOVE : PARAM_AT_MOST;
      Parameters ratioParameters = Parameters.of().with(boundName, awaitRatio.ratio());
      if (awaitRatio.timeout().isPresent()) {
        ratioParameters =
            ratioParameters.with(PARAM_TIMEOUT_MILLIS, awaitRatio.timeout().get().toMillis());
      }
      parameters = parameters.with(PARAM_AWAIT_RATIO, ratioParameters);
    }

    return parameters;
  }

  private static Parameters region(ScreenshotOptions.CropRegion region) {
    return Parameters.of()
        .with(PARAM_X, region.x())
        .with(PARAM_Y, region.y())
        .with(PARAM_WIDTH, region.width())
        .with(PARAM_HEIGHT, region.height());
  }
}
