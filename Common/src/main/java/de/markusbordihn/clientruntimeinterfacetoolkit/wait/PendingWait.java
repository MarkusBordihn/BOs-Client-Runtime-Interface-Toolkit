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

package de.markusbordihn.clientruntimeinterfacetoolkit.wait;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class PendingWait {

  private final String sessionId;
  private final ConditionSet conditions;
  private final Set<StateSection> include;
  private final CompletableFuture<CommandResult> future;
  private final Set<EventName> receivedEvents = EnumSet.noneOf(EventName.class);
  private final long startedSequence;
  private final long startedNanos;
  private final long deadlineNanos;

  public PendingWait(
      String sessionId,
      ConditionSet conditions,
      Set<StateSection> include,
      long startedSequence,
      long startedNanos,
      long deadlineNanos,
      CompletableFuture<CommandResult> future) {
    this.sessionId = sessionId;
    this.conditions = conditions;
    this.include = include;
    this.startedSequence = startedSequence;
    this.startedNanos = startedNanos;
    this.deadlineNanos = deadlineNanos;
    this.future = future;
  }

  public String sessionId() {
    return this.sessionId;
  }

  public ConditionSet conditions() {
    return this.conditions;
  }

  public Set<StateSection> include() {
    return this.include;
  }

  public Set<EventName> receivedEvents() {
    return this.receivedEvents;
  }

  public void recordEvent(ToolkitEvent event) {
    this.receivedEvents.add(event.name());
  }

  public boolean overdue(long nowNanos) {
    return nowNanos - this.deadlineNanos >= 0;
  }

  public void complete(RuntimeSnapshot snapshot, ProfileSnapshot profile, long nowNanos) {
    this.future.complete(
        CommandResult.ok(
            WaitResponses.satisfied(
                snapshot, this.elapsedMillis(nowNanos), this.include, profile)));
  }

  public void timeout(RuntimeSnapshot snapshot, long nowNanos) {
    this.future.complete(
        CommandResult.failed(
            WaitResponses.timeout(snapshot, this.startedSequence, this.elapsedMillis(nowNanos))));
  }

  public void fail(ApiError error) {
    this.future.complete(CommandResult.failed(error));
  }

  private long elapsedMillis(long nowNanos) {
    return TimeUnit.NANOSECONDS.toMillis(nowNanos - this.startedNanos);
  }
}
