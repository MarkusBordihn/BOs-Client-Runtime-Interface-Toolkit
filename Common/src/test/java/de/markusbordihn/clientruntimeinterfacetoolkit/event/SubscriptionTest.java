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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SubscriptionTest {

  private static final int CAPACITY = 4;

  @Test
  @DisplayName("An event of a family that is not subscribed is ignored")
  void unsubscribedFamilyIsIgnored() {
    Subscription subscription = this.subscription(Set.of(EventFamily.SCREEN), false);

    subscription.offer(EventFixtures.event(EventFamily.HOTBAR, 1L));

    Assertions.assertNull(subscription.poll());
  }

  @Test
  @DisplayName("Coalescing is only applied while it is switched on")
  void coalescingIsOnlyAppliedWhileSwitchedOn() {
    Subscription coalescing = this.subscription(Set.of(EventFamily.PLAYER_MOVEMENT), true);
    Subscription verbatim = this.subscription(Set.of(EventFamily.PLAYER_MOVEMENT), false);

    for (long sequence = 1L; sequence <= 3L; sequence++) {
      ToolkitEvent event = EventFixtures.coalescable(EventFamily.PLAYER_MOVEMENT, sequence);
      coalescing.offer(event);
      verbatim.offer(event);
    }

    Assertions.assertEquals(1, this.drain(coalescing));
    Assertions.assertEquals(3, this.drain(verbatim));
  }

  @Test
  @DisplayName("A full queue drops the oldest event")
  void fullQueueDropsOldestEvent() {
    Subscription subscription = this.subscription(Set.of(EventFamily.SCREEN), false);
    for (long sequence = 1L; sequence <= CAPACITY + 2L; sequence++) {
      subscription.offer(EventFixtures.screenChanged(sequence));
    }

    Assertions.assertEquals(3L, subscription.poll().sequence());
    Assertions.assertEquals(2, subscription.pollDropReport(Long.MAX_VALUE).count());
  }

  @Test
  @DisplayName("Drops are reported at most once per second")
  void dropsAreReportedAtMostOncePerSecond() {
    Subscription subscription = this.subscription(Set.of(EventFamily.SCREEN), false);
    subscription.recordDrop(EventFixtures.screenChanged(1L));

    Subscription.DropReport first =
        subscription.pollDropReport(Subscription.DROP_REPORT_INTERVAL_NANOS);
    subscription.recordDrop(EventFixtures.screenChanged(2L));

    Assertions.assertEquals(1, first.count());
    Assertions.assertEquals(List.of(EventFamily.SCREEN.wireName()), first.families());
    Assertions.assertNull(
        subscription.pollDropReport(Subscription.DROP_REPORT_INTERVAL_NANOS + 1L));
    Assertions.assertEquals(
        1, subscription.pollDropReport(2L * Subscription.DROP_REPORT_INTERVAL_NANOS).count());
  }

  @Test
  @DisplayName("Nothing is reported while no event was dropped")
  void nothingIsReportedWithoutDrops() {
    Assertions.assertNull(
        this.subscription(Set.of(EventFamily.SCREEN), false).pollDropReport(Long.MAX_VALUE));
  }

  @Test
  @DisplayName("A resubscribe replaces the families and clears the coalescing state")
  void resubscribeReplacesFamilies() {
    Subscription subscription = this.subscription(Set.of(EventFamily.PLAYER_MOVEMENT), true);
    subscription.offer(EventFixtures.coalescable(EventFamily.PLAYER_MOVEMENT, 1L));
    subscription.resubscribe(Set.of(EventFamily.PLAYER_MOVEMENT, EventFamily.HOTBAR), true);
    subscription.offer(EventFixtures.coalescable(EventFamily.PLAYER_MOVEMENT, 2L));

    Assertions.assertEquals(
        Set.of(EventFamily.PLAYER_MOVEMENT, EventFamily.HOTBAR), subscription.families());
    Assertions.assertEquals(2, this.drain(subscription));
  }

  @Test
  @DisplayName("A subscription is only scheduled once until it was dispatched")
  void subscriptionIsOnlyScheduledOnce() {
    Subscription subscription = this.subscription(Set.of(EventFamily.SCREEN), false);

    Assertions.assertTrue(subscription.markScheduled());
    Assertions.assertFalse(subscription.markScheduled());
    subscription.clearScheduled();
    Assertions.assertTrue(subscription.markScheduled());
  }

  private Subscription subscription(Set<EventFamily> families, boolean coalesce) {
    Session session =
        new Session(
            "s1", Mockito.mock(Session.Channel.class), new RequestRateLimiter(100, 200, () -> 0L));
    return new Subscription(session, families, coalesce, CAPACITY);
  }

  private int drain(Subscription subscription) {
    int polled = 0;
    while (subscription.poll() != null) {
      polled++;
    }

    return polled;
  }
}
