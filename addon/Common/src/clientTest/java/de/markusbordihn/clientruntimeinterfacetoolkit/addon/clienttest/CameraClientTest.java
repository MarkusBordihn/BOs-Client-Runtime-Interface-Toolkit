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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraCheckCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraKeyframeCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraMoveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraMoveDefaults;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.EntitySpawn;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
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
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CameraClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(CaptureProvidersClientTest::sharedConfiguration);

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
  private static final String FIXTURE_ENTITY = "minecraft:pig";
  private static final double FIXTURE_ENTITY_HALF_HEIGHT = 0.45d;
  private static final double FIXTURE_ENTITY_DISTANCE_BLOCKS = 4.0d;
  private static final double ABOVE_FIXTURE_ENTITY_BLOCKS = 3.0d;
  private static final double ROTATION_TOLERANCE_DEGREES = 1.0d;
  private static final int PILLAR_DISTANCE_BLOCKS = 3;
  private static final int SIGHT_DISTANCE_BLOCKS = 6;
  private static final String PILLAR_BLOCK = "minecraft:stone";
  private static final String PILLAR_MIDDLE_BLOCK = "minecraft:cobweb";
  private static final int CHECK_SAMPLES = 3;
  private static final String FOLLOW_TAG = "camera_client_test";
  private static final float FACING_WEST_DEGREES = 90.0f;
  private static final double BEHIND_HEAD_BLOCKS = 3.0d;
  private static final double FOLLOW_TOLERANCE_BLOCKS = 0.05d;
  private static final int WALL_DISTANCE_BLOCKS = 2;
  private static final double BEHIND_WALL_BLOCKS = 4.0d;
  private static final long EYE_HEIGHT_SETTLE_TICKS = 20;
  private static final double SAME_VIEW_CHANGED_RATIO_MAXIMUM = 0.05d;
  private static final double MOVE_TARGET_DISTANCE = 4.0d;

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
    return awaitState(
        "the path state " + expectedState,
        state -> expectedState.equals(state.get("path").string("state")));
  }

  private static JsonValue awaitState(String expected, Predicate<JsonValue> reached)
      throws InterruptedException {
    long deadline = System.nanoTime() + PATH_TIMEOUT.toNanos();
    JsonValue state;
    do {
      state = CLIENT.run(CameraStateCommandHandler.COMMAND);
      if (reached.test(state)) {
        return state;
      }

      Thread.sleep(PATH_POLL_INTERVAL.toMillis());
    } while (System.nanoTime() < deadline);

    return Assertions.fail("The camera did not reach " + expected + ": " + state);
  }

  private static Parameters keyframeAt(double x, double y, double z) {
    return Parameters.of().with("position", positionOf(x, y, z));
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
  @DisplayName("A view detached at the player's eyes stays at their height")
  void aViewAtThePlayersEyesStaysAtTheirHeight() {
    assumeInputScenario();
    Position standing = player().position();
    CLIENT.lookAtPoint(standing.x(), standing.y() - 1.0d, standing.z());
    JsonValue eyes = CLIENT.run(CameraKeyframeCaptureCommandHandler.COMMAND);
    JsonValue eyePosition = eyes.get("position");
    Screenshot playerScreenshot = CLIENT.screenshot();
    String playerView = CLIENT.retainFrame();

    CLIENT.run(
        CameraDetachCommandHandler.COMMAND,
        Parameters.of()
            .with(
                "position",
                positionOf(
                    eyePosition.number("x"), eyePosition.number("y"), eyePosition.number("z")))
            .with("yaw", eyes.number("yaw"))
            .with("pitch", eyes.number("pitch")));
    CLIENT.await(Until.ticksElapsed(EYE_HEIGHT_SETTLE_TICKS));
    CLIENT.saveScreenshot("detached-at-eyes", CLIENT.screenshot());
    CaptureComparison detachedView =
        CLIENT.compare(playerView, centerOf(playerScreenshot.image())).comparison();

    Assertions.assertTrue(
        detachedView.changedRatio() <= SAME_VIEW_CHANGED_RATIO_MAXIMUM,
        "The view left the player's eye height: " + detachedView);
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
  @DisplayName("A move orbits and rises around its target and lands on the pose it answered")
  void aMoveLandsOnItsAnsweredPose() throws InterruptedException {
    assumeInputScenario();
    Position standing = player().position();

    JsonValue started =
        CLIENT.run(
            CameraMoveCommandHandler.COMMAND,
            Parameters.of()
                .with(
                    "lookAt",
                    positionOf(standing.x(), standing.y(), standing.z() + MOVE_TARGET_DISTANCE))
                .withStrings("presets", List.of("orbit", "crane"))
                .with("durationTicks", PATH_DURATION_TICKS));
    JsonValue completed = awaitPathState("completed");
    JsonValue answeredEnd = started.get("to");

    Assertions.assertEquals("running", started.get("path").string("state"), started.toString());
    for (String axis : List.of("x", "y", "z")) {
      Assertions.assertEquals(
          answeredEnd.get("position").number(axis),
          completed.get("position").number(axis),
          1.0e-6,
          completed.toString());
    }
    Assertions.assertEquals(
        0.0d,
        yawDifference(answeredEnd.number("yaw"), completed.number("yaw")),
        ROTATION_TOLERANCE_DEGREES,
        completed.toString());
    Assertions.assertEquals(
        started.get("from").get("position").number("y") + CameraMoveDefaults.CRANE_RISE,
        answeredEnd.get("position").number("y"),
        1.0e-6,
        started.toString());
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
  @DisplayName("A view facing an entity turns to it and reports when the entity is gone")
  void aViewFacingAnEntityTurnsToIt() throws InterruptedException {
    assumeInputScenario();
    Position standing = player().position();
    UUID entity =
        CLIENT.spawnEntity(
            FIXTURE_ENTITY,
            standing.x() + FIXTURE_ENTITY_DISTANCE_BLOCKS,
            standing.y(),
            standing.z(),
            true);
    double expectedPitch =
        Math.toDegrees(
            Math.atan2(
                ABOVE_FIXTURE_ENTITY_BLOCKS - FIXTURE_ENTITY_HALF_HEIGHT,
                FIXTURE_ENTITY_DISTANCE_BLOCKS));

    JsonValue detached =
        CLIENT.run(
            CameraDetachCommandHandler.COMMAND,
            Parameters.of()
                .with(
                    "position",
                    positionOf(
                        standing.x(), standing.y() + ABOVE_FIXTURE_ENTITY_BLOCKS, standing.z()))
                .with(
                    "lookAt",
                    Parameters.of().with("entity", entity.toString()).with("anchor", "center")));
    CLIENT.saveScreenshot("facing-entity", CLIENT.screenshot());
    CLIENT.removeEntity(entity);
    JsonValue lost = awaitState("a lost target", state -> state.flag("targetLost"));

    Assertions.assertFalse(detached.flag("targetLost"), detached.toString());
    Assertions.assertEquals(
        0.0d,
        yawDifference(-90.0d, detached.number("yaw")),
        ROTATION_TOLERANCE_DEGREES,
        detached.toString());
    Assertions.assertEquals(
        expectedPitch, detached.number("pitch"), ROTATION_TOLERANCE_DEGREES, detached.toString());
    Assertions.assertEquals(
        detached.number("yaw"), lost.number("yaw"), ROTATION_TOLERANCE_DEGREES, lost.toString());
  }

  @Test
  @DisplayName("A tagged entity is followed from behind its head")
  void aTaggedEntityIsFollowedFromBehindItsHead() throws InterruptedException {
    assumeInputScenario();
    Position standing = player().position();
    double entityX = standing.x() + FIXTURE_ENTITY_DISTANCE_BLOCKS;
    UUID entity =
        CLIENT.spawnEntity(
            EntitySpawn.of(FIXTURE_ENTITY, entityX, standing.y(), standing.z())
                .withRotation(FACING_WEST_DEGREES, 0.0f)
                .withNbt("{Tags:[\"" + FOLLOW_TAG + "\"]}")
                .withNoAi(true));
    try {
      CLIENT.run(
          CameraDetachCommandHandler.COMMAND,
          Parameters.of()
              .with("mode", "follow")
              .with("tag", FOLLOW_TAG)
              .with("offset", positionOf(0.0d, 1.0d, -BEHIND_HEAD_BLOCKS))
              .with("offsetSpace", "head"));
      JsonValue behindTheHead =
          awaitState(
              "the view behind the entity's head",
              state ->
                  Math.abs(state.get("position").number("x") - (entityX + BEHIND_HEAD_BLOCKS))
                      < FOLLOW_TOLERANCE_BLOCKS);

      Assertions.assertEquals(
          standing.z(),
          behindTheHead.get("position").number("z"),
          FOLLOW_TOLERANCE_BLOCKS,
          behindTheHead.toString());
      Assertions.assertFalse(behindTheHead.flag("targetLost"), behindTheHead.toString());
    } finally {
      CLIENT.removeEntity(entity);
    }
  }

  @Test
  @DisplayName("avoidBlocks keeps a following view in front of a wall")
  void avoidBlocksKeepsAFollowingViewInFrontOfAWall() {
    assumeInputScenario();
    Position standing = player().position();
    int entityBlockX = (int) Math.floor(standing.x()) + (int) FIXTURE_ENTITY_DISTANCE_BLOCKS;
    int blockY = (int) Math.floor(standing.y());
    int blockZ = (int) Math.floor(standing.z());
    int wallZ = blockZ - WALL_DISTANCE_BLOCKS;
    TestArea wall =
        TestArea.between(entityBlockX - 1, blockY, wallZ, entityBlockX + 1, blockY + 3, wallZ);
    CLIENT.fill(wall, PILLAR_BLOCK);
    CLIENT.await(SCENARIO_TIMEOUT, Until.blockState(entityBlockX, blockY + 1, wallZ, PILLAR_BLOCK));
    UUID entity =
        CLIENT.spawnEntity(FIXTURE_ENTITY, entityBlockX + 0.5d, blockY, blockZ + 0.5d, true);
    try {
      JsonValue detached =
          CLIENT.run(
              CameraDetachCommandHandler.COMMAND,
              Parameters.of()
                  .with("mode", "follow")
                  .with("entity", entity.toString())
                  .with("offset", positionOf(0.0d, 0.5d, -BEHIND_WALL_BLOCKS))
                  .with("avoidBlocks", true));
      double eyeZ = detached.get("position").number("z");

      Assertions.assertTrue(eyeZ > wallZ + 1.0d, "The view went behind the wall: " + detached);
      Assertions.assertTrue(eyeZ < blockZ + 0.5d, "The view passed the entity: " + detached);
    } finally {
      CLIENT.removeEntity(entity);
      CLIENT.fill(wall, "minecraft:air");
    }
  }

  @Test
  @DisplayName("Check reports the pillar blocks between a path and its target")
  void checkReportsThePillarBlocks() {
    assumeInputScenario();
    Position standing = player().position();
    int blockX = (int) Math.floor(standing.x());
    int blockY = (int) Math.floor(standing.y());
    int blockZ = (int) Math.floor(standing.z());
    int pillarX = blockX + PILLAR_DISTANCE_BLOCKS;
    CLIENT.fill(
        TestArea.between(pillarX, blockY, blockZ, pillarX, blockY + 2, blockZ), PILLAR_BLOCK);
    CLIENT.setBlock(pillarX, blockY + 1, blockZ, PILLAR_MIDDLE_BLOCK);
    CLIENT.await(
        SCENARIO_TIMEOUT,
        Until.blockState(pillarX, blockY + 2, blockZ, PILLAR_BLOCK),
        Until.blockState(pillarX, blockY + 1, blockZ, PILLAR_MIDDLE_BLOCK));
    double centerX = blockX + 0.5d;
    double centerZ = blockZ + 0.5d;

    JsonValue check =
        CLIENT.run(
            CameraCheckCommandHandler.COMMAND,
            Parameters.of()
                .withObjects(
                    "keyframes",
                    List.of(
                        keyframeAt(centerX, blockY + 0.5d, centerZ),
                        keyframeAt(centerX, blockY + 2.5d, centerZ)))
                .with(
                    "lookAt",
                    positionOf(centerX + SIGHT_DISTANCE_BLOCKS, blockY + 1.5d, centerZ))
                .with("durationTicks", PATH_DURATION_TICKS)
                .with("samples", CHECK_SAMPLES));
    List<JsonValue> pillarBlocks =
        check.list("samples").stream()
            .flatMap(sample -> sample.list("blocks").stream())
            .filter(block -> block.integer("x") == pillarX && block.integer("z") == blockZ)
            .toList();

    Assertions.assertEquals(CHECK_SAMPLES, check.integer("blockedSamples"), check.toString());
    Assertions.assertEquals(CHECK_SAMPLES, check.list("samples").size(), check.toString());
    Assertions.assertEquals(
        Set.of((long) blockY, (long) blockY + 1, (long) blockY + 2),
        pillarBlocks.stream().map(block -> block.integer("y")).collect(Collectors.toSet()),
        check.toString());
    Assertions.assertTrue(
        pillarBlocks.stream()
            .anyMatch(
                block ->
                    block.integer("y") == blockY + 1
                        && PILLAR_MIDDLE_BLOCK.equals(block.string("block"))),
        check.toString());
    Assertions.assertFalse(
        CLIENT.run(CameraStateCommandHandler.COMMAND).flag("detached"), check.toString());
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
