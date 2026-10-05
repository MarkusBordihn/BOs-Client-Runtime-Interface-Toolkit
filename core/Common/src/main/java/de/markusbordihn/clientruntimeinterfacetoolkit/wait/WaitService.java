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

import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionEvaluator;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class WaitService {

  public static final int MAX_PENDING_WAITS_PER_SESSION = 16;

  private static final int SCREEN_INSPECTION_TICK_INTERVAL = 5;

  private final Queue<PendingWait> pending = new ConcurrentLinkedQueue<>();
  private final RuntimeStateService runtimeStateService;
  private final LocalProfileService localProfileService;
  private final CaptureSchedule captureSchedule;
  private final ScreenInspector screenInspector;
  private final BlockInspector blockInspector;
  private final ClientTaskExecutor clientTaskExecutor;
  private final GuiQuery screenQuery;
  private final LongSupplier nanoTimeSource;
  private final int maxTimeoutMillis;

  private long inspectionTick;
  private GuiSnapshot inspectedScreen;

  public WaitService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      ClientTaskExecutor clientTaskExecutor) {
    this(
        config,
        runtimeStateService,
        localProfileService,
        captureSchedule,
        screenInspector,
        blockInspector,
        clientTaskExecutor,
        System::nanoTime);
  }

  public WaitService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      ClientTaskExecutor clientTaskExecutor,
      LongSupplier nanoTimeSource) {
    this.runtimeStateService = runtimeStateService;
    this.localProfileService = localProfileService;
    this.captureSchedule = captureSchedule;
    this.screenInspector = screenInspector;
    this.blockInspector = blockInspector;
    this.clientTaskExecutor = clientTaskExecutor;
    this.screenQuery = new GuiQuery(false, config.guiMaxDepth(), config.guiMaxWidgets());
    this.maxTimeoutMillis = config.waitMaxTimeoutMillis();
    this.nanoTimeSource = nanoTimeSource;
  }

  private static ConditionSet withResolvedTicks(ConditionSet conditions, long sequence) {
    if (conditions.conditions().stream().noneMatch(StateCondition.TicksElapsed.class::isInstance)) {
      return conditions;
    }

    List<StateCondition> resolved = new ArrayList<>(conditions.conditions().size());
    for (StateCondition condition : conditions.conditions()) {
      if (condition instanceof StateCondition.TicksElapsed ticksElapsed) {
        resolved.add(new StateCondition.SequenceAbove(sequence + ticksElapsed.ticks() - 1));
      } else {
        resolved.add(condition);
      }
    }

    return new ConditionSet(resolved, conditions.requireAll());
  }

  public int maxTimeoutMillis() {
    return this.maxTimeoutMillis;
  }

  public boolean hasPending() {
    return !this.pending.isEmpty();
  }

  public Set<EventName> awaitedEvents() {
    Set<EventName> awaited = EnumSet.noneOf(EventName.class);
    for (PendingWait wait : this.pending) {
      for (StateCondition condition : wait.conditions().conditions()) {
        if (condition instanceof StateCondition.EventReceived eventReceived) {
          awaited.addAll(eventReceived.events());
        }
      }
    }

    return awaited;
  }

  public CommandResult submit(
      CommandContext context,
      ConditionSet conditions,
      Set<StateSection> include,
      int timeoutMillis) {
    if (conditions.requiresScreenInspection() && this.screenInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("wait, no screen inspector is installed"));
    }
    if (conditions.requiresBlockInspection() && this.blockInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("wait, no block inspector is installed"));
    }
    if (include.contains(StateSection.INVENTORY) || conditions.requiresInventory()) {
      this.captureSchedule.markInventoryRead();
    }
    RuntimeSnapshot snapshot = this.runtimeStateService.published();
    ConditionSet resolved = withResolvedTicks(conditions, snapshot.sequence());
    if (!resolved.requiresScreenInspection()
        && !resolved.requiresBlockInspection()
        && ConditionEvaluator.satisfied(resolved, snapshot, null, Set.of(), this.context())) {
      return CommandResult.ok(
          WaitResponses.satisfied(snapshot, 0L, include, this.localProfileService.latest()));
    }
    if (this.pendingFor(context.session().id()) >= MAX_PENDING_WAITS_PER_SESSION) {
      return CommandResult.failed(
          ApiError.queueFull(
              "The session already waits on " + MAX_PENDING_WAITS_PER_SESSION + " conditions."));
    }
    long now = this.nanoTimeSource.getAsLong();
    CompletableFuture<CommandResult> future = new CompletableFuture<>();
    this.pending.add(
        new PendingWait(
            context.session().id(),
            resolved,
            include,
            snapshot.sequence(),
            now,
            now + TimeUnit.MILLISECONDS.toNanos(timeoutMillis),
            future));

    return CommandResult.deferred(future);
  }

  public void evaluate(RuntimeSnapshot published, List<ToolkitEvent> events) {
    if (this.pending.isEmpty()) {
      return;
    }

    GuiSnapshot screen = this.inspectScreen();
    ConditionContext context = this.context().withBlocks(this.inspectBlocks());
    long now = this.nanoTimeSource.getAsLong();
    Iterator<PendingWait> waits = this.pending.iterator();
    while (waits.hasNext()) {
      PendingWait wait = waits.next();
      events.forEach(wait::recordEvent);
      if (wait.include().contains(StateSection.INVENTORY)
          || wait.conditions().requiresInventory()) {
        this.captureSchedule.markInventoryRead();
      }
      if (ConditionEvaluator.satisfied(
          wait.conditions(), published, screen, wait.receivedEvents(), context)) {
        wait.complete(published, this.localProfileService.latest(), now);
        waits.remove();
      }
    }
  }

  public void expireOverdue() {
    if (this.pending.isEmpty()) {
      return;
    }

    long now = this.nanoTimeSource.getAsLong();
    RuntimeSnapshot snapshot = this.runtimeStateService.published();
    Iterator<PendingWait> waits = this.pending.iterator();
    while (waits.hasNext()) {
      PendingWait wait = waits.next();
      if (wait.overdue(now)) {
        wait.timeout(snapshot, now);
        waits.remove();
      }
    }
  }

  public void sessionClosed(String sessionId) {
    Iterator<PendingWait> waits = this.pending.iterator();
    while (waits.hasNext()) {
      PendingWait wait = waits.next();
      if (wait.sessionId().equals(sessionId)) {
        wait.fail(ApiError.policyDenied("The session closed before the condition matched."));
        waits.remove();
      }
    }
  }

  public void stop() {
    for (PendingWait wait : this.pending) {
      wait.fail(ApiError.capabilityUnavailable("wait, the toolkit is stopping"));
    }
    this.pending.clear();
  }

  private ConditionContext context() {
    return new ConditionContext(
        this.runtimeStateService.screenStableSince(),
        this.clientTaskExecutor.queueDepth(ThreadAffinity.CLIENT_TICK));
  }

  private int pendingFor(String sessionId) {
    int waiting = 0;
    for (PendingWait wait : this.pending) {
      if (wait.sessionId().equals(sessionId)) {
        waiting++;
      }
    }

    return waiting;
  }

  private GuiSnapshot inspectScreen() {
    if (this.screenInspector == null || !this.inspectionRequired()) {
      this.inspectedScreen = null;
      return null;
    }

    if (this.inspectedScreen == null
        || this.inspectionTick % SCREEN_INSPECTION_TICK_INTERVAL == 0) {
      this.inspectedScreen = this.screenInspector.inspect(this.screenQuery);
    }
    this.inspectionTick++;

    return this.inspectedScreen;
  }

  private Map<BlockPositionSnapshot, BlockStateSnapshot> inspectBlocks() {
    if (this.blockInspector == null) {
      return Map.of();
    }

    Set<BlockPositionSnapshot> positions = new HashSet<>();
    for (PendingWait wait : this.pending) {
      positions.addAll(wait.conditions().blockPositions());
    }

    return positions.isEmpty() ? Map.of() : this.blockInspector.inspectAll(positions);
  }

  private boolean inspectionRequired() {
    for (PendingWait wait : this.pending) {
      if (wait.conditions().requiresScreenInspection()) {
        return true;
      }
    }

    return false;
  }
}
