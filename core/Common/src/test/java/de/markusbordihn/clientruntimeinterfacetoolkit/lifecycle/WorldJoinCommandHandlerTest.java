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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldJoinCommandHandlerTest {

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final List<String> joinedAddresses = new ArrayList<>();

  private static JsonObject address(String address) {
    JsonObject params = new JsonObject();
    params.addProperty(WorldJoinCommandHandler.PARAM_ADDRESS, address);
    return params;
  }

  @Test
  @DisplayName("Joining starts on the client tick from the menu")
  void joiningStartsOnTheClientTick() {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(
                this.handler(this.joinedAddresses::add),
                CommandFixtures.context(ConnectionMode.MENU),
                address(" localhost:25565 ")));

    Assertions.assertTrue(this.joinedAddresses.isEmpty());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(List.of("localhost:25565"), this.joinedAddresses);
    Assertions.assertTrue(
        CommandFixtures.resultOf(deferred.future().getNow(null))
            .get(WorldJoinCommandHandler.FIELD_JOINING)
            .getAsBoolean());
  }

  @Test
  @DisplayName("Joining is refused while a world is loaded")
  void joiningIsRefusedInAWorld() {
    CommandResult result =
        CommandFixtures.handled(
            this.handler(this.joinedAddresses::add),
            CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
            address("localhost"));

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, CommandFixtures.errorCodeOf(result));
    Assertions.assertTrue(this.joinedAddresses.isEmpty());
  }

  @Test
  @DisplayName("An address the joiner rejects answers invalid params")
  void rejectedAddressAnswersInvalidParams() {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(
                this.handler(
                    address -> {
                      throw new IllegalArgumentException("Not a server address: " + address);
                    }),
                CommandFixtures.context(ConnectionMode.MENU),
                address("not a host")));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, CommandFixtures.errorCodeOf(deferred.future().getNow(null)));
  }

  private WorldJoinCommandHandler handler(ServerJoiner serverJoiner) {
    return new WorldJoinCommandHandler(this.clientTaskExecutor, serverJoiner);
  }
}
