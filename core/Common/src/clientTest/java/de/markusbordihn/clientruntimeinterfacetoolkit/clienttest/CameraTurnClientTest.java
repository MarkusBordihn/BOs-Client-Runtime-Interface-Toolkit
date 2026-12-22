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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CameraLookResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CameraTrackResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CameraTurnClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_MODE = "mode";
  private static final String PARAMETER_YAW = "yaw";
  private static final String PARAMETER_PITCH = "pitch";
  private static final String PARAMETER_TICKS = "ticks";
  private static final String PARAMETER_PATH = "path";
  private static final String PARAMETER_LOOK_AT_POINT = "lookAtPoint";
  private static final String PARAMETER_SMOOTHING_TICKS = "smoothingTicks";
  private static final String PARAMETER_STOP = "stop";
  private static final String PARAMETER_X = "x";
  private static final String PARAMETER_Y = "y";
  private static final String PARAMETER_Z = "z";
  private static final String PATH_NATURAL = "natural";
  private static final double NATURAL_TURN_DEGREES = 90.0d;
  private static final double SOUTH_YAW_DEGREES = 0.0d;
  private static final double TRACKED_POINT_DISTANCE = 8.0d;
  private static final long TRACK_SMOOTHING_TICKS = 4L;
  private static final double TRACK_TOLERANCE_DEGREES = 0.5d;

  // RotationSnapshot.normalizeYaw wraps at 180, a turn from -90 to +90 never reaches the wrap.
  private static final double BASE_YAW_DEGREES = -90.0d;
  private static final double BASE_PITCH_DEGREES = 0.0d;
  private static final double TURN_DEGREES = 180.0d;
  private static final int TURN_TICKS = 20;
  private static final double LANDING_TOLERANCE_DEGREES = 0.2d;
  private static final double INTERMEDIATE_MARGIN_DEGREES = 5.0d;
  private static final int INTERMEDIATE_SAMPLE_MINIMUM = 3;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SAMPLE_INTERVAL = Duration.ofMillis(80);

  private static Parameters absoluteLook(double yawDegrees, double pitchDegrees) {
    return Parameters.of(PARAMETER_MODE, MoveMode.ABSOLUTE.wireName())
        .with(PARAMETER_YAW, yawDegrees)
        .with(PARAMETER_PITCH, pitchDegrees);
  }

  private static Parameters relativeTurn(double yawDegrees, int ticks) {
    return Parameters.of(PARAMETER_MODE, MoveMode.RELATIVE.wireName())
        .with(PARAMETER_YAW, yawDegrees)
        .with(PARAMETER_TICKS, ticks);
  }

  private static double yawDegrees() {
    StatePlayerGetResult state = CLIENT.state().playerGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.player().orElseThrow().rotation().yaw();
  }

  private static void lookAtBaseAngle() {
    CLIENT.camera().look(absoluteLook(BASE_YAW_DEGREES, BASE_PITCH_DEGREES));
    CLIENT.await(
        OBSERVATION_TIMEOUT,
        Until.rotationWithin(BASE_YAW_DEGREES, BASE_PITCH_DEGREES, LANDING_TOLERANCE_DEGREES));
  }

  private static void turnHalfCircle() {
    CameraLookResult result = CLIENT.camera().look(relativeTurn(TURN_DEGREES, TURN_TICKS));
    Assertions.assertTrue(result.accepted(), result.toString());
  }

  private static List<Double> turnedDegreesWhile(double startYawDegrees, Runnable turn) {
    List<Double> turnedDegrees = Collections.synchronizedList(new ArrayList<>());
    AtomicBoolean turning = new AtomicBoolean(true);
    AtomicReference<Throwable> samplerFailure = new AtomicReference<>();
    Thread sampler =
        new Thread(
            () -> sample(startYawDegrees, turnedDegrees, turning, samplerFailure),
            "camera-turn-sampler");
    sampler.setDaemon(true);
    sampler.start();

    try {
      turn.run();
    } finally {
      turning.set(false);
      join(sampler);
    }

    if (samplerFailure.get() != null) {
      throw new IllegalStateException(
          "The camera could not be read while it turned.", samplerFailure.get());
    }

    turnedDegrees.add(yawDegrees() - startYawDegrees);

    return List.copyOf(turnedDegrees);
  }

  private static void sample(
      double startYawDegrees,
      List<Double> turnedDegrees,
      AtomicBoolean turning,
      AtomicReference<Throwable> failure) {
    try {
      while (turning.get()) {
        turnedDegrees.add(yawDegrees() - startYawDegrees);
        sleep(SAMPLE_INTERVAL);
      }
    } catch (RuntimeException | Error e) {
      failure.compareAndSet(null, e);
    }
  }

  private static long intermediateSampleCount(List<Double> turnedDegrees) {
    return turnedDegrees.stream()
        .filter(turned -> turned > INTERMEDIATE_MARGIN_DEGREES)
        .filter(turned -> turned < TURN_DEGREES - INTERMEDIATE_MARGIN_DEGREES)
        .distinct()
        .count();
  }

  private static void assertNeverTurnedBack(List<Double> turnedDegrees) {
    for (int sample = 1; sample < turnedDegrees.size(); sample++) {
      Assertions.assertTrue(
          turnedDegrees.get(sample) >= turnedDegrees.get(sample - 1),
          "The camera turned back between two samples of " + turnedDegrees);
    }
  }

  private static void awaitScenarioWorld() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static void join(Thread sampler) {
    try {
      sampler.join(OBSERVATION_TIMEOUT.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while watching the camera turn.", e);
    }
  }

  private static void sleep(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while watching the camera turn.", e);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A half turn over twenty ticks passes through its intermediate angles and lands")
  void halfTurnOverTwentyTicksPassesThroughItsIntermediateAngles() {
    awaitScenarioWorld();
    lookAtBaseAngle();

    double startYawDegrees = yawDegrees();
    List<Double> turnedDegrees =
        turnedDegreesWhile(startYawDegrees, CameraTurnClientTest::turnHalfCircle);

    assertNeverTurnedBack(turnedDegrees);

    long intermediateSamples = intermediateSampleCount(turnedDegrees);
    Assertions.assertTrue(
        intermediateSamples >= INTERMEDIATE_SAMPLE_MINIMUM,
        "The turn showed only "
            + intermediateSamples
            + " intermediate angles, so it happened in one tick, samples "
            + turnedDegrees);

    Assertions.assertEquals(
        TURN_DEGREES,
        turnedDegrees.get(turnedDegrees.size() - 1),
        LANDING_TOLERANCE_DEGREES,
        "The turn did not land on its target, samples " + turnedDegrees);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A natural turn lands exactly on its target")
  void naturalTurnLandsOnItsTarget() {
    awaitScenarioWorld();
    lookAtBaseAngle();

    double startYawDegrees = yawDegrees();
    CameraLookResult result =
        CLIENT
            .camera()
            .look(relativeTurn(NATURAL_TURN_DEGREES, TURN_TICKS).with(PARAMETER_PATH, PATH_NATURAL));

    Assertions.assertTrue(result.accepted(), result.toString());
    Assertions.assertEquals(
        NATURAL_TURN_DEGREES, yawDegrees() - startYawDegrees, LANDING_TOLERANCE_DEGREES);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A camera track turns the view onto a point until it is stopped")
  void cameraTrackTurnsTheViewOntoAPoint() {
    awaitScenarioWorld();
    Position eye =
        CLIENT.camera().look(absoluteLook(BASE_YAW_DEGREES, BASE_PITCH_DEGREES)).eye().orElseThrow();
    Parameters pointSouthOfTheEye =
        Parameters.of()
            .with(PARAMETER_X, eye.x())
            .with(PARAMETER_Y, eye.y())
            .with(PARAMETER_Z, eye.z() + TRACKED_POINT_DISTANCE);

    CameraTrackResult result =
        CLIENT
            .camera()
            .track(
                Parameters.of()
                    .with(PARAMETER_LOOK_AT_POINT, pointSouthOfTheEye)
                    .with(PARAMETER_SMOOTHING_TICKS, TRACK_SMOOTHING_TICKS));
    try {
      Assertions.assertTrue(result.accepted(), result.toString());
      CLIENT.await(
          OBSERVATION_TIMEOUT,
          Until.rotationWithin(SOUTH_YAW_DEGREES, BASE_PITCH_DEGREES, TRACK_TOLERANCE_DEGREES));
    } finally {
      CLIENT.camera().track(Parameters.of().with(PARAMETER_STOP, true));
    }
  }
}
