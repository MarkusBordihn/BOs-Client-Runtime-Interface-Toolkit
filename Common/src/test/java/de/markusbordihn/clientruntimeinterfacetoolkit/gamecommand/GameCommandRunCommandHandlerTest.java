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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameCommandRunCommandHandlerTest {

  private final List<String> sentCommands = new ArrayList<>();
  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final GameCommandGrants grants = new GameCommandGrants();
  private final GameCommandRunCommandHandler handler =
      new GameCommandRunCommandHandler(this.service(this.sentCommands::add));

  @BeforeEach
  void releaseOneCommandAndPublishASnapshot() {
    this.grants.register("msw", "mstructure");
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
  }

  @Test
  @DisplayName("The command needs the command.run capability")
  void commandNeedsTheCommandRunCapability() {
    Assertions.assertEquals(ToolkitCapability.COMMAND_RUN.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("A released command reaches the sender without its leading slash")
  void releasedCommandReachesTheSender() {
    CompletableFuture<CommandResult> future = this.deferred("/mstructure list");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    JsonObject result = CommandFixtures.resultOf(future.getNow(null));
    Assertions.assertEquals(List.of("mstructure list"), this.sentCommands);
    Assertions.assertTrue(result.get("sent").getAsBoolean());
    Assertions.assertEquals("mstructure list", result.get("command").getAsString());
    Assertions.assertEquals("mstructure", result.get("root").getAsString());
    Assertions.assertEquals("msw", result.get("releasedBy").getAsString());
    Assertions.assertTrue(result.has("sequence"));
  }

  @Test
  @DisplayName("Nothing is sent before the client tick drains the queue")
  void nothingIsSentBeforeTheClientTick() {
    this.deferred("mstructure list");

    Assertions.assertEquals(List.of(), this.sentCommands);
  }

  @Test
  @DisplayName("A command no mod released never reaches the sender")
  void unreleasedCommandNeverReachesTheSender() {
    CommandResult result = this.handle("stop");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
    Assertions.assertEquals(List.of(), this.sentCommands);
  }

  @Test
  @DisplayName("A command approved in singleplayer is refused once the client joins a server")
  void commandIsRefusedOnceTheClientJoinsAServer() {
    CompletableFuture<CommandResult> future = this.deferred("mstructure list");
    this.runtimeStateService.publish(
        SnapshotFixtures.snapshot(
            SnapshotFixtures.SEQUENCE + 1,
            ConnectionMode.MULTIPLAYER,
            SnapshotFixtures.player(),
            SnapshotFixtures.hotbar(),
            SnapshotFixtures.containerScreen()));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, future.getNow(null))
            .error()
            .code());
    Assertions.assertEquals(List.of(), this.sentCommands);
  }

  @Test
  @DisplayName("A missing or malformed command parameter is an invalid parameter")
  void malformedCommandParameterIsInvalid() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(CommandResult.Failed.class, this.handle(null)).error().code());
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(CommandResult.Failed.class, this.handle("  ")).error().code());
  }

  @Test
  @DisplayName("A client without a command sender answers capability unavailable")
  void clientWithoutASenderAnswersCapabilityUnavailable() {
    GameCommandRunCommandHandler senderless = new GameCommandRunCommandHandler(this.service(null));

    JsonObject params = new JsonObject();
    params.addProperty("command", "mstructure list");
    CommandResult result = CommandFixtures.handled(senderless, params);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  private GameCommandService service(GameCommandSender sender) {
    return new GameCommandService(
        ToolkitConfig.DEFAULT,
        this.clientTaskExecutor,
        this.runtimeStateService,
        sender,
        this.grants,
        () -> false);
  }

  private CommandResult handle(String command) {
    JsonObject params = new JsonObject();
    if (command != null) {
      params.addProperty("command", command);
    }

    return CommandFixtures.handled(this.handler, params);
  }

  private CompletableFuture<CommandResult> deferred(String command) {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, this.handle(command)).future();
  }
}
