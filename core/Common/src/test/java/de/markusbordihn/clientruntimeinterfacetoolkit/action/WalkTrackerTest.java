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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyBindingResolution;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.ObstacleAhead;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerFooting;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerView;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.WalkOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WalkTrackerTest {

  private static final double BLOCKS_PER_TICK = 0.216d;
  private static final PositionSnapshot EAST = new PositionSnapshot(6.0d, 64.0d, 0.0d);
  private static final PositionSnapshot SOUTH_EAST = new PositionSnapshot(6.0d, 64.0d, 6.0d);

  private final CameraTrackTracker cameraTracks = new CameraTrackTracker();
  private final WalkTracker walks = new WalkTracker(this.cameraTracks);
  private final FlatWorld world = new FlatWorld();
  private final CompletableFuture<WalkOutcome> finished = new CompletableFuture<>();

  private WalkOutcome walk(int timeoutTicks, PositionSnapshot... points) {
    PlayerWalkAction action =
        new PlayerWalkAction(List.of(points), 0.5d, false, false, true, timeoutTicks);
    this.walks.start(new PendingAction("a1", "s1", action, 0L, new CompletableFuture<>()), action);
    for (int tick = 0; tick < 1000 && !this.finished.isDone(); tick++) {
      this.cameraTracks.advance();
      this.walks.advance(
          this.world, this.world::deliver, (pending, outcome) -> this.finished.complete(outcome));
      this.world.movePlayer();
      this.cameraTracks.frame(0.5f, this.world, this.world::deliver);
    }

    return this.finished.join();
  }

  @Test
  @DisplayName("A walk reaches its points in order and releases every key")
  void aWalkReachesItsPointsInOrder() {
    WalkOutcome.Arrived arrival =
        Assertions.assertInstanceOf(
            WalkOutcome.Arrived.class, this.walk(600, EAST, SOUTH_EAST));

    Assertions.assertEquals(SOUTH_EAST.x(), arrival.position().x(), 0.5d);
    Assertions.assertEquals(SOUTH_EAST.z(), arrival.position().z(), 0.5d);
    Assertions.assertTrue(this.world.farthestEast > EAST.x() - 0.5d);
    Assertions.assertEquals(Set.of(), this.world.pressed);
  }

  @Test
  @DisplayName("A wall ends the walk with the point, the position and the block in front")
  void aWallEndsTheWalk() {
    this.world.wallEast = 3.0d;

    WalkOutcome.Failed failure =
        Assertions.assertInstanceOf(WalkOutcome.Failed.class, this.walk(600, EAST, SOUTH_EAST));

    Assertions.assertTrue(failure.reason().contains("point 1 of 2"), failure.reason());
    Assertions.assertTrue(failure.reason().contains("minecraft:stone"), failure.reason());
    Assertions.assertEquals(Set.of(), this.world.pressed);
  }

  @Test
  @DisplayName("A walk ends once its ticks are used up")
  void aWalkEndsOnceItsTicksAreUsedUp() {
    WalkOutcome.Failed failure =
        Assertions.assertInstanceOf(WalkOutcome.Failed.class, this.walk(10, EAST));

    Assertions.assertTrue(failure.reason().contains("longer than 10 ticks"), failure.reason());
  }

  @Test
  @DisplayName("A pillar blocking one side makes the walk step sideways around it")
  void aPillarOnOneSideIsPassedSideways() {
    this.world.pillarWest = 3.0d;
    this.world.z = 0.2d;
    PositionSnapshot behindThePillar = new PositionSnapshot(6.0d, 64.0d, 0.2d);

    WalkOutcome.Arrived arrival =
        Assertions.assertInstanceOf(WalkOutcome.Arrived.class, this.walk(600, behindThePillar));

    Assertions.assertEquals(behindThePillar.x(), arrival.position().x(), 0.5d);
    Assertions.assertEquals(Set.of(), this.world.pressed);
  }

  @Test
  @DisplayName("A walk holds jump while the player is in water")
  void aWalkHoldsJumpInWater() {
    this.world.inWater = true;

    Assertions.assertInstanceOf(WalkOutcome.Arrived.class, this.walk(600, EAST));

    Assertions.assertTrue(this.world.jumpedInWater);
    Assertions.assertEquals(Set.of(), this.world.pressed);
  }

  private static final class FlatWorld implements InputGateway {

    private static final double HALF_WIDTH = 0.3d;
    private static final double SIDE_OFFSET = 0.29d;
    private static final double[] SCAN_DISTANCES = {0.4d, 0.8d};
    private static final String STONE_AHEAD = "minecraft:stone is in front at 3, 64, 0";

    private final Set<PlayerControl> pressed = EnumSet.noneOf(PlayerControl.class);
    private double x;
    private double z;
    private double yawDegrees;
    private double wallEast = Double.MAX_VALUE;
    private double pillarWest = Double.MAX_VALUE;
    private boolean againstPillar;
    private boolean inWater;
    private boolean jumpedInWater;
    private double farthestEast;

    private boolean insidePillar(double centerX, double centerZ) {
      return centerX + HALF_WIDTH > this.pillarWest
          && centerX - HALF_WIDTH < this.pillarWest + 1.0d
          && centerZ + HALF_WIDTH > 0.0d;
    }

    private boolean pillarAhead(double fromX, double fromZ, double headingX, double headingZ) {
      for (double distance : SCAN_DISTANCES) {
        double aheadX = fromX + headingX * distance;
        double aheadZ = fromZ + headingZ * distance;
        if (aheadX >= this.pillarWest && aheadX <= this.pillarWest + 1.0d && aheadZ >= 0.0d) {
          return true;
        }
      }

      return false;
    }

    private void movePlayer() {
      double yawRadians = Math.toRadians(this.yawDegrees);
      double forwardX = -Math.sin(yawRadians);
      double forwardZ = Math.cos(yawRadians);
      double moveX = 0.0d;
      double moveZ = 0.0d;
      if (this.pressed.contains(PlayerControl.FORWARD)) {
        moveX += forwardX;
        moveZ += forwardZ;
      }
      if (this.pressed.contains(PlayerControl.LEFT)) {
        moveX += forwardZ;
        moveZ -= forwardX;
      }
      if (this.pressed.contains(PlayerControl.RIGHT)) {
        moveX -= forwardZ;
        moveZ += forwardX;
      }
      if (this.inWater && this.pressed.contains(PlayerControl.JUMP)) {
        this.jumpedInWater = true;
      }

      double nextX = Math.min(this.wallEast, this.x + moveX * BLOCKS_PER_TICK);
      double nextZ = this.z + moveZ * BLOCKS_PER_TICK;
      this.againstPillar = this.insidePillar(nextX, nextZ);
      if (this.againstPillar) {
        nextX = this.x;
      }
      this.x = nextX;
      this.z = nextZ;
      this.farthestEast = Math.max(this.farthestEast, this.x);
    }

    @Override
    public InputEnvironment environment() {
      return InputEnvironment.UNAVAILABLE;
    }

    @Override
    public KeyBindingResolution resolveKeyBinding(String bindingName) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<PlayerView> playerView(float partialTick) {
      return Optional.of(
          new PlayerView(new PositionSnapshot(this.x, 65.62d, this.z), this.yawDegrees, 0.0d));
    }

    @Override
    public Optional<PlayerFooting> playerFooting() {
      return Optional.of(
          new PlayerFooting(
              new PositionSnapshot(this.x, 64.0d, this.z),
              true,
              this.x >= this.wallEast || this.againstPillar,
              this.inWater));
    }

    @Override
    public Optional<ObstacleAhead> obstacleTowards(PositionSnapshot point) {
      if (this.x >= this.wallEast) {
        return Optional.of(new ObstacleAhead(STONE_AHEAD, true, true));
      }

      double length = Math.hypot(point.x() - this.x, point.z() - this.z);
      double headingX = (point.x() - this.x) / length;
      double headingZ = (point.z() - this.z) / length;
      double leftX = headingZ * SIDE_OFFSET;
      double leftZ = -headingX * SIDE_OFFSET;
      boolean center = this.pillarAhead(this.x, this.z, headingX, headingZ);
      boolean leftSide = this.pillarAhead(this.x + leftX, this.z + leftZ, headingX, headingZ);
      boolean rightSide = this.pillarAhead(this.x - leftX, this.z - leftZ, headingX, headingZ);
      if (!center && !leftSide && !rightSide) {
        return Optional.empty();
      }

      return Optional.of(new ObstacleAhead(STONE_AHEAD, leftSide, rightSide));
    }

    @Override
    public void deliver(InputDelivery delivery) {
      if (delivery instanceof InputDelivery.TurnPlayer turn) {
        this.yawDegrees += turn.yawTurnUnits() * CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT;
      } else if (delivery instanceof InputDelivery.PlayerControlState control) {
        if (control.pressed()) {
          this.pressed.add(control.control());
        } else {
          this.pressed.remove(control.control());
        }
      }
    }
  }
}
