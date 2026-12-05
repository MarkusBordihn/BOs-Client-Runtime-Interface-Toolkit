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
        CommandResult.Ok.class, this.quit(() -> false, ConnectionMode.SINGLEPLAYER));
  }

  @Test
  @DisplayName("Quitting is denied on a multiplayer server without its consent")
  void quittingIsDeniedInMultiplayer() {
    CommandResult.Failed failed =
        Assertions.assertInstanceOf(
            CommandResult.Failed.class, this.quit(() -> false, ConnectionMode.MULTIPLAYER));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, failed.error().code());
  }

  @Test
  @DisplayName("A consenting server lets the client quit")
  void consentingServerLetsTheClientQuit() {
    Assertions.assertInstanceOf(
        CommandResult.Ok.class, this.quit(() -> true, ConnectionMode.MULTIPLAYER));
  }

  private CommandResult quit(
      BooleanSupplier multiplayerControlConsented, ConnectionMode connectionMode) {
    ClientQuitCommandHandler handler =
        new ClientQuitCommandHandler(
            this.clientTaskExecutor, this.clientShutdown, multiplayerControlConsented);

    return handler.handle(
        new CommandContext(this.session(), connectionMode, "r1"), new JsonObject());
  }

  private Session session() {
    return new Session(
        "s1", Mockito.mock(Session.Channel.class), new RequestRateLimiter(20, 40, () -> 0L));
  }
}
