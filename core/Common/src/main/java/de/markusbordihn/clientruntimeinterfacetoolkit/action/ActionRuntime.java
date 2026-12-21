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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraAim;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyBindingResolution;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.WalkOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputRouter;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertionResponses;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

public final class ActionRuntime {

  public static final int MAX_ACTIONS_PER_TICK = 8;

  private static final String MOUSE_KEY_NAME_PREFIX = "mouse.";

  private final ActionQueue queue;
  private final ActionPolicy policy;
  private final HeldInputTracker heldInputs = new HeldInputTracker();
  private final CameraTurnTracker cameraTurns = new CameraTurnTracker();
  private final CameraTrackTracker cameraTracks = new CameraTrackTracker();
  private final WalkTracker walks = new WalkTracker(this.cameraTracks);
  private final VirtualCursor virtualCursor = new VirtualCursor();
  private final CursorGlideTracker cursorGlides = new CursorGlideTracker(this.virtualCursor);
  private final Set<String> closedSessions = ConcurrentHashMap.newKeySet();
  private final List<ExecutedAction> awaitingPublication = new ArrayList<>();
  private final AtomicLong actionCounter = new AtomicLong();
  private final LongSupplier nanoTimeSource;
  private final long deadlineNanos;
  private final InputGateway gateway;
  private final ScreenInspector screenInspector;
  private final GuiQuery targetQuery;
  private long toolkitTick;
  private ConnectionMode lastConnectionMode = ConnectionMode.MENU;

  public ActionRuntime(
      ToolkitConfig config,
      InputGateway gateway,
      ScreenInspector screenInspector,
      BooleanSupplier multiplayerControlConsented) {
    this(config, gateway, screenInspector, multiplayerControlConsented, System::nanoTime);
  }

  public ActionRuntime(
      ToolkitConfig config,
      InputGateway gateway,
      ScreenInspector screenInspector,
      BooleanSupplier multiplayerControlConsented,
      LongSupplier nanoTimeSource) {
    this.queue = new ActionQueue(config.actionQueueCapacity());
    this.policy = new ActionPolicy(multiplayerControlConsented);
    this.deadlineNanos = TimeUnit.MILLISECONDS.toNanos(config.actionDeadlineMillis());
    this.gateway = gateway;
    this.screenInspector = screenInspector;
    this.targetQuery = new GuiQuery(false, config.guiMaxDepth(), config.guiMaxWidgets());
    this.nanoTimeSource = nanoTimeSource;
  }

  private static String resolvedKeyName(KeyBindingResolution keyBinding) {
    if (keyBinding == null) {
      return null;
    }
    if (keyBinding.mouseButton() != null) {
      return MOUSE_KEY_NAME_PREFIX + keyBinding.mouseButton().wireName();
    }

    return KeyNames.nameOf(keyBinding.keyCode());
  }

  private static int waitTicks(ClientAction action, InputPlan plan) {
    int glideTicks = plan.glide() == null ? 0 : plan.glide().motion().durationTicks() - 1;
    if (action instanceof GuiAction guiAction) {
      return glideTicks + guiAction.waitTicks();
    }

    if (action instanceof CameraLookAction cameraLook) {
      return cameraLook.ticks() <= 1 ? 0 : cameraLook.ticks();
    }

    return glideTicks;
  }

  private static boolean takesOverFromWalk(ClientAction action) {
    return action instanceof PlayerWalkAction
        || action instanceof PlayerMoveAction
        || action instanceof CameraLookAction
        || action instanceof CameraTrackAction
        || action instanceof ReleaseAllAction;
  }

  private static boolean movesCursor(ClientAction action) {
    return action instanceof MouseMoveAction
        || action instanceof MouseButtonAction
        || action instanceof MouseScrollAction
        || action instanceof GuiAction;
  }

  private static String expectedScreen(ClientAction action) {
    if (action instanceof GuiClickAction guiClick) {
      return guiClick.expectedScreen();
    }

    return GuiClickAction.NO_EXPECTED_SCREEN;
  }

  private static Optional<ConditionOutcome> missedScreen(ClientAction action, GuiSnapshot gui) {
    if (!(action instanceof GuiAction guiAction)
        || guiAction.requiredScreen().isEmpty()
        || gui == null) {
      return Optional.empty();
    }

    StateCondition.ScreenIs requirement = new StateCondition.ScreenIs(guiAction.requiredScreen());
    if (requirement.matches(gui.screen())) {
      return Optional.empty();
    }

    return Optional.of(screenOutcome(requirement, gui.screen()));
  }

  private static ConditionOutcome screenOutcome(
      StateCondition.ScreenIs condition, ScreenSnapshot observed) {
    return new ConditionOutcome(
        WaitConditionField.SCREEN.wireName(),
        condition.id(),
        StateCondition.ScreenIs.describe(observed),
        false);
  }

  private static CommandResult result(ExecutedAction executed, RuntimeSnapshot published) {
    if (executed.missedScreen() != null) {
      return screenMissed(published, executed.missedScreen());
    }

    if (executed.expectedScreen().isEmpty()) {
      return CommandResult.ok(response(executed, published));
    }

    StateCondition.ScreenIs expectation = new StateCondition.ScreenIs(executed.expectedScreen());
    if (expectation.matches(published.screen())) {
      return CommandResult.ok(response(executed, published));
    }

    return screenMissed(published, screenOutcome(expectation, published.screen()));
  }

  private static CommandResult screenMissed(RuntimeSnapshot published, ConditionOutcome outcome) {
    return CommandResult.failed(
        AssertionResponses.failed(published.sequence(), true, List.of(outcome)));
  }

  private static JsonObject response(ExecutedAction executed, RuntimeSnapshot published) {
    if (executed.guiAction()) {
      return ActionResponses.guiAccepted(
          executed.actionId(),
          executed.executedAtTick(),
          published.sequence(),
          executed.target(),
          published.screen());
    }
    if (executed.resolvedKeyName() != null) {
      return ActionResponses.keyAccepted(
          executed.actionId(),
          executed.executedAtTick(),
          published.sequence(),
          executed.resolvedKeyName(),
          executed.keySharedWith());
    }
    if (executed.aim() != null) {
      return ActionResponses.cameraAccepted(
          executed.actionId(), executed.executedAtTick(), published.sequence(), executed.aim());
    }

    if (executed.arrival() != null) {
      return ActionResponses.walkAccepted(
          executed.actionId(),
          executed.executedAtTick(),
          published.sequence(),
          executed.arrival());
    }

    return ActionResponses.accepted(
        executed.actionId(), executed.executedAtTick(), published.sequence());
  }

  private static ClientAction withResolvedBinding(
      ClientAction action, KeyBindingResolution keyBinding) {
    if (keyBinding == null) {
      return action;
    }

    KeyInputAction keyInput = (KeyInputAction) action;
    if (keyBinding.mouseButton() != null) {
      return new MouseButtonAction(
          keyBinding.mouseButton(),
          mouseActionOf(keyInput.keyAction()),
          null,
          null,
          keyInput.holdTicks());
    }

    return keyInput.withKeyCode(keyBinding.keyCode());
  }

  private static MouseAction mouseActionOf(KeyAction keyAction) {
    return switch (keyAction) {
      case PRESS -> MouseAction.PRESS;
      case RELEASE -> MouseAction.RELEASE;
      case TAP -> MouseAction.CLICK;
    };
  }

  public CommandResult submit(CommandContext context, ClientAction action) {
    if (this.gateway == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(action.command() + ", no input gateway is installed"));
    }
    if (action instanceof GuiAction && this.screenInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(action.command() + ", no screen inspector is installed"));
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

    this.virtualCursor.beginTick();
    this.releaseClosedSessions();
    this.releaseOnConnectionModeChange(this.gateway.environment());
    this.heldInputs.releaseExpired(this.toolkitTick, this::deliver);
    this.cameraTurns.advance(this::deliver);
    this.cameraTracks.advance();
    this.walks.advance(this.gateway, this::deliver, this::completeWalk);
    this.cursorGlides.advance(this::deliver);
    for (PendingAction overdue : this.queue.removeOverdue(this.nanoTimeSource.getAsLong())) {
      overdue.fail(ApiError.timeout("The action was not executed before its deadline."));
    }
    for (PendingAction pending : this.queue.select(MAX_ACTIONS_PER_TICK)) {
      this.execute(pending);
    }
  }

  public void renderFrame(float partialTick) {
    if (this.gateway == null) {
      return;
    }

    this.cameraTurns.frame(partialTick, this::deliver);
    this.cameraTracks.frame(partialTick, this.gateway, this::deliver);
  }

  public boolean awaitsPublication() {
    return !this.awaitingPublication.isEmpty();
  }

  public int queueDepth() {
    return this.queue.size();
  }

  public long rejectedCount() {
    return this.queue.rejectedCount();
  }

  public RuntimeSnapshot applyVirtualCursor(RuntimeSnapshot snapshot) {
    CursorSnapshot cursor = this.virtualCursor.position();
    if (cursor == null) {
      return snapshot;
    }

    return snapshot.withCursor(cursor);
  }

  public PointerFrame pointerFrame() {
    return this.virtualCursor.pointerFrame();
  }

  public void completePublished(RuntimeSnapshot published) {
    Iterator<ExecutedAction> executedActions = this.awaitingPublication.iterator();
    while (executedActions.hasNext()) {
      ExecutedAction executed = executedActions.next();
      if (executed.readyAtToolkitTick() > this.toolkitTick) {
        continue;
      }
      executed.future().complete(result(executed, published));
      executedActions.remove();
    }
  }

  public void sessionClosed(String sessionId) {
    this.closedSessions.add(sessionId);
    for (PendingAction pending : this.queue.removeSession(sessionId)) {
      pending.fail(ApiError.policyDenied("The session closed before the action ran."));
    }
  }

  public void stop() {
    if (this.gateway != null) {
      this.walks.cancel("the toolkit is stopping", this::deliver);
      this.heldInputs.releaseAll(this::deliver);
    }
    this.cameraTurns.cancelAll();
    this.cameraTracks.cancelAll();
    this.cursorGlides.cancelAll();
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

    KeyBindingResolution keyBinding = this.resolveKeyBinding(pending.action());
    ClientAction action = withResolvedBinding(pending.action(), keyBinding);
    GuiSnapshot gui = this.inspectedGui(action);
    Optional<ConditionOutcome> missedScreen = missedScreen(action, gui);
    if (missedScreen.isPresent()) {
      this.awaitingPublication.add(
          ExecutedAction.missed(pending, this.toolkitTick, missedScreen.get()));
      return;
    }

    if (movesCursor(action)) {
      this.cursorGlides.finish(this::deliver);
    }
    InputPlan plan =
        InputRouter.route(
            action,
            new InputContext(
                environment,
                this.virtualCursor.resolve(environment),
                this.heldInputs.heldKeys(),
                gui,
                this.virtualCursor.pressedScreenButton()));
    if (plan.isRefused()) {
      pending.fail(plan.refusal());
      return;
    }

    if (action instanceof CameraTrackAction cameraTrack
        && cameraTrack.entity() != null
        && this.gateway.entityEyePosition(cameraTrack.entity(), 1.0f).isEmpty()) {
      pending.fail(
          ApiError.invalidParams(
              "No entity " + cameraTrack.entity() + " is loaded near the player."));
      return;
    }

    if (takesOverFromWalk(action)) {
      this.walks.cancel(action.command() + " took over", this::deliver);
    }
    if (action instanceof PlayerWalkAction playerWalk) {
      this.cameraTurns.cancelSession(pending.sessionId());
      this.walks.start(pending, playerWalk);
      return;
    }

    if (action instanceof ReleaseAllAction) {
      this.heldInputs.releaseAll(this::deliver);
      this.cameraTurns.cancelAll();
      this.cameraTracks.cancelAll();
      this.cursorGlides.cancelAll();
      this.virtualCursor.reset();
    }
    if (action instanceof CameraLookAction) {
      this.cameraTracks.stop(pending.sessionId());
    }
    if (action instanceof CameraTrackAction cameraTrack) {
      this.cameraTurns.cancelSession(pending.sessionId());
      if (cameraTrack.stop()) {
        this.cameraTracks.stop(pending.sessionId());
      } else {
        this.cameraTracks.start(pending.sessionId(), cameraTrack);
      }
    }
    if (plan.cursor() != null) {
      this.virtualCursor.moveTo(plan.cursor());
    }
    plan.deliveries().forEach(this::deliver);
    if (action instanceof MouseButtonAction mouseButton
        && mouseButton.mouseAction() != MouseAction.PRESS) {
      this.heldInputs.forget(HeldInputKey.mouseButton(mouseButton.button()));
    }
    plan.holds().forEach(hold -> this.heldInputs.hold(pending.sessionId(), this.toolkitTick, hold));
    if (plan.turn() != null) {
      this.cameraTurns.schedule(pending.sessionId(), plan.turn());
    }
    if (plan.glide() != null) {
      this.cursorGlides.schedule(
          pending.sessionId(),
          this.virtualCursor.resolve(environment),
          plan.glide(),
          this::deliver);
    }
    this.awaitingPublication.add(
        new ExecutedAction(
            pending.actionId(),
            environment.gameTick(),
            this.toolkitTick + waitTicks(action, plan),
            action instanceof GuiAction,
            plan.target(),
            resolvedKeyName(keyBinding),
            keyBinding == null ? List.of() : keyBinding.sharedWith(),
            expectedScreen(action),
            null,
            plan.aim(),
            null,
            pending.future()));
  }

  private void completeWalk(PendingAction pending, WalkOutcome outcome) {
    if (outcome instanceof WalkOutcome.Arrived arrival) {
      this.awaitingPublication.add(
          ExecutedAction.arrived(
              pending, this.gateway.environment().gameTick(), this.toolkitTick, arrival));
    } else if (outcome instanceof WalkOutcome.Failed failed) {
      pending.fail(ApiError.assertionFailed(failed.reason(), null));
    }
  }

  private KeyBindingResolution resolveKeyBinding(ClientAction action) {
    if (!(action instanceof KeyInputAction keyInput) || keyInput.keySource() != KeySource.BINDING) {
      return null;
    }

    return this.gateway.resolveKeyBinding(keyInput.keyName());
  }

  private GuiSnapshot inspectedGui(ClientAction action) {
    if (!(action instanceof GuiAction) || this.screenInspector == null) {
      return null;
    }

    return this.screenInspector.inspect(this.targetQuery);
  }

  private void releaseClosedSessions() {
    if (this.closedSessions.isEmpty()) {
      return;
    }

    for (String sessionId : List.copyOf(this.closedSessions)) {
      this.closedSessions.remove(sessionId);
      this.walks.cancelSession(sessionId, this::deliver);
      this.heldInputs.releaseSession(sessionId, this::deliver);
      this.cameraTurns.cancelSession(sessionId);
      this.cameraTracks.stop(sessionId);
      this.cursorGlides.cancelSession(sessionId);
    }
  }

  private void releaseOnConnectionModeChange(InputEnvironment environment) {
    if (environment.connectionMode() == this.lastConnectionMode) {
      return;
    }

    this.lastConnectionMode = environment.connectionMode();
    this.walks.cancel("the world changed", this::deliver);
    this.heldInputs.releaseAll(this::deliver);
    this.cameraTurns.cancelAll();
    this.cameraTracks.cancelAll();
    this.cursorGlides.cancelAll();
    this.virtualCursor.reset();
  }

  private void deliver(InputDelivery delivery) {
    if (delivery instanceof InputDelivery.ScreenMouseButton screenMouseButton) {
      this.virtualCursor.trackScreenButton(screenMouseButton);
    } else if (delivery instanceof InputDelivery.ContainerSlotClick) {
      this.virtualCursor.pulseAtPosition();
    }
    this.gateway.deliver(delivery);
  }

  private void failPending(ApiError error) {
    for (PendingAction pending : this.queue.removeAll()) {
      pending.fail(error);
    }
    for (ExecutedAction executed : this.awaitingPublication) {
      executed.future().complete(CommandResult.failed(error));
    }
    this.awaitingPublication.clear();
  }

  private record ExecutedAction(
      String actionId,
      Long executedAtTick,
      long readyAtToolkitTick,
      boolean guiAction,
      GuiTarget target,
      String resolvedKeyName,
      List<String> keySharedWith,
      String expectedScreen,
      ConditionOutcome missedScreen,
      CameraAim aim,
      WalkOutcome.Arrived arrival,
      CompletableFuture<CommandResult> future) {

    static ExecutedAction arrived(
        PendingAction pending,
        Long gameTick,
        long toolkitTick,
        WalkOutcome.Arrived arrival) {
      return new ExecutedAction(
          pending.actionId(),
          gameTick,
          toolkitTick,
          false,
          null,
          null,
          List.of(),
          GuiClickAction.NO_EXPECTED_SCREEN,
          null,
          null,
          arrival,
          pending.future());
    }

    // Answered with the next publication like expectScreen, so both failures carry its sequence.
    static ExecutedAction missed(
        PendingAction pending, long toolkitTick, ConditionOutcome missedScreen) {
      return new ExecutedAction(
          pending.actionId(),
          null,
          toolkitTick,
          true,
          null,
          null,
          List.of(),
          GuiClickAction.NO_EXPECTED_SCREEN,
          missedScreen,
          null,
          null,
          pending.future());
    }
  }
}
