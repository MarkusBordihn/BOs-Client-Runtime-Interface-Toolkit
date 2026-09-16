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

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

public final class LatencyHistogram {

  public static final int CAPACITY = 512;

  private final long[] samples = new long[CAPACITY];
  private final AtomicLong recorded = new AtomicLong();

  public void record(long value) {
    long index = this.recorded.getAndIncrement();
    this.samples[(int) Math.floorMod(index, CAPACITY)] = Math.max(0L, value);
  }

  public long count() {
    return this.recorded.get();
  }

  public long percentile(int percentile) {
    int size = (int) Math.min(this.recorded.get(), CAPACITY);
    if (size == 0) {
      return 0L;
    }

    long[] sorted = Arrays.copyOf(this.samples, size);
    Arrays.sort(sorted);
    int index = (int) Math.ceil(percentile / 100.0 * size) - 1;
    return sorted[Math.min(size - 1, Math.max(0, index))];
  }
}
