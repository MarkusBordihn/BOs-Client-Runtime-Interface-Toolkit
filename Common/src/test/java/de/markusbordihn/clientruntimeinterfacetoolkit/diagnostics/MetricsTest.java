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
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MetricsTest {

  private final AtomicLong nanoTime = new AtomicLong();
  private final Metrics metrics = new Metrics(this.nanoTime::get);

  private void advanceMillis(long millis) {
    this.nanoTime.addAndGet(TimeUnit.MILLISECONDS.toNanos(millis));
  }

  private void recordRequestTaking(long millis, ApiErrorCode failure) {
    long startedAtNanos = this.metrics.nanoTime();
    this.advanceMillis(millis);
    this.metrics.recordRequest(startedAtNanos, failure);
  }

  @Test
  @DisplayName("A fresh client has served nothing")
  void freshClientHasServedNothing() {
    Assertions.assertEquals(0L, this.metrics.uptimeMillis());
    Assertions.assertEquals(0L, this.metrics.requestCount());
    Assertions.assertEquals(0L, this.metrics.failedCount());
    Assertions.assertEquals(0, this.metrics.activeSessions());
    Assertions.assertEquals(0, this.metrics.peakSessions());
  }

  @Test
  @DisplayName("Uptime follows the clock the client was started with")
  void uptimeFollowsTheClock() {
    this.advanceMillis(1500L);

    Assertions.assertEquals(1500L, this.metrics.uptimeMillis());
  }

  @Test
  @DisplayName("A successful request raises the count but no failure counter")
  void successfulRequestRaisesOnlyTheCount() {
    this.recordRequestTaking(4L, null);

    Assertions.assertEquals(1L, this.metrics.requestCount());
    Assertions.assertEquals(0L, this.metrics.failedCount());
    Assertions.assertEquals(4L, this.metrics.requestLatencyMillis(50));
  }

  @Test
  @DisplayName("Unauthorized and rate limited requests are counted on their own as well")
  void refusedRequestsAreCountedOnTheirOwn() {
    this.recordRequestTaking(1L, ApiErrorCode.UNAUTHORIZED);
    this.recordRequestTaking(1L, ApiErrorCode.RATE_LIMITED);
    this.recordRequestTaking(1L, ApiErrorCode.INVALID_PARAMS);

    Assertions.assertEquals(3L, this.metrics.requestCount());
    Assertions.assertEquals(3L, this.metrics.failedCount());
    Assertions.assertEquals(1L, this.metrics.unauthorizedCount());
    Assertions.assertEquals(1L, this.metrics.rateLimitedCount());
  }

  @Test
  @DisplayName("Request latency percentiles read every recorded request")
  void requestLatencyPercentilesReadEveryRequest() {
    this.recordRequestTaking(1L, null);
    this.recordRequestTaking(2L, null);
    this.recordRequestTaking(30L, null);

    Assertions.assertEquals(2L, this.metrics.requestLatencyMillis(50));
    Assertions.assertEquals(30L, this.metrics.requestLatencyMillis(99));
  }

  @Test
  @DisplayName("Tick durations are kept in microseconds")
  void tickDurationsAreKeptInMicroseconds() {
    this.metrics.recordTick(TimeUnit.MICROSECONDS.toNanos(250L));

    Assertions.assertEquals(250L, this.metrics.tickMicros(50));
  }

  @Test
  @DisplayName("The session peak survives every session closing again")
  void sessionPeakSurvivesEverySessionClosing() {
    this.metrics.sessionOpened();
    this.metrics.sessionOpened();
    this.metrics.sessionOpened();
    this.metrics.sessionClosed();

    Assertions.assertEquals(2, this.metrics.activeSessions());
    Assertions.assertEquals(3, this.metrics.peakSessions());

    this.metrics.sessionClosed();
    this.metrics.sessionClosed();

    Assertions.assertEquals(0, this.metrics.activeSessions());
    Assertions.assertEquals(3, this.metrics.peakSessions());
  }

  @Test
  @DisplayName("Closing more sessions than were opened never reports a negative count")
  void closingMoreSessionsThanOpenedStaysAtZero() {
    this.metrics.sessionClosed();

    Assertions.assertEquals(0, this.metrics.activeSessions());
  }

  @Test
  @DisplayName("A refused session is counted without ever becoming active")
  void refusedSessionIsCountedWithoutBecomingActive() {
    this.metrics.sessionRejected();

    Assertions.assertEquals(1L, this.metrics.rejectedSessionCount());
    Assertions.assertEquals(0, this.metrics.activeSessions());
  }
}
