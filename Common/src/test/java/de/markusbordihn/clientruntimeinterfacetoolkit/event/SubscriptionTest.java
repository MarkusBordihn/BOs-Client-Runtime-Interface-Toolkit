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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SubscriptionTest {

  private static final int CAPACITY = 4;

  @Test
  @DisplayName("An event that is not subscribed is ignored")
  void unsubscribedEventIsIgnored() {
    Subscription subscription = this.subscription(Set.of(EventName.SCREEN_CHANGED), false);

    subscription.offer(EventFixtures.event(EventName.HOTBAR_CHANGED, 1L));

    Assertions.assertNull(subscription.poll());
  }

  @Test
  @DisplayName("An unselected name of a subscribed family is ignored")
  void unselectedNameOfSubscribedFamilyIsIgnored() {
    Subscription subscription = this.subscription(Set.of(EventName.WORLD_CHANGED), false);

    subscription.offer(EventFixtures.event(EventName.WORLD_TIME_CHANGED, 1L));

    Assertions.assertNull(subscription.poll());
  }

  @Test
  @DisplayName("Coalescing is only applied while it is switched on")
  void coalescingIsOnlyAppliedWhileSwitchedOn() {
    Subscription coalescing = this.subscription(Set.of(EventName.PLAYER_MOVEMENT_CHANGED), true);
    Subscription verbatim = this.subscription(Set.of(EventName.PLAYER_MOVEMENT_CHANGED), false);

    for (long sequence = 1L; sequence <= 3L; sequence++) {
      ToolkitEvent event = EventFixtures.coalescable(EventName.PLAYER_MOVEMENT_CHANGED, sequence);
      coalescing.offer(event);
      verbatim.offer(event);
    }

    Assertions.assertEquals(1, this.drain(coalescing));
    Assertions.assertEquals(3, this.drain(verbatim));
  }

  @Test
  @DisplayName("A full queue drops the oldest event")
  void fullQueueDropsOldestEvent() {
    Subscription subscription = this.subscription(Set.of(EventName.SCREEN_CHANGED), false);
    for (long sequence = 1L; sequence <= CAPACITY + 2L; sequence++) {
      subscription.offer(EventFixtures.screenChanged(sequence));
    }

    Assertions.assertEquals(3L, subscription.poll().sequence());
    Assertions.assertEquals(2, subscription.pollDropReport(Long.MAX_VALUE).count());
  }

  @Test
  @DisplayName("Drops are reported at most once per second")
  void dropsAreReportedAtMostOncePerSecond() {
    Subscription subscription = this.subscription(Set.of(EventName.SCREEN_CHANGED), false);
    subscription.recordDrop(EventFixtures.screenChanged(1L));

    Subscription.DropReport first =
        subscription.pollDropReport(Subscription.DROP_REPORT_INTERVAL_NANOS);
    subscription.recordDrop(EventFixtures.screenChanged(2L));

    Assertions.assertEquals(1, first.count());
    Assertions.assertEquals(Set.of(EventName.SCREEN_CHANGED), first.events());
    Assertions.assertNull(
        subscription.pollDropReport(Subscription.DROP_REPORT_INTERVAL_NANOS + 1L));
    Assertions.assertEquals(
        1, subscription.pollDropReport(2L * Subscription.DROP_REPORT_INTERVAL_NANOS).count());
  }

  @Test
  @DisplayName("Nothing is reported while no event was dropped")
  void nothingIsReportedWithoutDrops() {
    Assertions.assertNull(
        this.subscription(Set.of(EventName.SCREEN_CHANGED), false).pollDropReport(Long.MAX_VALUE));
  }

  @Test
  @DisplayName("A resubscribe replaces the events and clears the coalescing state")
  void resubscribeReplacesEvents() {
    Subscription subscription = this.subscription(Set.of(EventName.PLAYER_MOVEMENT_CHANGED), true);
    subscription.offer(EventFixtures.coalescable(EventName.PLAYER_MOVEMENT_CHANGED, 1L));
    subscription.resubscribe(
        Set.of(EventName.PLAYER_MOVEMENT_CHANGED, EventName.HOTBAR_CHANGED), true);
    subscription.offer(EventFixtures.coalescable(EventName.PLAYER_MOVEMENT_CHANGED, 2L));

    Assertions.assertEquals(
        Set.of(EventName.PLAYER_MOVEMENT_CHANGED, EventName.HOTBAR_CHANGED),
        subscription.familyEvents());
    Assertions.assertEquals(2, this.drain(subscription));
  }

  @Test
  @DisplayName("A subscription is only scheduled once until it was dispatched")
  void subscriptionIsOnlyScheduledOnce() {
    Subscription subscription = this.subscription(Set.of(EventName.SCREEN_CHANGED), false);

    Assertions.assertTrue(subscription.markScheduled());
    Assertions.assertFalse(subscription.markScheduled());
    subscription.clearScheduled();
    Assertions.assertTrue(subscription.markScheduled());
  }

  private Subscription subscription(Set<EventName> events, boolean coalesce) {
    Session session =
        new Session(
            "s1", Mockito.mock(Session.Channel.class), new RequestRateLimiter(100, 200, () -> 0L));
    return new Subscription(session, events, coalesce, CAPACITY);
  }

  private int drain(Subscription subscription) {
    int polled = 0;
    while (subscription.poll() != null) {
      polled++;
    }

    return polled;
  }
}
