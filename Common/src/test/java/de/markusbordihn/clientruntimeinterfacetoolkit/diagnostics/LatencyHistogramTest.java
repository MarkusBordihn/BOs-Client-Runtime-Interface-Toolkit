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

package de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LatencyHistogramTest {

  private final LatencyHistogram histogram = new LatencyHistogram();

  @Test
  @DisplayName("An empty histogram reports zero instead of failing")
  void emptyHistogramReportsZero() {
    Assertions.assertEquals(0L, this.histogram.count());
    Assertions.assertEquals(0L, this.histogram.percentile(50));
    Assertions.assertEquals(0L, this.histogram.percentile(99));
  }

  @Test
  @DisplayName("Percentiles read the sorted samples, not the recording order")
  void percentilesReadTheSortedSamples() {
    for (long value : new long[] {9L, 1L, 7L, 3L, 5L}) {
      this.histogram.record(value);
    }

    Assertions.assertEquals(1L, this.histogram.percentile(1));
    Assertions.assertEquals(5L, this.histogram.percentile(50));
    Assertions.assertEquals(9L, this.histogram.percentile(99));
    Assertions.assertEquals(9L, this.histogram.percentile(100));
  }

  @Test
  @DisplayName("A single sample answers every percentile")
  void singleSampleAnswersEveryPercentile() {
    this.histogram.record(42L);

    Assertions.assertEquals(42L, this.histogram.percentile(1));
    Assertions.assertEquals(42L, this.histogram.percentile(50));
    Assertions.assertEquals(42L, this.histogram.percentile(99));
  }

  @Test
  @DisplayName("A negative sample is kept at zero")
  void negativeSampleIsKeptAtZero() {
    this.histogram.record(-5L);

    Assertions.assertEquals(0L, this.histogram.percentile(50));
  }

  @Test
  @DisplayName("Recording past the capacity overwrites the oldest sample")
  void recordingPastTheCapacityOverwritesTheOldestSample() {
    for (int i = 0; i < LatencyHistogram.CAPACITY; i++) {
      this.histogram.record(1000L);
    }
    for (int i = 0; i < LatencyHistogram.CAPACITY; i++) {
      this.histogram.record(1L);
    }

    Assertions.assertEquals(2L * LatencyHistogram.CAPACITY, this.histogram.count());
    Assertions.assertEquals(1L, this.histogram.percentile(99));
  }

  @Test
  @DisplayName("Only the samples that fit into the ring are read")
  void onlyTheSamplesThatFitIntoTheRingAreRead() {
    this.histogram.record(1000L);
    for (int i = 0; i < LatencyHistogram.CAPACITY; i++) {
      this.histogram.record(1L);
    }

    Assertions.assertEquals(LatencyHistogram.CAPACITY + 1L, this.histogram.count());
    Assertions.assertEquals(1L, this.histogram.percentile(100));
  }
}
