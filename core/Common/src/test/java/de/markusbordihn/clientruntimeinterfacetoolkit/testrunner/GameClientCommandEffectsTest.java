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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CommandApi;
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
  private static final String STATUS_RESPONSE =
      """
      {"apiVersion": "1", "toolkitVersion": "2.1.0", "minecraftVersion": "1.21.1",
       "loader": "fabric", "runtimeProfile": "default", "controlAccess": "granted",
       "connectionMode": "singleplayer", "worldLoaded": true, "playerAvailable": true,
       "limits": {"maxTextFrameBytes": 1048576, "maxBinaryFrameBytes": 1048576,
                  "maxWaitTimeoutMillis": 600000, "companionFeedMaxRatePerSecond": 10},
       "cooperation": {"accepted": false, "granted": false, "grantId": "", "grantNumber": 0,
                       "revocationReason": ""}}
      """;
  private static final Map<String, String> RESPONSES =
      Map.of(
          StatusApi.COMMAND_GET,
          STATUS_RESPONSE,
          WaitApi.COMMAND_UNTIL,
          "{\"satisfied\": true, \"elapsedMillis\": 0}",
          CommandApi.COMMAND_RUN,
          "{\"sent\": true, \"command\": \"summon\", \"root\": \"summon\", \"sequence\": 1}");

  private final List<String> submittedCommands = new CopyOnWriteArrayList<>();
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

  private Supplier<JsonValue> answer(String command) {
    this.submittedCommands.add(command);
    JsonValue response = JsonValue.parse(RESPONSES.get(command));

    return () -> response;
  }

  private SessionFile session() {
    return new SessionFile(
        SessionFile.SUPPORTED_SCHEMA_VERSION,
        "1",
        "2.1.0",
        "1.21.1",
        "fabric",
        this.contractServer.getAddress().getPort(),
        "secret",
        0L,
        null,
        SessionDirectories.UNKNOWN);
  }
}
