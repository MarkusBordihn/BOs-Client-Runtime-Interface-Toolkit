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

import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionEvaluator;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.PatternTimeoutException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public final class WaitService {

  public static final int MAX_PENDING_WAITS_PER_SESSION = 16;

  private static final int SCREEN_INSPECTION_TICK_INTERVAL = 5;

  private final Queue<PendingWait> pending = new ConcurrentLinkedQueue<>();
  private final RuntimeStateService runtimeStateService;
  private final LocalProfileService localProfileService;
  private final CaptureSchedule captureSchedule;
  private final ClientInspectors inspectors;
  private final ClientTaskExecutor clientTaskExecutor;
  private final Predicate<String> declaredExtensionEvent;
  private final GuiQuery screenQuery;
  private final LongSupplier nanoTimeSource;
  private final int maxTimeoutMillis;

  private long inspectionTick;
  private GuiSnapshot inspectedScreen;
  private long inspectedScreenStableSince;

  public WaitService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      ClientInspectors inspectors,
      ClientTaskExecutor clientTaskExecutor,
      Predicate<String> declaredExtensionEvent) {
    this(
        config,
        runtimeStateService,
        localProfileService,
        captureSchedule,
        inspectors,
        clientTaskExecutor,
        declaredExtensionEvent,
        System::nanoTime);
  }

  public WaitService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      ClientInspectors inspectors,
      ClientTaskExecutor clientTaskExecutor,
      Predicate<String> declaredExtensionEvent,
      LongSupplier nanoTimeSource) {
    this.runtimeStateService = runtimeStateService;
    this.localProfileService = localProfileService;
    this.captureSchedule = captureSchedule;
    this.inspectors = inspectors;
    this.clientTaskExecutor = clientTaskExecutor;
    this.declaredExtensionEvent = declaredExtensionEvent;
    this.screenQuery = new GuiQuery(false, config.guiMaxDepth(), config.guiMaxWidgets());
    this.maxTimeoutMillis = config.waitMaxTimeoutMillis();
    this.nanoTimeSource = nanoTimeSource;
  }

  private static ConditionSet resolvedAgainst(ConditionSet conditions, RuntimeSnapshot snapshot) {
    if (conditions.conditions().stream()
        .noneMatch(
            condition ->
                condition instanceof StateCondition.TicksElapsed
                    || condition instanceof StateCondition.MovedBeyond
                    || condition instanceof StateCondition.PlayerStill)) {
      return conditions;
    }

    List<StateCondition> resolved = new ArrayList<>(conditions.conditions().size());
    for (StateCondition condition : conditions.conditions()) {
      if (condition instanceof StateCondition.TicksElapsed ticksElapsed) {
        resolved.add(
            new StateCondition.SequenceAbove(snapshot.sequence() + ticksElapsed.ticks() - 1));
      } else if (condition instanceof StateCondition.MovedBeyond movedBeyond) {
        resolved.add(movedBeyond.withOrigin(snapshot.player().position()));
      } else if (condition instanceof StateCondition.PlayerStill playerStill) {
        resolved.add(playerStill.requestedAt(snapshot.sequence()));
      } else {
        resolved.add(condition);
      }
    }

    return new ConditionSet(resolved, conditions.requireAll());
  }

  private static boolean needsPlayerAtSubmit(ConditionSet conditions) {
    return conditions.conditions().stream().anyMatch(StateCondition.MovedBeyond.class::isInstance);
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
          for (String name : eventReceived.events()) {
            EventName event = WireNamed.fromWireName(EventName.class, name);
            if (event != null) {
              awaited.add(event);
            }
          }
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
    Optional<String> missingInspector = this.inspectors.missingInspector(conditions);
    if (missingInspector.isPresent()) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(
              "wait, no " + missingInspector.get() + " inspector is installed"));
    }
    Optional<String> undeclaredEvent = this.undeclaredEvent(conditions);
    if (undeclaredEvent.isPresent()) {
      return CommandResult.failed(
          ApiError.invalidParams("No extension declares the event " + undeclaredEvent.get() + "."));
    }
    if (include.contains(StateSection.INVENTORY) || conditions.requiresInventory()) {
      this.captureSchedule.markInventoryRead();
    }
    RuntimeSnapshot snapshot = this.runtimeStateService.published();
    if (needsPlayerAtSubmit(conditions) && !snapshot.playerAvailable()) {
      return CommandResult.failed(ApiError.playerUnavailable());
    }
    ConditionSet resolved = resolvedAgainst(conditions, snapshot);
    if (!resolved.requiresClientInspection()
        && ConditionEvaluator.satisfied(resolved, snapshot, null, Set.of(), this.context())) {
      return CommandResult.ok(
          WaitResponses.satisfied(
              snapshot,
              0L,
              ConditionEvaluator.matchedIndexes(
                  resolved, snapshot, null, Set.of(), this.context()),
              include,
              this.localProfileService.latest()));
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

  private Optional<String> undeclaredEvent(ConditionSet conditions) {
    return conditions.conditions().stream()
        .filter(StateCondition.EventReceived.class::isInstance)
        .flatMap(condition -> ((StateCondition.EventReceived) condition).events().stream())
        .filter(
            name ->
                WireNamed.fromWireName(EventName.class, name) == null
                    && !this.declaredExtensionEvent.test(name))
        .findFirst();
  }

  public void evaluate(RuntimeSnapshot published, List<ToolkitEvent> events) {
    if (this.pending.isEmpty()) {
      return;
    }

    ConditionSet awaited = this.awaitedConditions();
    GuiSnapshot screen = this.inspectScreen(awaited);
    ConditionContext context = this.inspectors.read(awaited, this.context());
    long now = this.nanoTimeSource.getAsLong();
    Iterator<PendingWait> waits = this.pending.iterator();
    while (waits.hasNext()) {
      PendingWait wait = waits.next();
      events.forEach(wait::recordEvent);
      if (wait.include().contains(StateSection.INVENTORY)
          || wait.conditions().requiresInventory()) {
        this.captureSchedule.markInventoryRead();
      }
      ConditionContext waitContext = context.withChatMessages(wait.chatMessages());
      List<Integer> matchedIndexes = List.of();
      boolean satisfied;
      try {
        satisfied =
            ConditionEvaluator.satisfied(
                wait.conditions(), published, screen, wait.receivedEvents(), waitContext);
        if (satisfied) {
          matchedIndexes =
              ConditionEvaluator.matchedIndexes(
                  wait.conditions(), published, screen, wait.receivedEvents(), waitContext);
        }
      } catch (PatternTimeoutException e) {
        wait.fail(ApiError.invalidParams(e.getMessage()));
        waits.remove();
        continue;
      }
      if (satisfied) {
        wait.complete(published, matchedIndexes, this.localProfileService.latest(), now);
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

  public int cancel(String sessionId) {
    return this.failWaitsOf(sessionId, ApiError.policyDenied("wait.cancel ended the wait."));
  }

  public void sessionClosed(String sessionId) {
    this.failWaitsOf(
        sessionId, ApiError.policyDenied("The session closed before the condition matched."));
  }

  private int failWaitsOf(String sessionId, ApiError error) {
    int failed = 0;
    Iterator<PendingWait> waits = this.pending.iterator();
    while (waits.hasNext()) {
      PendingWait wait = waits.next();
      if (wait.sessionId().equals(sessionId)) {
        wait.fail(error);
        waits.remove();
        failed++;
      }
    }

    return failed;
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
        this.runtimeStateService.playerStillSince(),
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

  private ConditionSet awaitedConditions() {
    List<StateCondition> awaited = new ArrayList<>();
    for (PendingWait wait : this.pending) {
      awaited.addAll(wait.conditions().conditions());
    }

    return new ConditionSet(awaited, true);
  }

  private GuiSnapshot inspectScreen(ConditionSet awaited) {
    if (this.inspectors.screen() == null || !awaited.requiresScreenInspection()) {
      this.inspectedScreen = null;
      return null;
    }

    long screenStableSince = this.runtimeStateService.screenStableSince();
    if (this.inspectedScreen == null
        || this.inspectedScreenStableSince != screenStableSince
        || this.inspectionTick % SCREEN_INSPECTION_TICK_INTERVAL == 0) {
      this.inspectedScreen = this.inspectors.screen().inspect(this.screenQuery);
      this.inspectedScreenStableSince = screenStableSince;
    }
    this.inspectionTick++;

    return this.inspectedScreen;
  }
}
