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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import com.sun.net.httpserver.HttpServer;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.Api;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CameraApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CommandApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.InputApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StatusApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.WaitApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionDirectories;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeConnection;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class GameClientCommandEffectsTest {

  private static final String CONTRACT_PATH = "/api/v1/contract";
  private static final long PRESSED_AT_SEQUENCE = 42L;
  private static final long BROKEN_AT_SEQUENCE = 57L;
  private static final int DIRT_HOLD_TICKS = 40;
  private static final String ACTION_RESPONSE =
      "{\"actionId\": \"action-1\", \"accepted\": true, \"sequenceAfter\": "
          + PRESSED_AT_SEQUENCE
          + "}";
  private static final String STATUS_RESPONSE =
      """
      {"apiVersion": "1", "toolkitVersion": "2.1.0", "minecraftVersion": "1.21.11",
       "loader": "fabric", "runtimeProfile": "default", "controlAccess": "granted",
       "connectionMode": "singleplayer", "worldLoaded": true, "playerAvailable": true,
       "limits": {"maxTextFrameBytes": 1048576, "maxBinaryFrameBytes": 1048576,
                  "maxWaitTimeoutMillis": 600000, "companionFeedMaxRatePerSecond": 10},
       "cooperation": {"accepted": false, "granted": false, "grantId": "", "grantNumber": 0,
                       "revocationReason": ""},
       "multiplayerConsent": "none"}
      """;
  private static final Map<String, String> RESPONSES =
      Map.of(
          StatusApi.COMMAND_GET,
          STATUS_RESPONSE,
          WaitApi.COMMAND_UNTIL,
          "{\"satisfied\": true, \"elapsedMillis\": 0, \"matched\": [0], \"sequence\": "
              + BROKEN_AT_SEQUENCE
              + "}",
          CommandApi.COMMAND_RUN,
          "{\"sent\": true, \"command\": \"summon\", \"root\": \"summon\", \"sequence\": 1}",
          CameraApi.COMMAND_LOOK,
          ACTION_RESPONSE,
          InputApi.COMMAND_MOUSE_BUTTON,
          ACTION_RESPONSE);

  private final List<String> submittedCommands = new CopyOnWriteArrayList<>();
  private final Map<String, String> responses = new HashMap<>(RESPONSES);
  private final RuntimeConnection connection = Mockito.mock(RuntimeConnection.class);
  private HttpServer contractServer;

  GameClientCommandEffectsTest() {
    Mockito.when(this.connection.submit(Mockito.anyString(), Mockito.any(), Mockito.any()))
        .thenAnswer(invocation -> this.answer(invocation.getArgument(0)));
  }

  private static String contract() {
    return Api.COMMANDS.stream()
        .map(command -> "{\"command\": \"" + command + "\"}")
        .collect(Collectors.joining(", ", "{\"commands\": [", "]}"));
  }

  @BeforeEach
  void startContractServer() throws IOException {
    this.contractServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    this.contractServer.createContext(
        CONTRACT_PATH,
        exchange -> {
          byte[] body = contract().getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(200, body.length);
          try (OutputStream responseBody = exchange.getResponseBody()) {
            responseBody.write(body);
          }
        });
    this.contractServer.start();
  }

  @AfterEach
  void stopContractServer() {
    this.contractServer.stop(0);
  }

  @Test
  @DisplayName("runCommand starts waiting for a chat answer before it sends the command")
  void runCommandArmsTheChatWaitBeforeTheCommand() {
    GameClient client = new GameClient(GameClient.attach());
    client.connect(this.session(), null, this.connection, null, null);

    client.runCommand(
        "summon minecraft:pig ~ 30000000 ~", Until.chatMessage("Invalid position for summon"));

    Assertions.assertEquals(
        List.of(StatusApi.COMMAND_GET, WaitApi.COMMAND_UNTIL, CommandApi.COMMAND_RUN),
        this.submittedCommands);
  }

  @Test
  @DisplayName("mineBlock waits for the broken block before it presses and returns the ticks taken")
  void mineBlockArmsTheBreakWaitBeforeThePress() {
    GameClient client = new GameClient(GameClient.attach());
    client.connect(this.session(), null, this.connection, null, null);

    long miningTicks = client.mineBlock(1, 64, 2, DIRT_HOLD_TICKS);

    Assertions.assertEquals(BROKEN_AT_SEQUENCE - PRESSED_AT_SEQUENCE, miningTicks);
    Assertions.assertEquals(
        List.of(
            CameraApi.COMMAND_LOOK,
            WaitApi.COMMAND_UNTIL,
            WaitApi.COMMAND_UNTIL,
            InputApi.COMMAND_MOUSE_BUTTON,
            InputApi.COMMAND_MOUSE_BUTTON),
        this.submittedCommandsWithoutStatus());
  }

  @Test
  @DisplayName("mineBlock waits after the press when the hold outlasts one wait of the client")
  void mineBlockWaitsAfterThePressBeyondTheWaitLimit() {
    this.responses.put(
        StatusApi.COMMAND_GET,
        STATUS_RESPONSE.replace(
            "\"maxWaitTimeoutMillis\": 600000", "\"maxWaitTimeoutMillis\": 1000"));
    GameClient client = new GameClient(GameClient.attach());
    client.connect(this.session(), null, this.connection, null, null);

    long miningTicks = client.mineBlock(1, 64, 2, DIRT_HOLD_TICKS);

    Assertions.assertEquals(BROKEN_AT_SEQUENCE - PRESSED_AT_SEQUENCE, miningTicks);
    Assertions.assertEquals(
        List.of(
            CameraApi.COMMAND_LOOK,
            WaitApi.COMMAND_UNTIL,
            InputApi.COMMAND_MOUSE_BUTTON,
            WaitApi.COMMAND_UNTIL,
            InputApi.COMMAND_MOUSE_BUTTON),
        this.submittedCommandsWithoutStatus());
  }

  private List<String> submittedCommandsWithoutStatus() {
    return this.submittedCommands.stream()
        .filter(command -> !command.equals(StatusApi.COMMAND_GET))
        .toList();
  }

  private Supplier<JsonValue> answer(String command) {
    this.submittedCommands.add(command);
    JsonValue response = JsonValue.parse(this.responses.get(command));

    return () -> response;
  }

  private SessionFile session() {
    return new SessionFile(
        SessionFile.SUPPORTED_SCHEMA_VERSION,
        "1",
        "2.1.0",
        "1.21.11",
        "fabric",
        this.contractServer.getAddress().getPort(),
        "secret",
        0L,
        null,
        SessionDirectories.UNKNOWN);
  }

  @Test
  @DisplayName("lookAt names the block in the way instead of waiting for the timeout")
  void lookAtNamesTheBlockInTheWay() {
    this.responses.put(
        WaitApi.COMMAND_UNTIL,
        "{\"satisfied\": true, \"elapsedMillis\": 500, \"matched\": [1], \"sequence\": 9}");
    this.responses.put(
        StateApi.COMMAND_TARGET_GET,
        """
        {"sequence": 9, "capturedAt": "now", "available": true, "scope": "self",
         "target": {"type": "block", "id": "minecraft:oak_fence", "side": "west",
                    "position": {"x": 1, "y": 65, "z": 2}, "distance": 1.25}}
        """);
    this.responses.put(
        StateApi.COMMAND_PLAYER_GET,
        """
        {"sequence": 9, "capturedAt": "now", "available": true, "scope": "self",
         "player": {"position": {"x": 0.5, "y": 64, "z": 2.5}, "rotation": {"yaw": 0, "pitch": 0},
                    "vitals": {"health": 20, "maxHealth": 20, "absorption": 0, "food": 20,
                               "armor": 0, "air": 300, "maxAir": 300},
                    "movement": {"moving": true, "sprinting": false, "sneaking": false,
                                 "swimming": false, "onGround": true, "flying": false,
                                 "inWater": false, "onClimbable": false, "pose": "standing"},
                    "dimension": "minecraft:overworld", "gameMode": "survival", "onFire": false,
                    "effects": [], "shoulderEntities": {}}}
        """);
    GameClient client = new GameClient(GameClient.attach());
    client.connect(this.session(), null, this.connection, null, null);

    IllegalStateException blocked =
        Assertions.assertThrows(IllegalStateException.class, () -> client.lookAt(3, 64, 2));

    Assertions.assertTrue(
        blocked.getMessage().contains("block at 3, 64, 2"), blocked.getMessage());
    Assertions.assertTrue(
        blocked.getMessage().contains("minecraft:oak_fence at 1.00, 65.00, 2.00, face west"),
        blocked.getMessage());
    Assertions.assertTrue(blocked.getMessage().contains("1.3 blocks away"), blocked.getMessage());
  }

  @Test
  @DisplayName("awaitFirst returns the condition that held")
  void awaitFirstReturnsTheConditionThatHeld() {
    this.responses.put(
        WaitApi.COMMAND_UNTIL,
        "{\"satisfied\": true, \"elapsedMillis\": 0, \"matched\": [1], \"sequence\": 9}");
    GameClient client = new GameClient(GameClient.attach());
    client.connect(this.session(), null, this.connection, null, null);
    Until landed = Until.onGround();

    Assertions.assertSame(landed, client.awaitFirst(Until.healthAtLeast(20), landed));
  }
}
