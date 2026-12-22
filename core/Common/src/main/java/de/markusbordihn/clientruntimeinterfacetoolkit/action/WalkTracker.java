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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.ObstacleAhead;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerFooting;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerView;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.WalkOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class WalkTracker {

  static final int STUCK_TICKS = 20;

  private static final double MINIMUM_PROGRESS = 0.05d;
  private static final double MAXIMUM_HEIGHT_DIFFERENCE = 1.5d;
  private static final double MAXIMUM_HEADING_ERROR_DEGREES = 15.0d;
  private static final double SPRINT_END_DISTANCE = 2.0d;
  private static final double STANDING_EYE_HEIGHT = 1.62d;
  private static final int VIEW_SMOOTHING_TICKS = 2;

  private final CameraTrackTracker cameraTracks;
  private WalkInProgress walk;

  public WalkTracker(CameraTrackTracker cameraTracks) {
    this.cameraTracks = cameraTracks;
  }

  private static double horizontalDistance(PositionSnapshot from, PositionSnapshot to) {
    return Math.hypot(to.x() - from.x(), to.z() - from.z());
  }

  private static double distance(PositionSnapshot from, PositionSnapshot to) {
    return Math.hypot(horizontalDistance(from, to), to.y() - from.y());
  }

  private static String describe(PositionSnapshot position) {
    return String.format(
        Locale.ROOT, "%.2f %.2f %.2f", position.x(), position.y(), position.z());
  }

  public void start(PendingAction pending, PlayerWalkAction action) {
    this.walk = new WalkInProgress(pending, action);
    this.lookAlongLeg();
  }

  public void advance(
      InputGateway gateway,
      Consumer<InputDelivery> deliver,
      BiConsumer<PendingAction, WalkOutcome> finished) {
    if (this.walk == null) {
      return;
    }

    Optional<PlayerFooting> footing = gateway.playerFooting();
    Optional<PlayerView> view = gateway.playerView(1.0f);
    if (footing.isEmpty() || view.isEmpty()) {
      this.finish(new WalkOutcome.Failed("The player left the world."), deliver, finished);
      return;
    }

    PositionSnapshot feet = footing.get().feet();
    if (gateway.environment().screenOpen()) {
      this.finish(this.failure("a screen opened", feet), deliver, finished);
      return;
    }

    while (this.walk.reaches(feet)) {
      if (this.walk.onLastLeg()) {
        this.finish(new WalkOutcome.Arrived(feet, this.walk.elapsedTicks), deliver, finished);
        return;
      }

      this.walk.startNextLeg();
      this.lookAlongLeg();
    }

    this.walk.elapsedTicks++;
    if (this.walk.elapsedTicks > this.walk.action.timeoutTicks()) {
      this.finish(
          this.failure("it took longer than " + this.walk.action.timeoutTicks() + " ticks", feet),
          deliver,
          finished);
      return;
    }

    if (this.walk.stuckAfter(feet)) {
      String obstacle =
          gateway
              .obstacleTowards(this.walk.target())
              .map(ObstacleAhead::description)
              .orElse("nothing solid is in front");
      this.finish(
          this.failure(
              "the player came no closer for " + STUCK_TICKS + " ticks, " + obstacle, feet),
          deliver,
          finished);
      return;
    }

    this.steer(gateway, footing.get(), view.get(), deliver);
  }

  public void cancel(String reason, Consumer<InputDelivery> deliver) {
    this.finish(
        new WalkOutcome.Failed("The walk was cancelled, " + reason + "."),
        deliver,
        (pending, outcome) ->
            pending.fail(ApiError.policyDenied(((WalkOutcome.Failed) outcome).reason())));
  }

  public void cancelSession(String sessionId, Consumer<InputDelivery> deliver) {
    if (this.walk != null && this.walk.pending.sessionId().equals(sessionId)) {
      this.cancel("its session closed", deliver);
    }
  }

  private WalkOutcome failure(String cause, PositionSnapshot feet) {
    return new WalkOutcome.Failed(
        "The walk to point "
            + (this.walk.leg + 1)
            + " of "
            + this.walk.action.points().size()
            + " at "
            + describe(this.walk.target())
            + " ended at "
            + describe(feet)
            + ": "
            + cause
            + ".");
  }

  private void lookAlongLeg() {
    PositionSnapshot target = this.walk.target();
    this.cameraTracks.start(
        this.walk.pending.sessionId(),
        new CameraTrackAction(
            new PositionSnapshot(target.x(), target.y() + STANDING_EYE_HEIGHT, target.z()),
            null,
            VIEW_SMOOTHING_TICKS,
            0,
            false));
  }

  private void steer(
      InputGateway gateway,
      PlayerFooting footing,
      PlayerView view,
      Consumer<InputDelivery> deliver) {
    PlayerWalkAction action = this.walk.action;
    double headingErrorDegrees =
        Math.abs(
            CameraTurn.normalizedDegrees(
                CameraTurn.yawDegreesTowards(view.eyePosition(), this.walk.target())
                    - view.yawDegrees()));
    boolean forward = headingErrorDegrees <= MAXIMUM_HEADING_ERROR_DEGREES;
    boolean braking =
        this.walk.onLastLeg()
            && horizontalDistance(footing.feet(), this.walk.target()) < SPRINT_END_DISTANCE;
    this.walk.press(PlayerControl.FORWARD, forward, deliver);
    this.walk.press(PlayerControl.SPRINT, forward && action.sprint() && !braking, deliver);
    this.walk.press(PlayerControl.SNEAK, action.sneak(), deliver);
    this.walk.press(
        PlayerControl.JUMP,
        action.jump()
            && (footing.inWater()
                || (forward && footing.collidesHorizontally() && footing.onGround())),
        deliver);
    Optional<ObstacleAhead> corner = Optional.empty();
    if (forward && footing.collidesHorizontally()) {
      corner = gateway.obstacleTowards(this.walk.target());
    }
    boolean stepLeft = corner.filter(ObstacleAhead::onlyRightSideBlocked).isPresent();
    boolean stepRight = corner.filter(ObstacleAhead::onlyLeftSideBlocked).isPresent();
    this.walk.press(PlayerControl.LEFT, stepLeft, deliver);
    this.walk.press(PlayerControl.RIGHT, stepRight, deliver);
  }

  private void finish(
      WalkOutcome outcome,
      Consumer<InputDelivery> deliver,
      BiConsumer<PendingAction, WalkOutcome> finished) {
    if (this.walk == null) {
      return;
    }

    WalkInProgress ended = this.walk;
    this.walk = null;
    ended.releaseAll(deliver);
    this.cameraTracks.stop(ended.pending.sessionId());
    finished.accept(ended.pending, outcome);
  }

  private static final class WalkInProgress {

    private final PendingAction pending;
    private final PlayerWalkAction action;
    private final Set<PlayerControl> pressed = EnumSet.noneOf(PlayerControl.class);
    private int leg;
    private int elapsedTicks;
    private int ticksWithoutProgress;
    private double closestDistance = Double.MAX_VALUE;

    private WalkInProgress(PendingAction pending, PlayerWalkAction action) {
      this.pending = pending;
      this.action = action;
    }

    private PositionSnapshot target() {
      return this.action.points().get(this.leg);
    }

    private boolean onLastLeg() {
      return this.leg == this.action.points().size() - 1;
    }

    private void startNextLeg() {
      this.leg++;
      this.ticksWithoutProgress = 0;
      this.closestDistance = Double.MAX_VALUE;
    }

    private boolean reaches(PositionSnapshot feet) {
      return horizontalDistance(feet, this.target()) <= this.action.radius()
          && Math.abs(feet.y() - this.target().y()) <= MAXIMUM_HEIGHT_DIFFERENCE;
    }

    private boolean stuckAfter(PositionSnapshot feet) {
      double distance = distance(feet, this.target());
      if (distance < this.closestDistance - MINIMUM_PROGRESS) {
        this.closestDistance = distance;
        this.ticksWithoutProgress = 0;
        return false;
      }

      this.ticksWithoutProgress++;
      return this.ticksWithoutProgress >= STUCK_TICKS;
    }

    // With toggled sprint or sneak, KeyMapping.setDown flips the state, so only changes are sent.
    private void press(PlayerControl control, boolean down, Consumer<InputDelivery> deliver) {
      boolean changed = down ? this.pressed.add(control) : this.pressed.remove(control);
      if (changed) {
        deliver.accept(new InputDelivery.PlayerControlState(control, down));
      }
    }

    private void releaseAll(Consumer<InputDelivery> deliver) {
      for (PlayerControl control : Set.copyOf(this.pressed)) {
        this.press(control, false, deliver);
      }
    }
  }
}
