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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyBindingResolution;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerView;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraTrackTrackerTest {

  private static final double TOLERANCE = 1.0e-9d;
  private static final PositionSnapshot EYE = new PositionSnapshot(0.5d, 65.0d, 0.5d);
  private static final PositionSnapshot POINT_WEST = new PositionSnapshot(-9.5d, 65.0d, 0.5d);
  private static final UUID ENTITY = UUID.fromString("00000000-0000-0000-0000-000000000001");

  private final CameraTrackTracker tracker = new CameraTrackTracker();
  private final ViewGateway gateway = new ViewGateway();
  private final List<InputDelivery.TurnPlayer> delivered = new ArrayList<>();

  private void deliver(InputDelivery delivery) {
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, delivery);
    this.delivered.add(turn);
    this.gateway.yawDegrees +=
        turn.yawTurnUnits() * CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT;
  }

  @Test
  @DisplayName("Without smoothing the view locks onto the point in the first frame")
  void withoutSmoothingTheViewLocksOn() {
    this.tracker.start("s1", new CameraTrackAction(POINT_WEST, null, 0, 0, false));

    this.tracker.frame(0.5f, this.gateway, this::deliver);

    Assertions.assertEquals(90.0d, this.gateway.yawDegrees, TOLERANCE);
  }

  @Test
  @DisplayName("With smoothing the view approaches the point over several frames")
  void withSmoothingTheViewApproaches() {
    this.tracker.start("s1", new CameraTrackAction(POINT_WEST, null, 10, 0, false));

    this.tracker.frame(0.5f, this.gateway, this::deliver);
    double afterFirstFrame = this.gateway.yawDegrees;
    this.tracker.advance();
    this.tracker.frame(0.5f, this.gateway, this::deliver);

    Assertions.assertTrue(afterFirstFrame > 0.0d && afterFirstFrame < 90.0d);
    Assertions.assertTrue(this.gateway.yawDegrees > afterFirstFrame);
    Assertions.assertTrue(this.gateway.yawDegrees < 90.0d);
  }

  @Test
  @DisplayName("A track with a duration ends after its ticks")
  void aTrackWithADurationEnds() {
    this.tracker.start("s1", new CameraTrackAction(POINT_WEST, null, 0, 2, false));
    this.tracker.advance();
    this.tracker.advance();

    this.tracker.frame(0.5f, this.gateway, this::deliver);

    Assertions.assertEquals(List.of(), this.delivered);
  }

  @Test
  @DisplayName("A track ends once its entity is gone")
  void aTrackEndsOnceItsEntityIsGone() {
    this.tracker.start("s1", new CameraTrackAction(null, ENTITY, 0, 0, false));
    this.gateway.entityPosition = POINT_WEST;
    this.tracker.frame(0.5f, this.gateway, this::deliver);
    this.gateway.entityPosition = null;
    this.tracker.frame(0.6f, this.gateway, this::deliver);
    this.gateway.entityPosition = new PositionSnapshot(10.5d, 65.0d, 0.5d);
    this.tracker.frame(0.7f, this.gateway, this::deliver);

    Assertions.assertEquals(1, this.delivered.size());
  }

  @Test
  @DisplayName("A stopped track turns no further")
  void aStoppedTrackTurnsNoFurther() {
    this.tracker.start("s1", new CameraTrackAction(POINT_WEST, null, 0, 0, false));
    this.tracker.stop("s1");

    this.tracker.frame(0.5f, this.gateway, this::deliver);

    Assertions.assertEquals(List.of(), this.delivered);
  }

  private static final class ViewGateway implements InputGateway {

    private double yawDegrees;
    private PositionSnapshot entityPosition;

    @Override
    public InputEnvironment environment() {
      return InputEnvironment.UNAVAILABLE;
    }

    @Override
    public KeyBindingResolution resolveKeyBinding(String bindingName) {
      return KeyBindingResolution.of(0);
    }

    @Override
    public void deliver(InputDelivery delivery) {}

    @Override
    public Optional<PlayerView> playerView(float partialTick) {
      return Optional.of(new PlayerView(EYE, this.yawDegrees, 0.0d));
    }

    @Override
    public Optional<PositionSnapshot> entityEyePosition(UUID entity, float partialTick) {
      return Optional.ofNullable(this.entityPosition);
    }
  }
}
