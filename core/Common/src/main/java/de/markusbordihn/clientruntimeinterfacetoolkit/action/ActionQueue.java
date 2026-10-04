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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Predicate;

public final class ActionQueue {

  private final List<PendingAction> pending = new ArrayList<>();
  private final LongAdder rejected = new LongAdder();
  private final int capacity;

  public ActionQueue(int capacity) {
    this.capacity = capacity;
  }

  public synchronized boolean offer(PendingAction action) {
    if (this.pending.size() >= this.capacity) {
      this.rejected.increment();
      return false;
    }

    this.pending.add(action);
    return true;
  }

  public synchronized int size() {
    return this.pending.size();
  }

  public long rejectedCount() {
    return this.rejected.sum();
  }

  public synchronized List<PendingAction> select(int limit) {
    List<PendingAction> selected = new ArrayList<>();
    Set<String> blockedSessions = new HashSet<>();
    Iterator<PendingAction> candidates = this.pending.iterator();
    while (candidates.hasNext() && selected.size() < limit) {
      PendingAction candidate = candidates.next();
      if (blockedSessions.contains(candidate.sessionId())) {
        continue;
      }
      selected.add(candidate);
      candidates.remove();
      if (!candidate.batchable()) {
        blockedSessions.add(candidate.sessionId());
      }
    }
    return selected;
  }

  public synchronized List<PendingAction> removeOverdue(long nowNanos) {
    return this.removeMatching(candidate -> candidate.overdue(nowNanos));
  }

  public synchronized List<PendingAction> removeSession(String sessionId) {
    return this.removeMatching(candidate -> candidate.sessionId().equals(sessionId));
  }

  public synchronized List<PendingAction> removeAll() {
    List<PendingAction> removed = new ArrayList<>(this.pending);
    this.pending.clear();
    return removed;
  }

  private List<PendingAction> removeMatching(Predicate<PendingAction> filter) {
    List<PendingAction> removed = new ArrayList<>();
    Iterator<PendingAction> candidates = this.pending.iterator();
    while (candidates.hasNext()) {
      PendingAction candidate = candidates.next();
      if (filter.test(candidate)) {
        removed.add(candidate);
        candidates.remove();
      }
    }
    return removed;
  }
}
