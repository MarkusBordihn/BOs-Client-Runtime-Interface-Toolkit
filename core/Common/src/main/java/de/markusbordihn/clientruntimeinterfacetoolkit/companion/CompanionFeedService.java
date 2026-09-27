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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class CompanionFeedService {

  public static final int DEFAULT_RATE_PER_SECOND = 2;

  private static final Set<EventName> FEED_EVENTS = Set.of(EventName.COMPANION_STATE);

  private final Map<String, FeedState> feeds = new ConcurrentHashMap<>();
  private final EventDispatcher eventDispatcher;
  private final Supplier<ProfileSnapshot> profileSource;
  private final LongSupplier nanoTimeSource;
  private final int maximumRatePerSecond;

  public CompanionFeedService(
      EventDispatcher eventDispatcher,
      Supplier<ProfileSnapshot> profileSource,
      int maximumRatePerSecond) {
    this(eventDispatcher, profileSource, maximumRatePerSecond, System::nanoTime);
  }

  public CompanionFeedService(
      EventDispatcher eventDispatcher,
      Supplier<ProfileSnapshot> profileSource,
      int maximumRatePerSecond,
      LongSupplier nanoTimeSource) {
    this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher");
    this.profileSource = Objects.requireNonNull(profileSource, "profileSource");
    this.maximumRatePerSecond = maximumRatePerSecond;
    this.nanoTimeSource = Objects.requireNonNull(nanoTimeSource, "nanoTimeSource");
  }

  public int maximumRatePerSecond() {
    return this.maximumRatePerSecond;
  }

  public boolean hasSubscribers() {
    return !this.feeds.isEmpty();
  }

  public int subscriberCount() {
    return this.feeds.size();
  }

  public int subscribe(Session session, int ratePerSecond) {
    int effectiveRate = Math.max(1, Math.min(ratePerSecond, this.maximumRatePerSecond));
    this.feeds.put(session.id(), new FeedState(effectiveRate, this.nanoTimeSource.getAsLong()));
    this.eventDispatcher.enableFeed(session, FEED_EVENTS);
    return effectiveRate;
  }

  public void unsubscribe(String sessionId) {
    if (this.feeds.remove(sessionId) == null) {
      return;
    }

    this.eventDispatcher.disableFeed(sessionId);
  }

  public void publish(RuntimeSnapshot snapshot) {
    if (snapshot == null || this.feeds.isEmpty()) {
      return;
    }
    long nowNanos = this.nanoTimeSource.getAsLong();
    JsonObject payload = null;
    for (Map.Entry<String, FeedState> feed : this.feeds.entrySet()) {
      FeedState state = feed.getValue();
      if (!state.due(nowNanos)) {
        continue;
      }
      if (payload == null) {
        payload = CompanionResponses.state(snapshot, this.profileSource.get());
      }
      if (!state.changed(payload)) {
        continue;
      }

      this.eventDispatcher.publishTo(
          feed.getKey(),
          new ToolkitEvent(
              EventName.COMPANION_STATE, snapshot.sequence(), snapshot.gameTick(), payload, false));
    }
  }

  public void sessionClosed(String sessionId) {
    this.feeds.remove(sessionId);
  }

  public void stop() {
    this.feeds.clear();
  }

  private static final class FeedState {

    private final long intervalNanos;

    private long nextDueNanos;
    private JsonObject lastPayload;

    private FeedState(int ratePerSecond, long nowNanos) {
      this.intervalNanos = TimeUnit.SECONDS.toNanos(1) / ratePerSecond;
      this.nextDueNanos = nowNanos;
    }

    private boolean due(long nowNanos) {
      if (nowNanos - this.nextDueNanos < 0) {
        return false;
      }

      this.nextDueNanos = nowNanos + this.intervalNanos;
      return true;
    }

    private boolean changed(JsonObject payload) {
      if (payload.equals(this.lastPayload)) {
        return false;
      }

      this.lastPayload = payload;
      return true;
    }
  }
}
