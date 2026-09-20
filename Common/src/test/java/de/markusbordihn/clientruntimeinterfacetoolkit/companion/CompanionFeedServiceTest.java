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

package de.markusbordihn.clientruntimeinterfacetoolkit.companion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CompanionStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.TargetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompanionFeedServiceTest {

  private static final int QUEUE_CAPACITY = 32;
  private static final int MAXIMUM_RATE_PER_SECOND = 5;
  private static final int RATE_PER_SECOND = 2;
  private static final long HALF_SECOND_NANOS = TimeUnit.MILLISECONDS.toNanos(500);
  private static final long AWAIT_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(5);

  private final EventDispatcher eventDispatcher = new EventDispatcher(QUEUE_CAPACITY);
  private final RecordingChannel channel = new RecordingChannel();
  private final Session session =
      new Session("s1", this.channel, new RequestRateLimiter(100, 200, () -> 0L));
  private final AtomicLong nanoTime = new AtomicLong();
  private final CompanionFeedService service =
      new CompanionFeedService(
          this.eventDispatcher,
          SnapshotFixtures::profile,
          MAXIMUM_RATE_PER_SECOND,
          this.nanoTime::get);

  @AfterEach
  void stopDispatcher() {
    this.eventDispatcher.stop();
  }

  @Test
  @DisplayName("A rate above the maximum is clamped instead of refused")
  void rateAboveTheMaximumIsClamped() {
    Assertions.assertEquals(
        MAXIMUM_RATE_PER_SECOND, this.service.subscribe(this.session, MAXIMUM_RATE_PER_SECOND + 7));
    Assertions.assertEquals(RATE_PER_SECOND, this.service.subscribe(this.session, RATE_PER_SECOND));
  }

  @Test
  @DisplayName("A rate of two sends at most one frame every 500 ms")
  void rateOfTwoSendsOneFrameEveryHalfSecond() {
    this.service.subscribe(this.session, RATE_PER_SECOND);

    this.publishAt(0L, SnapshotFixtures.inWorld());
    this.publishAt(HALF_SECOND_NANOS - 1L, this.lookingAtAnEntity());
    this.publishAt(HALF_SECOND_NANOS, SnapshotFixtures.atMenu());

    Assertions.assertEquals(2, this.awaitFrames(2).size());
  }

  @Test
  @DisplayName("A frame equal to the one before is not sent")
  void frameEqualToTheOneBeforeIsNotSent() {
    this.service.subscribe(this.session, RATE_PER_SECOND);

    this.publishAt(0L, SnapshotFixtures.inWorld());
    this.publishAt(HALF_SECOND_NANOS, SnapshotFixtures.inWorld());
    this.publishAt(2L * HALF_SECOND_NANOS, this.lookingAtAnEntity());

    List<JsonObject> frames = this.awaitFrames(2);
    Assertions.assertEquals(2, frames.size());
    Assertions.assertEquals(TargetKind.ENTITY.wireName(), this.targetKind(frames.get(1)));
  }

  @Test
  @DisplayName("An event subscription of the same session does not stop the feed")
  void eventSubscriptionDoesNotStopTheFeed() {
    this.service.subscribe(this.session, RATE_PER_SECOND);
    this.eventDispatcher.subscribe(this.session, EventName.of(EventFamily.SCREEN), true);

    Assertions.assertTrue(
        this.eventDispatcher.selectedEvents().contains(EventName.COMPANION_STATE));

    this.eventDispatcher.unsubscribe(this.session, Set.of());
    this.publishAt(0L, SnapshotFixtures.inWorld());

    Assertions.assertEquals(1, this.awaitFrames(1).size());
    Assertions.assertTrue(this.eventDispatcher.hasSubscribers());
  }

  @Test
  @DisplayName("Unsubscribing drops the feed and the subscription it created")
  void unsubscribingDropsFeedAndSubscription() {
    this.service.subscribe(this.session, RATE_PER_SECOND);
    this.service.unsubscribe(this.session.id());
    this.publishAt(0L, SnapshotFixtures.inWorld());

    Assertions.assertFalse(this.service.hasSubscribers());
    Assertions.assertFalse(this.eventDispatcher.hasSubscribers());
    Assertions.assertTrue(this.channel.messages.isEmpty());
  }

  @Test
  @DisplayName("Unsubscribing keeps an event subscription of the same session")
  void unsubscribingKeepsEventSubscription() {
    this.service.subscribe(this.session, RATE_PER_SECOND);
    this.eventDispatcher.subscribe(this.session, EventName.of(EventFamily.SCREEN), true);
    this.service.unsubscribe(this.session.id());

    Assertions.assertTrue(this.eventDispatcher.hasSubscribers());
    Assertions.assertFalse(
        this.eventDispatcher.selectedEvents().contains(EventName.COMPANION_STATE));
  }

  @Test
  @DisplayName("A closed session no longer feeds")
  void closedSessionNoLongerFeeds() {
    this.service.subscribe(this.session, RATE_PER_SECOND);
    this.service.sessionClosed(this.session.id());

    Assertions.assertFalse(this.service.hasSubscribers());
  }

  private RuntimeSnapshot lookingAtAnEntity() {
    return SnapshotFixtures.inWorldLookingAt(SnapshotFixtures.entityTarget());
  }

  private void publishAt(long nanos, RuntimeSnapshot snapshot) {
    this.nanoTime.set(nanos);
    this.service.publish(snapshot);
  }

  private String targetKind(JsonObject frame) {
    return frame
        .getAsJsonObject("data")
        .getAsJsonObject(CompanionStateField.TARGET.wireName())
        .get(TargetField.TYPE.wireName())
        .getAsString();
  }

  private List<JsonObject> awaitFrames(int count) {
    long deadline = System.nanoTime() + AWAIT_TIMEOUT_NANOS;
    while (this.channel.messages.size() < count && System.nanoTime() - deadline < 0) {
      Thread.onSpinWait();
    }

    return this.channel.messages.stream()
        .map(message -> JsonParser.parseString(message).getAsJsonObject())
        .toList();
  }

  private static final class RecordingChannel implements Session.Channel {

    private final List<String> messages = new CopyOnWriteArrayList<>();

    @Override
    public void send(String message) {
      this.messages.add(message);
    }

    @Override
    public void sendBinary(byte[] frame) {
      Assertions.fail("The companion feed never sends a binary frame.");
    }

    @Override
    public boolean isWritable() {
      return true;
    }

    @Override
    public void close() {
      this.messages.clear();
    }
  }
}
