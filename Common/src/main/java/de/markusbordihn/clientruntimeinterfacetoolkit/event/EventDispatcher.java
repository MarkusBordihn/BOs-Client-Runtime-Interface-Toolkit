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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.LongSupplier;

public final class EventDispatcher {

  private static final long IDLE_POLL_MILLIS = 250;

  private final Map<String, Subscription> subscriptions = new ConcurrentHashMap<>();
  private final BlockingQueue<Subscription> ready = new LinkedBlockingQueue<>();
  private final LongAdder delivered = new LongAdder();
  private final LongAdder dropped = new LongAdder();
  private final LongSupplier nanoTimeSource;
  private final int queueCapacity;
  private final Thread worker;

  private volatile boolean running = true;

  public EventDispatcher(int queueCapacity) {
    this(queueCapacity, System::nanoTime);
  }

  public EventDispatcher(int queueCapacity, LongSupplier nanoTimeSource) {
    this.queueCapacity = queueCapacity;
    this.nanoTimeSource = nanoTimeSource;
    this.worker = new Thread(this::dispatchLoop, Constants.MOD_ID + "-event-dispatcher");
    this.worker.setDaemon(true);
    this.worker.start();
  }

  public int queueCapacity() {
    return this.queueCapacity;
  }

  public boolean hasSubscribers() {
    return !this.subscriptions.isEmpty();
  }

  public int subscriberCount() {
    return this.subscriptions.size();
  }

  public long deliveredCount() {
    return this.delivered.sum();
  }

  public long droppedCount() {
    return this.dropped.sum();
  }

  public Set<EventName> selectedEvents() {
    Set<EventName> selected = EnumSet.noneOf(EventName.class);
    for (Subscription subscription : this.subscriptions.values()) {
      selected.addAll(subscription.events());
    }

    return selected;
  }

  public Set<EventName> subscribe(Session session, Set<EventName> events, boolean coalesce) {
    Subscription subscription =
        this.subscriptions.computeIfAbsent(
            session.id(),
            sessionId ->
                new Subscription(session, events, coalesce, this.queueCapacity, this.dropped));
    subscription.resubscribe(events, coalesce);
    return subscription.events();
  }

  public Set<EventName> unsubscribe(Session session, Set<EventName> events) {
    Subscription subscription = this.subscriptions.get(session.id());
    if (subscription == null) {
      return Set.of();
    }
    if (events.isEmpty()) {
      this.subscriptions.remove(session.id());
      return Set.of();
    }
    Set<EventName> remaining = EnumSet.noneOf(EventName.class);
    remaining.addAll(subscription.events());
    remaining.removeAll(events);
    if (remaining.isEmpty()) {
      this.subscriptions.remove(session.id());
      return Set.of();
    }

    subscription.resubscribe(remaining, subscription.coalesce());
    return subscription.events();
  }

  public void publish(List<ToolkitEvent> events) {
    if (events.isEmpty()) {
      return;
    }

    for (Subscription subscription : this.subscriptions.values()) {
      for (ToolkitEvent event : events) {
        subscription.offer(event);
      }
      this.schedule(subscription);
    }
  }

  public void sessionClosed(String sessionId) {
    this.subscriptions.remove(sessionId);
  }

  public void stop() {
    this.running = false;
    this.subscriptions.clear();
    this.worker.interrupt();
  }

  private void schedule(Subscription subscription) {
    if (subscription.markScheduled()) {
      this.ready.add(subscription);
    }
  }

  private void dispatchLoop() {
    while (this.running) {
      Subscription subscription;
      try {
        subscription = this.ready.poll(IDLE_POLL_MILLIS, TimeUnit.MILLISECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      }
      if (subscription == null) {
        continue;
      }
      subscription.clearScheduled();
      this.dispatch(subscription);
    }
  }

  private void dispatch(Subscription subscription) {
    Session session = subscription.session();
    boolean writable = session.isWritable();
    for (ToolkitEvent event = subscription.poll(); event != null; event = subscription.poll()) {
      if (writable) {
        session.send(EventResponses.frame(event));
        this.delivered.increment();
        continue;
      }
      subscription.recordDrop(event);
    }
    Subscription.DropReport report = subscription.pollDropReport(this.nanoTimeSource.getAsLong());
    if (report != null) {
      session.send(EventResponses.droppedFrame(report));
    }
  }
}
