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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineCancelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelinePauseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineResumeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.FileOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.TemporaryChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ControlApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.InputApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RenderApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class TimelineClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(CaptureProvidersClientTest::sharedConfiguration);

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration TIMELINE_TIMEOUT = Duration.ofSeconds(30);
  private static final Duration TIMELINE_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration PAUSE_DURATION = Duration.ofSeconds(1);
  private static final Set<String> FINAL_STATES = Set.of("completed", "cancelled", "failed");
  private static final String TIMELINE_FILE_NAME = "client-test";
  private static final String BROKEN_FILE_NAME = "client-test-broken";
  private static final String MISSING_FILE_NAME = "client-test-missing";
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String INVENTORY_KEY = "e";
  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String SCENE_OBJECTIVE_NAME = "scene_points";
  private static final double HEIGHT_ABOVE_PLAYER = 12.0d;
  private static final double PATH_HALF_WIDTH = 6.0d;
  private static final double CURSOR_TOLERANCE_PIXELS = 0.5d;
  private static final double RELATIVE_MOUSE_DELTA = 200.0d;
  private static final double YAW_TOLERANCE_DEGREES = 0.5d;
  private static final long PATH_DURATION_TICKS = 40;
  private static final long LONG_PATH_DURATION_TICKS = 6_000;
  private static final long ACTOR_WAIT_TICKS = 10;
  private static final long SETTLE_TICKS = 2;
  private static final long PAUSED_WAIT_TICKS = 40;
  private static final long SCREEN_TIMEOUT_MILLIS = 5_000;

  static void assumeInputScenario(GameClientExtension client) {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    client.await(
        SCENARIO_TIMEOUT,
        Until.worldLoaded(true),
        Until.playerAvailable(true),
        Until.resourcesLoaded(),
        Until.noScreen());
  }

  static Position standing(GameClientExtension client) {
    return client.state().playerGet().player().orElseThrow().position();
  }

  private static Parameters positionOf(double x, double y, double z) {
    return Parameters.of().with("x", x).with("y", y).with("z", z);
  }

  static Parameters pathAbove(Position standing, long durationTicks) {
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

  static Parameters command(String command) {
    return Parameters.of("command", command);
  }

  static Parameters command(String command, Parameters params) {
    return command(command).with("params", params);
  }

  static Parameters waitTicks(long ticks) {
    return Parameters.of().with("waitTicks", ticks);
  }

  private static Parameters waitUntil(Until condition) {
    return Parameters.of()
        .with("waitUntil", Parameters.of().withObjects("all", List.of(condition.condition())))
        .with("timeoutMillis", SCREEN_TIMEOUT_MILLIS);
  }

  private static Parameters mouseMove(MoveMode mode, double x, double y) {
    return command(
        InputApi.COMMAND_MOUSE_MOVE,
        Parameters.of("mode", mode.wireName()).with("x", x).with("y", y));
  }

  private static Parameters key(String keyName) {
    return command(InputApi.COMMAND_KEY, Parameters.of("key", keyName));
  }

  static Parameters track(String id, Parameters... entries) {
    return Parameters.of("id", id).withObjects("entries", List.of(entries));
  }

  static Parameters tracks(Parameters... tracks) {
    return Parameters.of().withObjects("tracks", List.of(tracks));
  }

  private static Parameters cameraAndActor(long pathDurationTicks) {
    return tracks(
        track(
            "camera",
            command(
                CameraPlayCommandHandler.COMMAND, pathAbove(standing(CLIENT), pathDurationTicks)),
            waitTicks(pathDurationTicks)),
        track(
            "actor",
            command(StateApi.COMMAND_PLAYER_GET).with("keepResult", true),
            waitTicks(ACTOR_WAIT_TICKS),
            command(StateApi.COMMAND_PLAYER_GET)));
  }

  private static Path timelineFile(String name) {
    return CLIENT
        .configDirectory()
        .resolve(Constants.MOD_ID)
        .resolve(ToolkitAddonExtension.TIMELINE_DIRECTORY_NAME)
        .resolve(name + ".json");
  }

  static JsonValue awaitTimelineState(GameClientExtension client, String expectedState)
      throws InterruptedException {
    long deadline = System.nanoTime() + TIMELINE_TIMEOUT.toNanos();
    JsonValue timeline;
    do {
      timeline = client.run(TimelineStateCommandHandler.COMMAND).get("timeline");
      String state = timeline.string("state");
      if (expectedState.equals(state)) {
        return timeline;
      }
      if (FINAL_STATES.contains(state)) {
        return Assertions.fail("The timeline ended " + state + ": " + timeline);
      }

      Thread.sleep(TIMELINE_POLL_INTERVAL.toMillis());
    } while (System.nanoTime() < deadline);

    return Assertions.fail("The timeline did not reach " + expectedState + ": " + timeline);
  }

  private static List<Long> entryTicksOf(JsonValue timeline, int trackIndex) {
    return timeline.list("tracks").get(trackIndex).list("entryTicks").stream()
        .map(JsonValue::asLong)
        .toList();
  }

  private static List<JsonValue> entryResultsOf(JsonValue timeline) {
    return timeline.list("tracks").get(0).list("entryResults");
  }

  private static void assertTracksRanSideBySide(JsonValue timeline) {
    List<Long> camera = entryTicksOf(timeline, 0);
    List<Long> actor = entryTicksOf(timeline, 1);

    Assertions.assertEquals(0L, camera.get(0), timeline.toString());
    Assertions.assertEquals(0L, actor.get(0), timeline.toString());
    Assertions.assertEquals(ACTOR_WAIT_TICKS, actor.get(2) - actor.get(1), timeline.toString());
    Assertions.assertTrue(
        timeline
            .list("tracks")
            .get(1)
            .list("entryResults")
            .get(0)
            .find("player")
            .isPresent(),
        timeline.toString());
    Assertions.assertTrue(
        timeline.integer("elapsedTicks") >= PATH_DURATION_TICKS, timeline.toString());
    Assertions.assertEquals(
        "completed",
        CLIENT.run(CameraStateCommandHandler.COMMAND).get("path").string("state"),
        timeline.toString());
  }

  private static void assertCursorAt(JsonValue screenState, double x, double y) {
    JsonValue cursor = screenState.get("cursor");
    Assertions.assertEquals(x, cursor.number("x"), CURSOR_TOLERANCE_PIXELS, screenState.toString());
    Assertions.assertEquals(y, cursor.number("y"), CURSOR_TOLERANCE_PIXELS, screenState.toString());
  }

  private static double yawOf(JsonValue playerState) {
    return playerState.get("player").get("rotation").number("yaw");
  }

  private static void assertRefused(Parameters timeline, String messagePart) {
    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class,
            () -> CLIENT.run(TimelineStartCommandHandler.COMMAND, timeline));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
    Assertions.assertTrue(refused.getMessage().contains(messagePart), refused.getMessage());
  }

  @AfterEach
  void stopTheTimeline() {
    if (ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      CLIENT.run(TimelineCancelCommandHandler.COMMAND);
      CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    }
  }

  @Test
  @DisplayName("A camera track and an actor track start on tick 0 and complete together")
  void tracksRunSideBySide() throws InterruptedException {
    assumeInputScenario(CLIENT);

    JsonValue started =
        CLIENT
            .run(
                TimelineStartCommandHandler.COMMAND,
                cameraAndActor(PATH_DURATION_TICKS).with("name", "side by side"))
            .get("timeline");
    JsonValue completed = awaitTimelineState(CLIENT, "completed");

    Assertions.assertEquals("running", started.string("state"), started.toString());
    Assertions.assertEquals("side by side", completed.string("name"), completed.toString());
    Assertions.assertTrue(completed.find("failure").isEmpty(), completed.toString());
    Assertions.assertEquals(100L, completed.integer("progressPercent"), completed.toString());
    assertTracksRanSideBySide(completed);
  }

  @Test
  @DisplayName("A timeline file in the timelines folder runs like inline tracks")
  void aTimelineFileRunsLikeInlineTracks() throws InterruptedException {
    assumeInputScenario(CLIENT);

    try (FileOverride ignored =
        CLIENT.overrideFile(
            timelineFile(TIMELINE_FILE_NAME), cameraAndActor(PATH_DURATION_TICKS).toJson())) {
      CLIENT.run(TimelineStartCommandHandler.COMMAND, Parameters.of("file", TIMELINE_FILE_NAME));
      JsonValue completed = awaitTimelineState(CLIENT, "completed");

      Assertions.assertEquals(TIMELINE_FILE_NAME, completed.string("name"), completed.toString());
      assertTracksRanSideBySide(completed);
    }
  }

  @Test
  @DisplayName("Cancel stops a long camera track and returns the view to the player")
  void cancelReturnsTheView() throws InterruptedException {
    assumeInputScenario(CLIENT);
    CLIENT.run(TimelineStartCommandHandler.COMMAND, cameraAndActor(LONG_PATH_DURATION_TICKS));
    awaitTimelineState(CLIENT, "running");
    Thread.sleep(TIMELINE_POLL_INTERVAL.toMillis() * 5);

    JsonValue cancelled = CLIENT.run(TimelineCancelCommandHandler.COMMAND);
    JsonValue camera = CLIENT.run(CameraStateCommandHandler.COMMAND);

    Assertions.assertTrue(cancelled.flag("cancelled"), cancelled.toString());
    Assertions.assertEquals(
        "cancelled", cancelled.get("timeline").string("state"), cancelled.toString());
    Assertions.assertFalse(camera.flag("detached"), camera.toString());
    Assertions.assertFalse(
        CLIENT.run(TimelineCancelCommandHandler.COMMAND).flag("cancelled"), cancelled.toString());
  }

  @Test
  @DisplayName("A mouse track opens the inventory, moves the cursor step by step and closes it")
  void mouseTrackMovesTheCursor() throws InterruptedException {
    assumeInputScenario(CLIENT);
    Window window = CLIENT.state().screenGet().window();
    double firstX = window.guiWidth() / 4.0d;
    double firstY = window.guiHeight() / 4.0d;
    double secondX = window.guiWidth() / 2.0d;
    double secondY = window.guiHeight() / 2.0d;

    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        tracks(
            track(
                "mouse",
                key(INVENTORY_KEY),
                waitUntil(Until.screen(INVENTORY_SCREEN_ID)),
                mouseMove(MoveMode.ABSOLUTE, firstX, firstY),
                waitTicks(SETTLE_TICKS),
                command(StateApi.COMMAND_SCREEN_GET).with("keepResult", true),
                mouseMove(MoveMode.ABSOLUTE, secondX, secondY),
                waitTicks(SETTLE_TICKS),
                command(StateApi.COMMAND_SCREEN_GET).with("keepResult", true),
                key(KeyNames.KEY_ESCAPE),
                waitUntil(Until.noScreen()))));
    JsonValue completed = awaitTimelineState(CLIENT, "completed");
    List<JsonValue> results = entryResultsOf(completed);

    assertCursorAt(results.get(4), firstX, firstY);
    assertCursorAt(results.get(7), secondX, secondY);
    Assertions.assertEquals(
        INVENTORY_SCREEN_ID, results.get(4).get("screen").string("id"), completed.toString());
    Assertions.assertFalse(CLIENT.state().screenGet().screen().open(), completed.toString());
  }

  @Test
  @DisplayName("A relative mouse move in a track turns the camera in the world")
  void relativeMouseTrackTurnsTheCamera() throws InterruptedException {
    assumeInputScenario(CLIENT);

    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        tracks(
            track(
                "look",
                command(StateApi.COMMAND_PLAYER_GET).with("keepResult", true),
                mouseMove(MoveMode.RELATIVE, RELATIVE_MOUSE_DELTA, 0.0d),
                waitTicks(SETTLE_TICKS),
                command(StateApi.COMMAND_PLAYER_GET).with("keepResult", true))));
    JsonValue completed = awaitTimelineState(CLIENT, "completed");
    List<JsonValue> results = entryResultsOf(completed);

    double turnedDegrees = Math.abs(yawOf(results.get(3)) - yawOf(results.get(0))) % 360.0d;
    Assertions.assertTrue(
        Math.min(turnedDegrees, 360.0d - turnedDegrees) > YAW_TOLERANCE_DEGREES,
        completed.toString());
  }

  @Test
  @DisplayName("A scene track switches the game mode and the scoreboard without slash commands")
  void sceneTrackSetsUpTheWorldWithoutSlashCommands() throws InterruptedException {
    assumeInputScenario(CLIENT);
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);

    try (TemporaryChange survival = CLIENT.setGameMode(GameMode.SURVIVAL);
        TemporaryChange objective =
            CLIENT.addScoreboardObjective(SCENE_OBJECTIVE_NAME, SCENE_OBJECTIVE_NAME)) {
      CLIENT.run(
          TimelineStartCommandHandler.COMMAND,
          tracks(
              track(
                  "scene",
                  command(
                      ControlApi.COMMAND_PLAYER_GAME_MODE,
                      Parameters.of("gameMode", GameMode.CREATIVE.wireName())),
                  command(
                      ControlApi.COMMAND_SCOREBOARD_DISPLAY,
                      Parameters.of("objective", SCENE_OBJECTIVE_NAME)),
                  command(
                      RenderApi.COMMAND_SETTINGS_SET,
                      Parameters.of().with("scoreboard", false)),
                  waitTicks(SETTLE_TICKS),
                  command(StateApi.COMMAND_PLAYER_GET).with("keepResult", true),
                  command(RenderApi.COMMAND_SETTINGS_GET).with("keepResult", true))));
      JsonValue completed = awaitTimelineState(CLIENT, "completed");
      List<JsonValue> results = entryResultsOf(completed);

      Assertions.assertEquals(
          GameMode.CREATIVE.wireName(),
          results.get(4).get("player").string("gameMode"),
          completed.toString());
      Assertions.assertFalse(
          results.get(5).get("settings").flag("scoreboard"), completed.toString());
    } finally {
      CLIENT.control().scoreboardDisplay();
      CLIENT.render().settingsReset(Parameters.of().withStrings("keys", List.of("scoreboard")));
    }
  }

  @Test
  @DisplayName("A paused timeline holds its clock and progress, resume lets it finish")
  void pauseHoldsTheTimeline() throws InterruptedException {
    assumeInputScenario(CLIENT);
    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        tracks(
            track(
                "actor",
                command(StateApi.COMMAND_PLAYER_GET),
                waitTicks(PAUSED_WAIT_TICKS),
                command(StateApi.COMMAND_PLAYER_GET))));

    JsonValue paused = CLIENT.run(TimelinePauseCommandHandler.COMMAND);
    Thread.sleep(PAUSE_DURATION.toMillis());
    JsonValue stillPaused = CLIENT.run(TimelineStateCommandHandler.COMMAND).get("timeline");
    JsonValue resumed = CLIENT.run(TimelineResumeCommandHandler.COMMAND);
    JsonValue completed = awaitTimelineState(CLIENT, "completed");

    Assertions.assertTrue(paused.flag("paused"), paused.toString());
    Assertions.assertEquals("paused", stillPaused.string("state"), stillPaused.toString());
    Assertions.assertEquals(
        paused.get("timeline").integer("elapsedTicks"),
        stillPaused.integer("elapsedTicks"),
        stillPaused.toString());
    Assertions.assertTrue(stillPaused.integer("progressPercent") < 100L, stillPaused.toString());
    Assertions.assertTrue(resumed.flag("resumed"), resumed.toString());
    Assertions.assertEquals(3L, completed.integer("completedEntries"), completed.toString());
    Assertions.assertEquals(100L, completed.integer("progressPercent"), completed.toString());
    Assertions.assertTrue(
        completed.integer("elapsedTicks") >= PAUSED_WAIT_TICKS, completed.toString());
  }

  @Test
  @DisplayName("Broken timelines are refused or fail alone and the session keeps working")
  void brokenTimelinesLeaveTheSessionWorking() throws InterruptedException {
    assumeInputScenario(CLIENT);

    try (FileOverride ignored =
        CLIENT.overrideFile(timelineFile(BROKEN_FILE_NAME), "{\"tracks\":[")) {
      assertRefused(Parameters.of("file", BROKEN_FILE_NAME), "is not valid JSON");
    }
    assertRefused(Parameters.of("file", MISSING_FILE_NAME), MISSING_FILE_NAME + ".json");
    assertRefused(
        tracks(track("nested", command(TimelineStartCommandHandler.COMMAND))),
        TimelineStartCommandHandler.COMMAND);

    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        tracks(
            track(
                "camera",
                command(CameraPlayCommandHandler.COMMAND, Parameters.of()),
                waitTicks(ACTOR_WAIT_TICKS))));
    JsonValue failed = awaitTimelineState(CLIENT, "failed");

    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        tracks(
            track(
                "camera",
                command(CameraPlayCommandHandler.COMMAND, Parameters.of())
                    .with("continueOnFailure", true),
                command(StateApi.COMMAND_PLAYER_GET).with("keepResult", true))));
    JsonValue completed = awaitTimelineState(CLIENT, "completed");
    JsonValue track = completed.list("tracks").get(0);

    Assertions.assertEquals(
        CameraPlayCommandHandler.COMMAND,
        failed.get("failure").string("command"),
        failed.toString());
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS.name(),
        failed.get("failure").string("code"),
        failed.toString());
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS.name(),
        track.list("entryErrors").get(0).string("code"),
        completed.toString());
    Assertions.assertTrue(
        track.list("entryResults").get(1).find("player").isPresent(), completed.toString());
  }
}
