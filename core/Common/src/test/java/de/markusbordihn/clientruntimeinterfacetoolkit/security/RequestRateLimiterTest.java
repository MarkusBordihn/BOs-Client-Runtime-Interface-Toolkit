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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RequestRateLimiterTest {

  private final AtomicLong clock = new AtomicLong();

  @Test
  @DisplayName("Burst is available immediately and then exhausted")
  void burstIsAvailableImmediately() {
    RequestRateLimiter limiter = new RequestRateLimiter(20, 40, this.clock::get);

    for (int i = 0; i < 40; i++) {
      Assertions.assertTrue(limiter.tryAcquire(), "Permit " + i + " within the burst");
    }
    Assertions.assertFalse(limiter.tryAcquire());
  }

  @Test
  @DisplayName("Permits refill at the configured rate")
  void permitsRefillAtConfiguredRate() {
    RequestRateLimiter limiter = new RequestRateLimiter(20, 40, this.clock::get);
    this.drain(limiter);

    this.advanceMillis(100);
    for (int i = 0; i < 2; i++) {
      Assertions.assertTrue(limiter.tryAcquire(), "Refilled permit " + i);
    }
    Assertions.assertFalse(limiter.tryAcquire());
  }

  @Test
  @DisplayName("Refill never exceeds the burst size")
  void refillNeverExceedsBurst() {
    RequestRateLimiter limiter = new RequestRateLimiter(20, 40, this.clock::get);
    this.drain(limiter);

    this.advanceMillis(TimeUnit.MINUTES.toMillis(5));
    for (int i = 0; i < 40; i++) {
      Assertions.assertTrue(limiter.tryAcquire(), "Permit " + i + " after the long pause");
    }
    Assertions.assertFalse(limiter.tryAcquire());
  }

  @Test
  @DisplayName("A reservation beyond the burst waits for the next permit")
  void reservationBeyondBurstWaits() {
    RequestRateLimiter limiter = new RequestRateLimiter(2, 2, this.clock::get);
    long maxWaitNanos = TimeUnit.SECONDS.toNanos(1);

    Assertions.assertEquals(0L, limiter.reserveWithin(maxWaitNanos).orElseThrow());
    Assertions.assertEquals(0L, limiter.reserveWithin(maxWaitNanos).orElseThrow());
    Assertions.assertEquals(
        TimeUnit.MILLISECONDS.toNanos(500), limiter.reserveWithin(maxWaitNanos).orElseThrow());
    Assertions.assertEquals(
        TimeUnit.MILLISECONDS.toNanos(1000), limiter.reserveWithin(maxWaitNanos).orElseThrow());
    Assertions.assertTrue(limiter.reserveWithin(maxWaitNanos).isEmpty());
  }

  @Test
  @DisplayName("Queued reservations are paid back before new permits are granted")
  void queuedReservationsArePaidBack() {
    RequestRateLimiter limiter = new RequestRateLimiter(2, 2, this.clock::get);
    long maxWaitNanos = TimeUnit.SECONDS.toNanos(1);
    for (int i = 0; i < 4; i++) {
      limiter.reserveWithin(maxWaitNanos);
    }

    this.advanceMillis(1000);
    Assertions.assertFalse(limiter.tryAcquire());
    this.advanceMillis(500);
    Assertions.assertTrue(limiter.tryAcquire());
  }

  @Test
  @DisplayName("A spent budget tells when the next permit is available")
  void spentBudgetTellsWhenToRetry() {
    RequestRateLimiter limiter = new RequestRateLimiter(4, 1, this.clock::get);
    Assertions.assertEquals(0L, limiter.nanosUntilNextPermit());
    limiter.tryAcquire();

    this.advanceMillis(100);
    ApiError error = limiter.exceeded();

    Assertions.assertEquals(ApiErrorCode.RATE_LIMITED, error.code());
    Assertions.assertEquals(150L, error.data().get("retryAfterMillis").getAsLong());
    Assertions.assertEquals(TimeUnit.MILLISECONDS.toNanos(150), limiter.nanosUntilNextPermit());
  }

  @Test
  @DisplayName("Non positive rate and burst are refused")
  void nonPositiveConfigurationIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> new RequestRateLimiter(0, 40, this.clock::get));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> new RequestRateLimiter(20, 0, this.clock::get));
  }

  private void drain(RequestRateLimiter limiter) {
    while (limiter.tryAcquire()) {
      continue;
    }
  }

  private void advanceMillis(long millis) {
    this.clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(millis));
  }
}
