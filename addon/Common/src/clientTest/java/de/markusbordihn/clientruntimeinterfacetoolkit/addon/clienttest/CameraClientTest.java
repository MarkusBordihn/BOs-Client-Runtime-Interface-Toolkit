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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraKeyframeCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureComparison;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CameraClientTest {

  @RegisterExtension static final GameClientExtension CLIENT = GameClientExtension.shared();

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final double HEIGHT_ABOVE_PLAYER = 12.0d;
  private static final double CLOSE_HEIGHT_ABOVE_PLAYER = 5.0d;
  private static final double STRAIGHT_DOWN_DEGREES = 90.0d;
  private static final double UNLOADED_COORDINATE = 1_000_000.5d;
  private static final double PATH_HALF_WIDTH = 6.0d;
  private static final long PATH_DURATION_TICKS = 40;
  private static final long LONG_PATH_DURATION_TICKS = 6_000;
  private static final Duration PATH_TIMEOUT = Duration.ofSeconds(30);
  private static final Duration PATH_POLL_INTERVAL = Duration.ofMillis(100);
  private static final int PIXEL_CHANGE_THRESHOLD = 24;
  private static final double DETACHED_VIEW_CHANGED_RATIO_MINIMUM = 0.25d;
  private static final double PLAYER_SHOWN_CHANGED_RATIO_MINIMUM = 0.5d;
  private static final int CENTER_REGION_DIVISOR = 12;

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(
        SCENARIO_TIMEOUT,
        Until.worldLoaded(true),
        Until.playerAvailable(true),
        Until.resourcesLoaded(),
        Until.noScreen());
  }

  private static Player player() {
    return CLIENT.state().playerGet().player().orElseThrow();
  }

  private static Parameters placementAt(double x, double y, double z) {
    return Parameters.of()
        .with("position", positionOf(x, y, z))
        .with("pitch", STRAIGHT_DOWN_DEGREES);
  }

  private static Parameters positionOf(double x, double y, double z) {
    return Parameters.of().with("x", x).with("y", y).with("z", z);
  }

  private static Parameters pathAbove(Position standing, long durationTicks) {
    double y = standing.y() + HEIGHT_ABOVE_PLAYER;
    return Parameters.of()
        .withObjects(
            "keyframes",
            List.of(
                Parameters.of()
                    .with("position", positionOf(standing.x() - PATH_HALF_WIDTH, y, standing.z())),
                Parameters.of()
                    .with("position", positionOf(standing.x() + PATH_HALF_WIDTH, y, standing.z()))))
        .with("lookAt", positionOf(standing.x(), standing.y(), standing.z()))
        .with("durationTicks", durationTicks);
  }

  private static CompareOptions centerOf(CaptureImage image) {
    int width = Math.toIntExact(image.width() / CENTER_REGION_DIVISOR);
    int height = Math.toIntExact(image.height() / CENTER_REGION_DIVISOR);
    return CompareOptions.DEFAULT
        .withRegion(
            Math.toIntExact((image.width() - width) / 2),
            Math.toIntExact((image.height() - height) / 2),
            width,
            height)
        .withTolerance(PIXEL_CHANGE_THRESHOLD);
  }

  private static double yawDifference(double fromDegrees, double toDegrees) {
    return ((toDegrees - fromDegrees) % 360.0d + 540.0d) % 360.0d - 180.0d;
  }

  private static JsonValue awaitPathState(String expectedState) throws InterruptedException {
    long deadline = System.nanoTime() + PATH_TIMEOUT.toNanos();
    JsonValue state;
    do {
      state = CLIENT.run(CameraStateCommandHandler.COMMAND);
      if (expectedState.equals(state.get("path").string("state"))) {
        return state;
      }

      Thread.sleep(PATH_POLL_INTERVAL.toMillis());
    } while (System.nanoTime() < deadline);

    return Assertions.fail("The path did not reach " + expectedState + ": " + state);
  }

  @AfterEach
  void releaseTheView() {
    if (ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    }
  }

  @Test
  @DisplayName("A detached view shows another picture and leaves the player where it was")
  void aDetachedViewShowsAnotherPicture() {
    assumeInputScenario();
    Player before = player();
    Position standing = before.position();
    String playerView = CLIENT.retainFrame();

    JsonValue detached =
        CLIENT.run(
            CameraDetachCommandHandler.COMMAND,
            placementAt(standing.x(), standing.y() + HEIGHT_ABOVE_PLAYER, standing.z()));
    CaptureComparison detachedView =
        CLIENT
            .compare(playerView, CompareOptions.DEFAULT.withTolerance(PIXEL_CHANGE_THRESHOLD))
            .comparison();
    JsonValue state = CLIENT.run(CameraStateCommandHandler.COMMAND);
    Player during = player();

    Assertions.assertTrue(detached.flag("detached"), detached.toString());
    Assertions.assertTrue(state.flag("detached"), state.toString());
    Assertions.assertEquals(
        standing.y() + HEIGHT_ABOVE_PLAYER,
        state.get("position").number("y"),
        1.0e-6,
        state.toString());
    Assertions.assertTrue(
        detachedView.changedRatio() >= DETACHED_VIEW_CHANGED_RATIO_MINIMUM,
        "The detached view still shows the player's picture: " + detachedView);
    Assertions.assertEquals(before.position(), during.position());
    Assertions.assertEquals(before.rotation(), during.rotation());
  }

  @Test
  @DisplayName("showPlayer draws the player into a detached view")
  void showPlayerDrawsThePlayer() {
    assumeInputScenario();
    Position standing = player().position();
    Parameters abovePlayer =
        placementAt(standing.x(), standing.y() + CLOSE_HEIGHT_ABOVE_PLAYER, standing.z());

    JsonValue hidden = CLIENT.run(CameraDetachCommandHandler.COMMAND, abovePlayer);
    Screenshot hiddenScreenshot = CLIENT.screenshot();
    CLIENT.saveScreenshot("player-hidden", hiddenScreenshot);
    String hiddenView = CLIENT.retainFrame();
    JsonValue shown =
        CLIENT.run(CameraDetachCommandHandler.COMMAND, abovePlayer.with("showPlayer", true));
    CLIENT.saveScreenshot("player-shown", CLIENT.screenshot());
    CaptureComparison belowTheView =
        CLIENT.compare(hiddenView, centerOf(hiddenScreenshot.image())).comparison();

    Assertions.assertFalse(hidden.flag("showPlayer"), hidden.toString());
    Assertions.assertTrue(shown.flag("showPlayer"), shown.toString());
    Assertions.assertTrue(
        belowTheView.changedRatio() >= PLAYER_SHOWN_CHANGED_RATIO_MINIMUM,
        "The player is not drawn below the view: " + belowTheView);
  }

  @Test
  @DisplayName("Release returns the view once and the state follows")
  void releaseReturnsTheViewOnce() {
    assumeInputScenario();
    Position standing = player().position();
    CLIENT.run(
        CameraDetachCommandHandler.COMMAND,
        placementAt(standing.x(), standing.y() + HEIGHT_ABOVE_PLAYER, standing.z()));

    JsonValue firstRelease = CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    JsonValue secondRelease = CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    JsonValue state = CLIENT.run(CameraStateCommandHandler.COMMAND);

    Assertions.assertTrue(firstRelease.flag("released"), firstRelease.toString());
    Assertions.assertFalse(secondRelease.flag("released"), secondRelease.toString());
    Assertions.assertFalse(state.flag("detached"), state.toString());
    Assertions.assertTrue(state.find("position").isEmpty(), state.toString());
  }

  @Test
  @DisplayName("A position outside the loaded chunks is refused")
  void aPositionOutsideTheLoadedChunksIsRefused() {
    assumeInputScenario();
    Parameters farAway = placementAt(UNLOADED_COORDINATE, 80.0d, UNLOADED_COORDINATE);

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class,
            () -> CLIENT.run(CameraDetachCommandHandler.COMMAND, farAway));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
    Assertions.assertFalse(
        CLIENT.run(CameraStateCommandHandler.COMMAND).flag("detached"), refused.getMessage());
  }

  @Test
  @DisplayName("A path moves the view, completes and keeps its last picture")
  void aPathMovesTheViewAndCompletes() throws InterruptedException {
    assumeInputScenario();
    Player before = player();

    JsonValue started =
        CLIENT.run(
            CameraPlayCommandHandler.COMMAND, pathAbove(before.position(), PATH_DURATION_TICKS));
    byte[] startView = CLIENT.screenshot().imageBytes();
    JsonValue completed = awaitPathState("completed");
    byte[] endView = CLIENT.screenshot().imageBytes();
    Player during = player();

    Assertions.assertEquals("path", started.string("mode"), started.toString());
    Assertions.assertEquals("running", started.get("path").string("state"), started.toString());
    Assertions.assertEquals(
        PATH_DURATION_TICKS, completed.get("path").integer("elapsedTicks"), completed.toString());
    Assertions.assertTrue(completed.flag("detached"), completed.toString());
    Assertions.assertEquals(
        before.position().x() + PATH_HALF_WIDTH,
        completed.get("position").number("x"),
        1.0e-6,
        completed.toString());
    Assertions.assertFalse(
        Arrays.equals(startView, endView), "The path ended on the picture it started with.");
    Assertions.assertEquals(before.position(), during.position());
  }

  @Test
  @DisplayName("Release cancels a running path and the state keeps the reason")
  void releaseCancelsARunningPath() throws InterruptedException {
    assumeInputScenario();
    CLIENT.run(
        CameraPlayCommandHandler.COMMAND, pathAbove(player().position(), LONG_PATH_DURATION_TICKS));

    CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    JsonValue state = awaitPathState("cancelled");

    Assertions.assertFalse(state.flag("detached"), state.toString());
    Assertions.assertTrue(state.get("path").find("detail").isPresent(), state.toString());
  }

  @Test
  @DisplayName("A captured keyframe is the player's eye position and plays back as it is")
  void aCapturedKeyframeIsThePlayersEyes() {
    assumeInputScenario();
    Position standing = player().position();

    JsonValue keyframe = CLIENT.run(CameraKeyframeCaptureCommandHandler.COMMAND);
    JsonValue position = keyframe.get("position");
    Parameters captured =
        Parameters.of()
            .with(
                "position",
                positionOf(position.number("x"), position.number("y"), position.number("z")))
            .with("yaw", keyframe.number("yaw"))
            .with("pitch", keyframe.number("pitch"));
    JsonValue started =
        CLIENT.run(
            CameraPlayCommandHandler.COMMAND,
            Parameters.of()
                .withObjects("keyframes", List.of(captured, captured))
                .with("durationTicks", PATH_DURATION_TICKS));

    Assertions.assertEquals(standing.x(), position.number("x"), 1.0e-6, keyframe.toString());
    Assertions.assertEquals(standing.z(), position.number("z"), 1.0e-6, keyframe.toString());
    Assertions.assertTrue(position.number("y") > standing.y(), keyframe.toString());
    Assertions.assertEquals(
        0.0d,
        yawDifference(keyframe.number("yaw"), started.number("yaw")),
        1.0e-3,
        started.toString());
  }
}
