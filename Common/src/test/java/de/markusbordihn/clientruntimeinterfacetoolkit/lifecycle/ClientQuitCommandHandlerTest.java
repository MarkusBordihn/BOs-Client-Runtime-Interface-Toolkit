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

package de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ClientQuitCommandHandlerTest {

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final ClientShutdown clientShutdown = () -> {};

  @Test
  @DisplayName("Quitting is accepted in singleplayer")
  void quittingIsAcceptedInSingleplayer() {
    Assertions.assertInstanceOf(
        CommandResult.Ok.class,
        this.quit(ToolkitConfig.DEFAULT, () -> false, ConnectionMode.SINGLEPLAYER));
  }

  @Test
  @DisplayName("Quitting is denied on a multiplayer server without the explicit opt in")
  void quittingIsDeniedInMultiplayer() {
    CommandResult.Failed failed =
        Assertions.assertInstanceOf(
            CommandResult.Failed.class,
            this.quit(ToolkitConfig.DEFAULT, () -> false, ConnectionMode.MULTIPLAYER));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, failed.error().code());
  }

  @Test
  @DisplayName("A server granting control lets the client quit without the opt in")
  void serverGrantLetsTheClientQuit() {
    Assertions.assertInstanceOf(
        CommandResult.Ok.class,
        this.quit(ToolkitConfig.DEFAULT, () -> true, ConnectionMode.MULTIPLAYER));
  }

  @Test
  @DisplayName("allow_multiplayer_control lets the client quit without a server grant")
  void explicitOptInLetsTheClientQuit() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.ALLOW_MULTIPLAYER_CONTROL, true);

    Assertions.assertInstanceOf(
        CommandResult.Ok.class, this.quit(config, () -> false, ConnectionMode.MULTIPLAYER));
  }

  private CommandResult quit(
      ToolkitConfig config, BooleanSupplier coopControlGranted, ConnectionMode connectionMode) {
    ClientQuitCommandHandler handler =
        new ClientQuitCommandHandler(
            config, this.clientTaskExecutor, this.clientShutdown, coopControlGranted);

    return handler.handle(
        new CommandContext(this.session(), connectionMode, "r1"), new JsonObject());
  }

  private Session session() {
    return new Session(
        "s1", Mockito.mock(Session.Channel.class), new RequestRateLimiter(20, 40, () -> 0L));
  }
}
