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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldLeaveCommandHandlerTest {

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final AtomicInteger leaveCalls = new AtomicInteger();

  private WorldLeaveCommandHandler handler(ToolkitConfig config, boolean worldLoaded) {
    return new WorldLeaveCommandHandler(
        config,
        this.clientTaskExecutor,
        () -> {
          this.leaveCalls.incrementAndGet();
          return worldLoaded;
        },
        () -> false);
  }

  @Test
  @DisplayName("A loaded world is left on the client tick and reported as left")
  void loadedWorldIsLeftOnTheClientTick() {
    CommandResult.Deferred deferred =
        this.deferred(this.handler(ToolkitConfig.DEFAULT, true), ConnectionMode.SINGLEPLAYER);

    Assertions.assertEquals(0, this.leaveCalls.get());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(1, this.leaveCalls.get());
    Assertions.assertTrue(
        CommandFixtures.resultOf(deferred.future().getNow(null))
            .get(WorldLeaveCommandHandler.FIELD_LEFT)
            .getAsBoolean());
  }

  @Test
  @DisplayName("Without a loaded world the command succeeds and reports nothing left")
  void withoutAWorldNothingIsLeft() {
    CommandResult.Deferred deferred =
        this.deferred(this.handler(ToolkitConfig.DEFAULT, false), ConnectionMode.MENU);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertFalse(
        CommandFixtures.resultOf(deferred.future().getNow(null))
            .get(WorldLeaveCommandHandler.FIELD_LEFT)
            .getAsBoolean());
  }

  @Test
  @DisplayName("A multiplayer server is only left with allow_multiplayer_control")
  void multiplayerNeedsTheMultiplayerControlSetting() {
    ToolkitConfig multiplayerControl =
        ToolkitConfig.DEFAULT.with(ConfigKey.ALLOW_MULTIPLAYER_CONTROL, "true");
    CommandResult denied =
        CommandFixtures.handled(
            this.handler(ToolkitConfig.DEFAULT, true),
            CommandFixtures.context(ConnectionMode.MULTIPLAYER),
            new JsonObject());

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, denied).error().code());
    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        CommandFixtures.handled(
            this.handler(multiplayerControl, true),
            CommandFixtures.context(ConnectionMode.MULTIPLAYER),
            new JsonObject()));
  }

  @Test
  @DisplayName("A client without a world leaver answers capability unavailable")
  void clientWithoutALeaverAnswersCapabilityUnavailable() {
    CommandResult result =
        CommandFixtures.handled(
            new WorldLeaveCommandHandler(
                ToolkitConfig.DEFAULT, this.clientTaskExecutor, null, () -> false),
            CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
            new JsonObject());

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  private CommandResult.Deferred deferred(
      WorldLeaveCommandHandler handler, ConnectionMode connectionMode) {
    return Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        CommandFixtures.handled(
            handler, CommandFixtures.context(connectionMode), new JsonObject()));
  }
}
