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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions.AwaitedRatio;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions.RatioBound;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions.StableFrames;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions.CropRegion;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompareOptionsTest {

  @Test
  @DisplayName("The runner limits match the ones the mod enforces")
  void limitsMatchTheMod() {
    Assertions.assertEquals(CompareRequest.MAXIMUM_TOLERANCE, CompareOptions.MAXIMUM_TOLERANCE);
    Assertions.assertEquals(CompareRequest.EVERY_CHANGED_PIXEL, CompareOptions.EVERY_CHANGED_PIXEL);
    Assertions.assertEquals(
        CompareRequest.MAXIMUM_CLUSTER_SIZE, CompareOptions.MAXIMUM_CLUSTER_SIZE);
    Assertions.assertEquals(CompareRequest.MINIMUM_STABLE_FRAMES, StableFrames.MINIMUM_FRAMES);
  }

  @Test
  @DisplayName("The default compares exactly, everywhere, once and keeps no frame")
  void defaultComparesExactlyOnce() {
    Assertions.assertEquals(
        new CompareOptions(
            CompareOptions.EXACT,
            CompareOptions.EVERY_CHANGED_PIXEL,
            Optional.empty(),
            false,
            Optional.empty(),
            Optional.empty(),
            false),
        CompareOptions.DEFAULT);
  }

  @Test
  @DisplayName("Each option keeps the ones set before it")
  void optionsAccumulate() {
    Duration timeout = Duration.ofSeconds(5);

    CompareOptions options =
        CompareOptions.DEFAULT
            .withTolerance(24)
            .withMinimumClusterSize(20)
            .withRegion(1, 2, 30, 40)
            .withAwaitStable(3, timeout)
            .withRetainedFrame(true);

    Assertions.assertEquals(
        new CompareOptions(
            24,
            20,
            Optional.of(new CropRegion(1, 2, 30, 40)),
            false,
            Optional.of(new StableFrames(3, Optional.of(timeout))),
            Optional.empty(),
            true),
        options);
    Assertions.assertEquals(
        Optional.of(new StableFrames(4, Optional.empty())),
        options.withAwaitStable(4).awaitStable());
  }

  @Test
  @DisplayName("Awaiting a changed ratio replaces awaiting stable frames and the reverse")
  void awaitRatioAndAwaitStableReplaceEachOther() {
    Duration timeout = Duration.ofSeconds(2);

    CompareOptions awaitingRatio =
        CompareOptions.DEFAULT.withAwaitStable(3).withAwaitChangedRatioAbove(0.01, timeout);

    Assertions.assertEquals(Optional.empty(), awaitingRatio.awaitStable());
    Assertions.assertEquals(
        Optional.of(new AwaitedRatio(RatioBound.ABOVE, 0.01, Optional.of(timeout))),
        awaitingRatio.awaitRatio());
    Assertions.assertEquals(Optional.empty(), awaitingRatio.withAwaitStable(2).awaitRatio());
  }

  @Test
  @DisplayName("A changed ratio outside 0 to 1 is refused")
  void changedRatioOutsideTheUnitRangeIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> CompareOptions.DEFAULT.withAwaitChangedRatioAtMost(1.5, Duration.ofSeconds(1)));
  }

  @Test
  @DisplayName("A tolerance outside one color channel is refused")
  void toleranceOutsideAColorChannelIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> CompareOptions.DEFAULT.withTolerance(-1));
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> CompareOptions.DEFAULT.withTolerance(CompareOptions.MAXIMUM_TOLERANCE + 1));
  }

  @Test
  @DisplayName("Holding still needs two frames and a positive timeout")
  void holdingStillNeedsTwoFramesAndAPositiveTimeout() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> CompareOptions.DEFAULT.withAwaitStable(1));
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> CompareOptions.DEFAULT.withAwaitStable(2, Duration.ZERO));
  }

  @Test
  @DisplayName("A region without area is refused")
  void regionWithoutAreaIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> CompareOptions.DEFAULT.withRegion(0, 0, 0, 10));
  }
}
