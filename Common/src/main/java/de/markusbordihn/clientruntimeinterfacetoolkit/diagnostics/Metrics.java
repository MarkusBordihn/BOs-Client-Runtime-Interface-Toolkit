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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.LongSupplier;

public final class Metrics {

  private final LongSupplier nanoTimeSource;
  private final long startedAtNanos;
  private final LongAdder requests = new LongAdder();
  private final LongAdder unauthorized = new LongAdder();
  private final LongAdder rateLimited = new LongAdder();
  private final LongAdder failed = new LongAdder();
  private final LongAdder rejectedSessions = new LongAdder();
  private final AtomicInteger activeSessions = new AtomicInteger();
  private final AtomicInteger peakSessions = new AtomicInteger();
  private final LatencyHistogram requestLatencyMillis = new LatencyHistogram();
  private final LatencyHistogram tickMicros = new LatencyHistogram();

  public Metrics() {
    this(System::nanoTime);
  }

  public Metrics(LongSupplier nanoTimeSource) {
    this.nanoTimeSource = Objects.requireNonNull(nanoTimeSource, "nanoTimeSource");
    this.startedAtNanos = nanoTimeSource.getAsLong();
  }

  public long nanoTime() {
    return this.nanoTimeSource.getAsLong();
  }

  public long uptimeMillis() {
    return TimeUnit.NANOSECONDS.toMillis(this.nanoTimeSource.getAsLong() - this.startedAtNanos);
  }

  public void recordRequest(long startedAtNanos, ApiErrorCode failure) {
    this.requests.increment();
    this.requestLatencyMillis.record(
        TimeUnit.NANOSECONDS.toMillis(this.nanoTimeSource.getAsLong() - startedAtNanos));
    if (failure == null) {
      return;
    }

    this.failed.increment();
    if (failure == ApiErrorCode.UNAUTHORIZED) {
      this.unauthorized.increment();
    } else if (failure == ApiErrorCode.RATE_LIMITED) {
      this.rateLimited.increment();
    }
  }

  public void recordTick(long durationNanos) {
    this.tickMicros.record(TimeUnit.NANOSECONDS.toMicros(durationNanos));
  }

  public void sessionOpened() {
    int active = this.activeSessions.incrementAndGet();
    this.peakSessions.accumulateAndGet(active, Math::max);
  }

  public void sessionClosed() {
    this.activeSessions.updateAndGet(active -> Math.max(0, active - 1));
  }

  public void sessionRejected() {
    this.rejectedSessions.increment();
  }

  public long requestCount() {
    return this.requests.sum();
  }

  public long unauthorizedCount() {
    return this.unauthorized.sum();
  }

  public long rateLimitedCount() {
    return this.rateLimited.sum();
  }

  public long failedCount() {
    return this.failed.sum();
  }

  public long requestLatencyMillis(int percentile) {
    return this.requestLatencyMillis.percentile(percentile);
  }

  public long tickMicros(int percentile) {
    return this.tickMicros.percentile(percentile);
  }

  public int activeSessions() {
    return this.activeSessions.get();
  }

  public int peakSessions() {
    return this.peakSessions.get();
  }

  public long rejectedSessionCount() {
    return this.rejectedSessions.sum();
  }
}
