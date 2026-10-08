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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientHealthWatchTest {

  @Test
  @DisplayName("A failure is reported once and ends the checks")
  void failureIsReportedOnce() throws InterruptedException {
    AtomicInteger checkCount = new AtomicInteger();
    List<String> reasons = new CopyOnWriteArrayList<>();
    CountDownLatch reported = new CountDownLatch(1);

    try (ClientHealthWatch watch =
        ClientHealthWatch.start(
            () ->
                checkCount.incrementAndGet() < 2
                    ? Optional.empty()
                    : Optional.of("The client wrote a crash report."),
            reason -> {
              reasons.add(reason);
              reported.countDown();
            })) {
      Assertions.assertTrue(reported.await(10, TimeUnit.SECONDS));
      Thread.sleep(ClientHealthWatch.CHECK_INTERVAL.multipliedBy(2).toMillis());
    }

    Assertions.assertEquals(List.of("The client wrote a crash report."), reasons);
    Assertions.assertEquals(2, checkCount.get());
  }
}
