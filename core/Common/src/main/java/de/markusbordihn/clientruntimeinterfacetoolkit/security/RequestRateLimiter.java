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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class RequestRateLimiter {

  private final double permitsPerSecond;
  private final double burst;
  private final LongSupplier nanoTimeSource;

  private double availablePermits;
  private long lastRefillNanos;

  public RequestRateLimiter(double permitsPerSecond, int burst) {
    this(permitsPerSecond, burst, System::nanoTime);
  }

  public RequestRateLimiter(double permitsPerSecond, int burst, LongSupplier nanoTimeSource) {
    if (permitsPerSecond <= 0) {
      throw new IllegalArgumentException("permitsPerSecond must be positive: " + permitsPerSecond);
    }

    if (burst <= 0) {
      throw new IllegalArgumentException("burst must be positive: " + burst);
    }

    this.permitsPerSecond = permitsPerSecond;
    this.burst = burst;
    this.nanoTimeSource = nanoTimeSource;
    this.availablePermits = burst;
    this.lastRefillNanos = nanoTimeSource.getAsLong();
  }

  public synchronized boolean tryAcquire() {
    long now = this.nanoTimeSource.getAsLong();
    double elapsedSeconds = (now - this.lastRefillNanos) / (double) TimeUnit.SECONDS.toNanos(1);
    if (elapsedSeconds > 0) {
      this.availablePermits =
          Math.min(this.burst, this.availablePermits + elapsedSeconds * this.permitsPerSecond);
      this.lastRefillNanos = now;
    }

    if (this.availablePermits < 1.0d) {
      return false;
    }

    this.availablePermits -= 1.0d;
    return true;
  }
}
