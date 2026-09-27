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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsReconnectScheduleTest {

  @Test
  @DisplayName("The delay doubles with every attempt")
  void delayDoublesWithEveryAttempt() {
    Assertions.assertEquals(1000L, ObsReconnectSchedule.delayMillis(1));
    Assertions.assertEquals(2000L, ObsReconnectSchedule.delayMillis(2));
    Assertions.assertEquals(4000L, ObsReconnectSchedule.delayMillis(3));
    Assertions.assertEquals(8000L, ObsReconnectSchedule.delayMillis(4));
    Assertions.assertEquals(16000L, ObsReconnectSchedule.delayMillis(5));
  }

  @Test
  @DisplayName("The delay is capped at thirty seconds")
  void delayIsCappedAtThirtySeconds() {
    Assertions.assertEquals(30000L, ObsReconnectSchedule.delayMillis(6));
    Assertions.assertEquals(30000L, ObsReconnectSchedule.delayMillis(20));
    Assertions.assertEquals(30000L, ObsReconnectSchedule.delayMillis(Integer.MAX_VALUE));
  }

  @Test
  @DisplayName("A first or missing attempt waits one second")
  void firstOrMissingAttemptWaitsOneSecond() {
    Assertions.assertEquals(1000L, ObsReconnectSchedule.delayMillis(0));
    Assertions.assertEquals(1000L, ObsReconnectSchedule.delayMillis(-3));
  }
}
