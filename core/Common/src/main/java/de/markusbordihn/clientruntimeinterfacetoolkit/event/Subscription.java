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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

public final class Subscription {

  public static final long DROP_REPORT_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(1);

  private final Session session;
  private final BlockingQueue<ToolkitEvent> queue;
  private final Coalescer coalescer = new Coalescer();
  private final AtomicBoolean scheduled = new AtomicBoolean();
  private final AtomicInteger droppedCount = new AtomicInteger();
  private final Set<EventName> droppedEvents = EnumSet.noneOf(EventName.class);
  private final LongAdder droppedTotal;

  private volatile Set<EventName> familyEvents;
  private volatile Set<EventName> feedEvents = Set.of();
  private volatile boolean coalesce;
  private volatile long lastSequence;
  private volatile Long lastGameTick;
  private long lastDropReportNanos;

  public Subscription(Session session, Set<EventName> events, boolean coalesce, int capacity) {
    this(session, events, coalesce, capacity, new LongAdder());
  }

  public Subscription(
      Session session,
      Set<EventName> events,
      boolean coalesce,
      int capacity,
      LongAdder droppedTotal) {
    this.session = session;
    this.queue = new ArrayBlockingQueue<>(capacity);
    this.familyEvents = Set.copyOf(events);
    this.coalesce = coalesce;
    this.droppedTotal = droppedTotal;
  }

  public Session session() {
    return this.session;
  }

  public Set<EventName> familyEvents() {
    return this.familyEvents;
  }

  public Set<EventName> selectedEvents() {
    if (this.feedEvents.isEmpty()) {
      return this.familyEvents;
    }

    Set<EventName> selected = EnumSet.noneOf(EventName.class);
    selected.addAll(this.familyEvents);
    selected.addAll(this.feedEvents);

    return Set.copyOf(selected);
  }

  public boolean coalesce() {
    return this.coalesce;
  }

  public void resubscribe(Set<EventName> events, boolean coalesce) {
    this.familyEvents = Set.copyOf(events);
    this.coalesce = coalesce;
    this.coalescer.reset();
  }

  public void enableFeed(Set<EventName> events) {
    this.feedEvents = Set.copyOf(events);
  }

  public void disableFeed() {
    this.feedEvents = Set.of();
  }

  public boolean isEmpty() {
    return this.familyEvents.isEmpty() && this.feedEvents.isEmpty();
  }

  public void offer(ToolkitEvent event) {
    if (!this.familyEvents.contains(event.name()) && !this.feedEvents.contains(event.name())) {
      return;
    }

    this.lastSequence = event.sequence();
    this.lastGameTick = event.gameTick();
    if (this.coalesce && !this.coalescer.accept(event)) {
      return;
    }

    while (!this.queue.offer(event)) {
      ToolkitEvent oldest = this.queue.poll();
      if (oldest == null) {
        return;
      }

      this.recordDrop(oldest);
    }
  }

  public ToolkitEvent poll() {
    return this.queue.poll();
  }

  public boolean markScheduled() {
    return this.scheduled.compareAndSet(false, true);
  }

  public void clearScheduled() {
    this.scheduled.set(false);
  }

  public void recordDrop(ToolkitEvent event) {
    this.droppedCount.incrementAndGet();
    this.droppedTotal.increment();
    synchronized (this.droppedEvents) {
      this.droppedEvents.add(event.name());
    }
  }

  public DropReport pollDropReport(long nowNanos) {
    if (this.droppedCount.get() == 0
        || nowNanos - this.lastDropReportNanos < DROP_REPORT_INTERVAL_NANOS) {
      return null;
    }

    this.lastDropReportNanos = nowNanos;
    Set<EventName> events;
    synchronized (this.droppedEvents) {
      events = Set.copyOf(this.droppedEvents);
      this.droppedEvents.clear();
    }

    return new DropReport(
        this.droppedCount.getAndSet(0), events, this.lastSequence, this.lastGameTick);
  }

  public record DropReport(int count, Set<EventName> events, long sequence, Long gameTick) {}
}
