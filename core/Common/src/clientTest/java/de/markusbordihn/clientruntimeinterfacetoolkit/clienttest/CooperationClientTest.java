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

import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopDataCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopScoreboardTeamCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTeleportCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerTeleportResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldDataResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldTimeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateServerPlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CooperationClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final Duration GRANT_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration POLL_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration APPLY_TIMEOUT = Duration.ofSeconds(30);

  private static final long HALF_A_DAY_TICKS = WorldSnapshot.TICKS_PER_DAY / 2;
  private static final long DAY_TIME_TOLERANCE_TICKS = 200L;
  // Vanilla sends the day time to clients only every 20 server ticks, not on setDayTime.
  private static final long DAY_TIME_SYNC_TICKS = 2L * 20L;
  private static final double TELEPORT_TOLERANCE_BLOCKS = 1.0;

  private static final String MISSING_STORAGE_PATH_ARGUMENTS =
      "get storage clientruntimeinterfacetoolkit:empty missing";
  private static final String UNKNOWN_DATA_SUBCOMMAND_ARGUMENTS = "frobnicate";
  private static final String TEAM_ACTION_ADD = "add";
  private static final String OVERSIZED_TEAM_NAME = "toolkit_oversized";
  private static final String TWO_BYTE_CHARACTER = "ä";

  private static final List<String> SERVER_GRANTED_CAPABILITIES =
      List.of(
          ToolkitCapability.STATE_SERVER_PLAYER.capability().id(),
          ToolkitCapability.STATE_BLOCK.capability().id(),
          ToolkitCapability.STATE_ENTITIES.capability().id(),
          ToolkitCapability.COOP_CONTROL.capability().id(),
          ToolkitCapability.WORLD_SETUP.capability().id());

  private static List<String> serverCapabilityIds(JsonValue answer) {
    return answer.list("capabilities").stream()
        .filter(
            capability -> CapabilitySource.SERVER.wireName().equals(capability.string("source")))
        .map(capability -> capability.string("id"))
        .sorted()
        .toList();
  }

  private static List<String> awaitHostedWorld() {
    CLIENT.await(GRANT_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));

    Instant deadline = Instant.now().plus(GRANT_TIMEOUT);
    List<String> granted = serverCapabilityIds(CLIENT.status());
    while (granted.isEmpty() && Instant.now().isBefore(deadline)) {
      CLIENT.await(POLL_TIMEOUT, Until.ticksElapsed(2L));
      granted = serverCapabilityIds(CLIENT.status());
    }

    return granted;
  }

  private static World currentWorld() {
    return CLIENT.state().worldGet().world().orElseThrow();
  }

  private static Position currentPosition() {
    return CLIENT.state().playerGet().player().orElseThrow().position();
  }

  private static ControlWorldDataResult worldData(String arguments) {
    return CLIENT
        .control()
        .worldData(Parameters.EMPTY.with(CoopDataCommandHandler.PARAM_ARGUMENTS, arguments));
  }

  private static ControlWorldTimeResult setDayTime(long dayTime) {
    return CLIENT
        .control()
        .worldTime(Parameters.EMPTY.with(CoopTimeCommandHandler.PARAM_DAY_TIME, dayTime));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.NONE)
  @DisplayName("A client on no server at all offers no server capability")
  void clientWithoutAGrantOffersNoServerCapability() {
    Assertions.assertEquals(List.of(), serverCapabilityIds(CLIENT.status()));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.NONE)
  @DisplayName("A cooperation command is unavailable while no server granted it")
  void cooperationCommandIsUnavailableWithoutAGrant() {
    for (String command :
        List.of(
            CommandContracts.STATE_SERVER_PLAYER_GET.command(),
            CoopTeleportCommandHandler.COMMAND,
            CoopGiveCommandHandler.COMMAND,
            CoopTimeCommandHandler.COMMAND)) {
      CommandFailedException refused =
          Assertions.assertThrows(CommandFailedException.class, () -> CLIENT.run(command), command);

      Assertions.assertEquals(
          Optional.of(ApiErrorCode.CAPABILITY_UNAVAILABLE), refused.errorCode(), command);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host of its own world is granted every server capability")
  void hostOfItsOwnWorldIsGrantedEverything() {
    Assertions.assertEquals(
        SERVER_GRANTED_CAPABILITIES.stream().sorted().toList(), awaitHostedWorld());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host reads the player state its own server confirms")
  void hostReadsTheServerConfirmedPlayerState() {
    awaitHostedWorld();

    StateServerPlayerGetResult confirmed = CLIENT.state().serverPlayerGet();

    Assertions.assertEquals(
        CLIENT.state().worldGet().world().map(World::dimension),
        Optional.of(confirmed.dimension()),
        "The server and the client have to name the same dimension.");
    Assertions.assertTrue(confirmed.gameTick() > 0, confirmed.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host sets the day time of its own world")
  void hostSetsTheDayTime() {
    awaitHostedWorld();
    long originalDayTime = currentWorld().dayTime();
    long requestedDayTime = (originalDayTime + HALF_A_DAY_TICKS) % WorldSnapshot.TICKS_PER_DAY;

    try {
      ControlWorldTimeResult result = setDayTime(requestedDayTime);
      Assertions.assertTrue(result.applied(), result.toString());

      CLIENT.await(APPLY_TIMEOUT, Until.ticksElapsed(DAY_TIME_SYNC_TICKS));
      long reportedDayTime = currentWorld().dayTime();
      long ticksPastTheRequest =
          Math.floorMod(reportedDayTime - requestedDayTime, WorldSnapshot.TICKS_PER_DAY);
      Assertions.assertTrue(
          ticksPastTheRequest < DAY_TIME_TOLERANCE_TICKS,
          "Requested " + requestedDayTime + ", the client reports " + reportedDayTime + ".");
    } finally {
      setDayTime(originalDayTime);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host teleports its own player to where it already stands")
  void hostTeleportsItsPlayerInPlace() {
    awaitHostedWorld();
    Position start = currentPosition();

    ControlPlayerTeleportResult result =
        CLIENT
            .control()
            .playerTeleport(
                Parameters.EMPTY
                    .with(CoopTeleportCommandHandler.PARAM_X, start.x())
                    .with(CoopTeleportCommandHandler.PARAM_Y, start.y())
                    .with(CoopTeleportCommandHandler.PARAM_Z, start.z()));
    Assertions.assertTrue(result.applied(), result.toString());

    CLIENT.await(APPLY_TIMEOUT, Until.ticksElapsed(2L));
    Position reported = currentPosition();
    Assertions.assertEquals(
        start.x(), reported.x(), TELEPORT_TOLERANCE_BLOCKS, reported.toString());
    Assertions.assertEquals(
        start.z(), reported.z(), TELEPORT_TOLERANCE_BLOCKS, reported.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host gets result 0 and feedback from /data failing at run time")
  void hostDataCommandFailingAtRunTimeAnswersResultZero() {
    awaitHostedWorld();

    ControlWorldDataResult failed = worldData(MISSING_STORAGE_PATH_ARGUMENTS);

    Assertions.assertEquals(0L, failed.result(), failed.toString());
    Assertions.assertFalse(failed.feedback().isBlank(), failed.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("The host gets INVALID_PARAMS for /data with a syntax error")
  void hostDataCommandWithASyntaxErrorIsRefused() {
    awaitHostedWorld();

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> worldData(UNKNOWN_DATA_SUBCOMMAND_ARGUMENTS));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.ANY)
  @DisplayName("A request too large for the cooperation channel is refused and the channel stays")
  void requestTooLargeForTheChannelIsRefused() {
    awaitHostedWorld();

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class,
            () ->
                CLIENT
                    .control()
                    .scoreboardTeam(
                        Parameters.EMPTY
                            .with(CoopScoreboardTeamCommandHandler.PARAM_ACTION, TEAM_ACTION_ADD)
                            .with(CoopScoreboardTeamCommandHandler.PARAM_NAME, OVERSIZED_TEAM_NAME)
                            .with(
                                CoopScoreboardTeamCommandHandler.PARAM_PREFIX,
                                TWO_BYTE_CHARACTER.repeat(CoopProtocol.MAX_STRING_BYTES))));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
    Assertions.assertEquals(0L, worldData(MISSING_STORAGE_PATH_ARGUMENTS).result());
  }

  @Test
  @DisplayName("The contract describes every cooperation capability as granted by a server")
  void contractDescribesTheCooperationCapabilitiesAsServerGranted() {
    Assertions.assertEquals(
        SERVER_GRANTED_CAPABILITIES.stream().sorted().toList(),
        serverCapabilityIds(CLIENT.contract()));
  }
}
