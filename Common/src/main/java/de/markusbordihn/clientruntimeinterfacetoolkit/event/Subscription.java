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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class Subscription {

  public static final long DROP_REPORT_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(1);

  private final Session session;
  private final BlockingQueue<ToolkitEvent> queue;
  private final Coalescer coalescer = new Coalescer();
  private final AtomicBoolean scheduled = new AtomicBoolean();
  private final AtomicInteger droppedCount = new AtomicInteger();
  private final Set<EventFamily> droppedFamilies = EnumSet.noneOf(EventFamily.class);

  private volatile Set<EventFamily> families;
  private volatile boolean coalesce;
  private volatile long lastSequence;
  private volatile Long lastGameTick;
  private long lastDropReportNanos;

  public Subscription(Session session, Set<EventFamily> families, boolean coalesce, int capacity) {
    this.session = session;
    this.queue = new ArrayBlockingQueue<>(capacity);
    this.families = Set.copyOf(families);
    this.coalesce = coalesce;
  }

  public Session session() {
    return this.session;
  }

  public Set<EventFamily> families() {
    return this.families;
  }

  public boolean coalesce() {
    return this.coalesce;
  }

  public void resubscribe(Set<EventFamily> families, boolean coalesce) {
    this.families = Set.copyOf(families);
    this.coalesce = coalesce;
    this.coalescer.reset();
  }

  public boolean isEmpty() {
    return this.families.isEmpty();
  }

  public void offer(ToolkitEvent event) {
    if (!this.families.contains(event.family())) {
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
    synchronized (this.droppedFamilies) {
      this.droppedFamilies.add(event.family());
    }
  }

  public DropReport pollDropReport(long nowNanos) {
    if (this.droppedCount.get() == 0
        || nowNanos - this.lastDropReportNanos < DROP_REPORT_INTERVAL_NANOS) {
      return null;
    }
    this.lastDropReportNanos = nowNanos;
    List<String> families;
    synchronized (this.droppedFamilies) {
      families = this.droppedFamilies.stream().map(EventFamily::wireName).toList();
      this.droppedFamilies.clear();
    }

    return new DropReport(
        this.droppedCount.getAndSet(0), families, this.lastSequence, this.lastGameTick);
  }

  public record DropReport(int count, List<String> families, long sequence, Long gameTick) {}
}
