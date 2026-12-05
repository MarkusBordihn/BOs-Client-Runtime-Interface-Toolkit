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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.TemporaryChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Weather;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@EnabledInScenario(ScenarioRequirement.INPUT)
class ScoreboardClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String OBJECTIVE_NAME = "showcase_points";
  private static final String OBJECTIVE_DISPLAY_NAME = "Showcase";
  private static final String TEAM_NAME = "showcase_red";
  private static final String TEAM_COLOR = "red";
  private static final String SCORE_ACTION_SET = "set";
  private static final int OWN_SCORE = 7;

  private static final double STRAIGHT_DOWN_PITCH_DEGREES = 90.0d;
  private static final double ROTATION_TOLERANCE_DEGREES = 0.5d;
  private static final int PIXEL_CHANGE_THRESHOLD = 24;
  private static final int STABLE_FRAME_COUNT = 3;

  private static final Set<ScreenArea> SIDEBAR_AREAS = EnumSet.of(ScreenArea.RIGHT);
  private static final Set<ScreenArea> STATUS_BAR_AREAS =
      EnumSet.of(ScreenArea.BOTTOM_LEFT, ScreenArea.BOTTOM, ScreenArea.BOTTOM_RIGHT);

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static void awaitScenarioWorldSetup() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);
  }

  private static Player player() {
    return CLIENT.state().playerGet().player().orElseThrow();
  }

  private static World world() {
    return CLIENT.state().worldGet().world().orElseThrow();
  }

  private static void awaitWorld(Predicate<World> matches, String expectation) {
    CLIENT.awaitValue(expectation, ScoreboardClientTest::world, matches, OBSERVATION_TIMEOUT);
  }

  private static String retainGroundFrame() {
    CLIENT.closeAllScreens();
    CLIENT.renderSettings(Parameters.of().with("hand", false).with("daylightCycle", false));
    CLIENT
        .camera()
        .look(
            Parameters.of("mode", MoveMode.ABSOLUTE.wireName())
                .with("yaw", 0.0d)
                .with("pitch", STRAIGHT_DOWN_PITCH_DEGREES));
    CLIENT.awaitValue(
        "the player looking straight down",
        ScoreboardClientTest::player,
        player ->
            Math.abs(player.rotation().pitch() - STRAIGHT_DOWN_PITCH_DEGREES)
                <= ROTATION_TOLERANCE_DEGREES,
        OBSERVATION_TIMEOUT);

    return retainSettledFrame();
  }

  private static String retainSettledFrame() {
    return CLIENT
        .compare(CLIENT.retainFrame(), settledComparison().withRetainedFrame(true))
        .comparison()
        .frameId()
        .orElseThrow();
  }

  private static CompareOptions settledComparison() {
    return CompareOptions.DEFAULT
        .withTolerance(PIXEL_CHANGE_THRESHOLD)
        .withAwaitStable(STABLE_FRAME_COUNT);
  }

  private static Set<ScreenArea> awaitChangeAgainst(String frameId) {
    return CLIENT.awaitValue(
        "a frame that differs from " + frameId,
        () -> CLIENT.changedAreas(frameId, settledComparison()),
        changedAreas -> !changedAreas.isEmpty(),
        OBSERVATION_TIMEOUT);
  }

  private static void assertChangedOnlyIn(Set<ScreenArea> expectedAreas, String frameId) {
    Set<ScreenArea> changedAreas = awaitChangeAgainst(frameId);
    Assertions.assertTrue(
        expectedAreas.containsAll(changedAreas),
        "Expected a change only in " + expectedAreas + ", got " + changedAreas);
  }

  private static void setOwnScore(int value) {
    CLIENT
        .control()
        .scoreboardScore(
            Parameters.of("action", SCORE_ACTION_SET)
                .with("objective", OBJECTIVE_NAME)
                .with("value", value));
  }

  @Test
  @DisplayName("The sidebar shows, colors a team member, survives a game mode switch and hides")
  void showsColorsAndHidesTheSidebar() {
    awaitScenarioWorldSetup();
    try (TemporaryChange clearWeather = CLIENT.setWeather(Weather.CLEAR)) {
      awaitWorld(world -> !world.raining(), "clear weather");
      String withoutSidebar = retainGroundFrame();

      try (TemporaryChange objective =
              CLIENT.addScoreboardObjective(OBJECTIVE_NAME, OBJECTIVE_DISPLAY_NAME);
          TemporaryChange sidebar = CLIENT.showScoreboard(OBJECTIVE_NAME);
          TemporaryChange team = CLIENT.addTeam(TEAM_NAME, TEAM_COLOR)) {
        setOwnScore(OWN_SCORE);
        assertChangedOnlyIn(SIDEBAR_AREAS, withoutSidebar);
        String withSidebar = retainSettledFrame();
        CLIENT.saveScreenshot("scoreboard sidebar");

        try (TemporaryChange membership = CLIENT.joinTeam(TEAM_NAME)) {
          assertChangedOnlyIn(SIDEBAR_AREAS, withSidebar);
          String asTeamMember = retainSettledFrame();
          CLIENT.saveScreenshot("scoreboard team member");

          try (TemporaryChange creative = CLIENT.setGameMode(GameMode.CREATIVE)) {
            assertChangedOnlyIn(STATUS_BAR_AREAS, asTeamMember);
            CLIENT.saveScreenshot("scoreboard creative");
          }

          CLIENT.renderSettings(Parameters.of().with("scoreboard", false));
          CLIENT.awaitValue(
              "the frame without the sidebar",
              () -> CLIENT.changedAreas(withoutSidebar, settledComparison()),
              Set::isEmpty,
              OBSERVATION_TIMEOUT);
          CLIENT.saveScreenshot("scoreboard hidden");
        }
      }
    }
  }

  @Test
  @DisplayName("control.world.weather starts and stops the rain on the client")
  void startsAndStopsTheRain() {
    awaitScenarioWorldSetup();
    try (TemporaryChange clearWeather = CLIENT.setWeather(Weather.CLEAR)) {
      awaitWorld(world -> !world.raining(), "clear weather");

      try (TemporaryChange rain = CLIENT.setWeather(Weather.RAIN)) {
        awaitWorld(World::raining, "rain");
        Assertions.assertFalse(world().thundering(), world().toString());
      }

      awaitWorld(world -> !world.raining(), "clear weather again");
    }
  }
}
