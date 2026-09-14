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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputRouter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public final class ActionRuntime {

  public static final int MAX_ACTIONS_PER_TICK = 8;

  private final ActionQueue queue;
  private final ActionPolicy policy;
  private final HeldInputTracker heldInputs = new HeldInputTracker();
  private final VirtualCursor virtualCursor = new VirtualCursor();
  private final Set<String> closedSessions = ConcurrentHashMap.newKeySet();
  private final List<ExecutedAction> awaitingPublication = new ArrayList<>();
  private final AtomicLong actionCounter = new AtomicLong();
  private final LongSupplier nanoTimeSource;
  private final long deadlineNanos;
  private final InputGateway gateway;
  private long toolkitTick;
  private ConnectionMode lastConnectionMode = ConnectionMode.MENU;

  public ActionRuntime(ToolkitConfig config, InputGateway gateway) {
    this(config, gateway, System::nanoTime);
  }

  public ActionRuntime(ToolkitConfig config, InputGateway gateway, LongSupplier nanoTimeSource) {
    this.queue = new ActionQueue(config.actionQueueCapacity());
    this.policy = new ActionPolicy(config.allowMultiplayerControl());
    this.deadlineNanos = TimeUnit.MILLISECONDS.toNanos(config.actionDeadlineMillis());
    this.gateway = gateway;
    this.nanoTimeSource = nanoTimeSource;
  }

  public CommandResult submit(CommandContext context, ClientAction action) {
    if (this.gateway == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(action.command() + ", no input gateway is installed"));
    }
    Optional<ApiError> refusal = this.policy.refusalFor(action, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }
    CompletableFuture<CommandResult> future = new CompletableFuture<>();
    PendingAction pending =
        new PendingAction(
            "a" + this.actionCounter.incrementAndGet(),
            context.session().id(),
            action,
            this.nanoTimeSource.getAsLong() + this.deadlineNanos,
            future);
    if (!this.queue.offer(pending)) {
      return CommandResult.failed(
          ApiError.queueFull("The action queue is full, retry once the queued actions ran."));
    }

    return CommandResult.deferred(future);
  }

  public void drain() {
    this.toolkitTick++;
    if (this.gateway == null) {
      this.failPending(ApiError.capabilityUnavailable("input, no input gateway is installed"));
      return;
    }
    this.releaseClosedSessions();
    this.releaseOnConnectionModeChange(this.gateway.environment());
    this.heldInputs.releaseExpired(this.toolkitTick, this.gateway::deliver);
    for (PendingAction overdue : this.queue.removeOverdue(this.nanoTimeSource.getAsLong())) {
      overdue.fail(ApiError.timeout("The action was not executed before its deadline."));
    }
    for (PendingAction pending : this.queue.select(MAX_ACTIONS_PER_TICK)) {
      this.execute(pending);
    }
  }

  public boolean awaitsPublication() {
    return !this.awaitingPublication.isEmpty();
  }

  public RuntimeSnapshot applyVirtualCursor(RuntimeSnapshot snapshot) {
    CursorSnapshot cursor = this.virtualCursor.position();
    if (cursor == null) {
      return snapshot;
    }

    return snapshot.withCursor(cursor);
  }

  public void completePublished(long sequence) {
    for (ExecutedAction executed : this.awaitingPublication) {
      executed
          .future()
          .complete(
              CommandResult.ok(
                  ActionResponses.accepted(
                      executed.actionId(), executed.executedAtTick(), sequence)));
    }
    this.awaitingPublication.clear();
  }

  public void sessionClosed(String sessionId) {
    this.closedSessions.add(sessionId);
    for (PendingAction pending : this.queue.removeSession(sessionId)) {
      pending.fail(ApiError.policyDenied("The session closed before the action ran."));
    }
  }

  public void stop() {
    if (this.gateway != null) {
      this.heldInputs.releaseAll(this.gateway::deliver);
    }
    this.virtualCursor.reset();
    this.failPending(ApiError.capabilityUnavailable("input, the toolkit is stopping"));
  }

  private void execute(PendingAction pending) {
    InputEnvironment environment = this.gateway.environment();
    Optional<ApiError> refusal = this.policy.refusalFor(pending.action(), environment);
    if (refusal.isPresent()) {
      pending.fail(refusal.get());
      return;
    }
    InputPlan plan =
        InputRouter.route(
            pending.action(),
            new InputContext(
                environment, this.virtualCursor.resolve(environment), this.heldInputs.heldKeys()));
    if (plan.isRefused()) {
      pending.fail(plan.refusal());
      return;
    }
    if (pending.action() instanceof ReleaseAllAction) {
      this.heldInputs.releaseAll(this.gateway::deliver);
      this.virtualCursor.reset();
    }
    plan.deliveries().forEach(this.gateway::deliver);
    plan.holds().forEach(hold -> this.heldInputs.hold(pending.sessionId(), this.toolkitTick, hold));
    if (plan.cursor() != null) {
      this.virtualCursor.moveTo(plan.cursor());
    }
    this.awaitingPublication.add(
        new ExecutedAction(pending.actionId(), environment.gameTick(), pending.future()));
  }

  private void releaseClosedSessions() {
    if (this.closedSessions.isEmpty()) {
      return;
    }

    for (String sessionId : List.copyOf(this.closedSessions)) {
      this.closedSessions.remove(sessionId);
      this.heldInputs.releaseSession(sessionId, this.gateway::deliver);
    }
  }

  private void releaseOnConnectionModeChange(InputEnvironment environment) {
    if (environment.connectionMode() == this.lastConnectionMode) {
      return;
    }
    this.lastConnectionMode = environment.connectionMode();
    this.heldInputs.releaseAll(this.gateway::deliver);
    this.virtualCursor.reset();
  }

  private void failPending(ApiError error) {
    for (PendingAction pending : this.queue.removeAll()) {
      pending.fail(error);
    }
  }

  private record ExecutedAction(
      String actionId, Long executedAtTick, CompletableFuture<CommandResult> future) {}
}
