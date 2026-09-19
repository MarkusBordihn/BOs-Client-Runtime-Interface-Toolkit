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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CameraLookResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateTargetGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateWorldGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Target;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class WorldStateClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String OVERWORLD_DIMENSION = "minecraft:overworld";
  private static final double DOWNWARD_PITCH_DEGREES = 90.0d;
  private static final double UPWARD_PITCH_DEGREES = -90.0d;
  private static final double MAXIMUM_REACH_BLOCKS = 6.0d;
  private static final double ANIMAL_BEFORE_GROUND_PITCH_DEGREES = 20.0d;
  private static final String ANIMAL_ENTITY_ID = "minecraft:cow";
  private static final String ANIMAL_TAG = "clientruntimetargetanimal";
  private static final String SUMMON_ANIMAL_COMMAND =
      "summon " + ANIMAL_ENTITY_ID + " ~ ~ ~2 {NoAI:1b,Tags:[\"" + ANIMAL_TAG + "\"]}";
  private static final String KILL_ANIMAL_COMMAND = "kill @e[tag=" + ANIMAL_TAG + "]";
  private static final long NIGHT_DAY_TIME = 13000L;
  private static final long DAY_TIME_TOLERANCE_TICKS = 5L * WorldSnapshot.TICKS_PER_SECOND;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static void look(double pitchDegrees) {
    CameraLookResult result =
        CLIENT
            .camera()
            .look(
                Parameters.of("mode", MoveMode.ABSOLUTE.wireName())
                    .with("yaw", 0.0d)
                    .with("pitch", pitchDegrees));

    Assertions.assertTrue(result.accepted(), result.toString());
  }

  private static void runGameCommand(String command) {
    CommandRunResult result = CLIENT.command().run(Parameters.of("command", command));

    Assertions.assertTrue(result.sent(), result.toString());
    Assertions.assertEquals(command, result.command());
  }

  private static void closeOpenScreen() {
    if (!CLIENT.state().screenGet().screen().open()) {
      return;
    }

    try {
      CLIENT.gui().close();
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }
  }

  private static Target targetState() {
    StateTargetGetResult result = CLIENT.state().targetGet();

    Assertions.assertTrue(result.available(), result.toString());

    return result.target().orElseThrow();
  }

  private static Target awaitTarget(TargetKind kind, String expectation)
      throws InterruptedException {
    Predicate<Target> matches = reported -> kind.wireName().equals(reported.type());
    long deadline = System.nanoTime() + OBSERVATION_TIMEOUT.toNanos();
    Target target = targetState();
    while (!matches.test(target)) {
      if (System.nanoTime() > deadline) {
        return Assertions.fail(
            "The client never looked at " + expectation + ", last report " + target);
      }

      Thread.sleep(POLL_INTERVAL.toMillis());
      target = targetState();
    }

    return target;
  }

  private static World worldState() {
    StateWorldGetResult result = CLIENT.state().worldGet();

    Assertions.assertTrue(result.available(), result.toString());

    return result.world().orElseThrow();
  }

  private static void awaitDayTime(long expectedDayTime) {
    Assertions.assertTrue(
        CLIENT
            .await(
                OBSERVATION_TIMEOUT,
                Until.dayTimeWithin(expectedDayTime, expectedDayTime + DAY_TIME_TOLERANCE_TICKS))
            .flag("satisfied"),
        "The day time never reached " + expectedDayTime + ".");
  }

  @Test
  @DisplayName("TC-012 Looking down reports the block under the player with its upper side")
  void looksAtTheBlockBelow() throws InterruptedException {
    assumeInputScenario();
    closeOpenScreen();
    look(DOWNWARD_PITCH_DEGREES);

    Target target = awaitTarget(TargetKind.BLOCK, "a block");

    Assertions.assertTrue(target.id().orElseThrow().contains(":"), target.toString());
    Assertions.assertEquals(Optional.of(BlockSide.UP.wireName()), target.side(), target.toString());

    double distance = target.distance().orElseThrow();
    Assertions.assertTrue(distance > 0.0d && distance < MAXIMUM_REACH_BLOCKS, target.toString());

    double playerY = CLIENT.state().playerGet().player().orElseThrow().position().y();
    Assertions.assertTrue(target.position().orElseThrow().y() < playerY, target.toString());
  }

  @Test
  @DisplayName("TC-012 Looking into the sky reports a miss without any block or entity")
  void looksAtTheSkyAndMisses() throws InterruptedException {
    assumeInputScenario();
    closeOpenScreen();
    look(UPWARD_PITCH_DEGREES);

    Target target = awaitTarget(TargetKind.MISS, "a miss");

    Assertions.assertEquals(Optional.empty(), target.id(), target.toString());
    Assertions.assertEquals(Optional.empty(), target.position(), target.toString());
    Assertions.assertEquals(Optional.empty(), target.distance(), target.toString());
  }

  @Test
  @DisplayName("TC-012 Looking at an animal reports it as an entity without any private detail")
  void looksAtAnAnimal() throws InterruptedException {
    assumeInputScenario();
    closeOpenScreen();
    runGameCommand(SUMMON_ANIMAL_COMMAND);
    try {
      look(ANIMAL_BEFORE_GROUND_PITCH_DEGREES);

      Target target = awaitTarget(TargetKind.ENTITY, "an animal");

      Assertions.assertEquals(Optional.of(ANIMAL_ENTITY_ID), target.id());
      Assertions.assertTrue(target.position().isPresent(), target.toString());
      Assertions.assertEquals(Optional.empty(), target.side(), target.toString());

      double distance = target.distance().orElseThrow();
      Assertions.assertTrue(distance > 0.0d && distance < MAXIMUM_REACH_BLOCKS, target.toString());

      List<String> reported = CLIENT.run(StateApi.COMMAND_TARGET_GET).get("target").names();

      Assertions.assertFalse(reported.contains("name"), reported.toString());
      Assertions.assertFalse(reported.contains("uuid"), reported.toString());
      Assertions.assertFalse(reported.contains("health"), reported.toString());
    } finally {
      runGameCommand(KILL_ANIMAL_COMMAND);
    }
  }

  @Test
  @DisplayName("TC-013 The world state describes the flat scenario level")
  void worldStateDescribesTheScenarioLevel() {
    assumeInputScenario();

    World world = worldState();

    Assertions.assertEquals(OVERWORLD_DIMENSION, world.dimension());
    Assertions.assertEquals(Difficulty.PEACEFUL.wireName(), world.difficulty());
    Assertions.assertFalse(world.hardcore(), world.toString());
    Assertions.assertTrue(world.gameTime() > 0L, world.toString());
    Assertions.assertTrue(world.dayTime() < WorldSnapshot.TICKS_PER_DAY, world.toString());
    Assertions.assertTrue(world.spawnPosition().isPresent(), world.toString());
  }

  @Test
  @DisplayName("TC-013 A time command moves the reported day time with the level")
  void timeCommandMovesTheReportedDayTime() {
    assumeInputScenario();

    runGameCommand("time set " + NIGHT_DAY_TIME);
    awaitDayTime(NIGHT_DAY_TIME);

    runGameCommand("time set 0");
    awaitDayTime(0L);
  }
}
