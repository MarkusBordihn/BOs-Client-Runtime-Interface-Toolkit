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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlayerStateCommandHandlerTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final PlayerStateCommandHandler handler =
      new PlayerStateCommandHandler(this.runtimeStateService);

  @Test
  @DisplayName("The handler requires the basic self player state capability")
  void handlerRequiresPlayerStateCapability() {
    Assertions.assertEquals("state.player.get", PlayerStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_PLAYER_SELF_BASIC.capability(), this.handler.capability());
    Assertions.assertEquals(SubjectScope.SELF, this.handler.capability().scope());
  }

  @Test
  @DisplayName("Without a captured player the result is unavailable but well formed")
  void resultIsUnavailableWithoutPlayer() {
    JsonObject result = CommandFixtures.result(this.handler);

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("player").isJsonNull());
    Assertions.assertTrue(result.get("gameTick").isJsonNull());
    Assertions.assertEquals(SubjectScope.SELF.name(), result.get("scope").getAsString());
  }

  @Test
  @DisplayName("The handler serves the latest published snapshot")
  void handlerServesLatestSnapshot() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result = CommandFixtures.result(this.handler);

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertEquals(1L, result.get("sequence").getAsLong());
    Assertions.assertEquals(SnapshotFixtures.GAME_TICK, result.get("gameTick").getAsLong());
    Assertions.assertEquals(
        "minecraft:overworld", result.getAsJsonObject("player").get("dimension").getAsString());
  }
}
