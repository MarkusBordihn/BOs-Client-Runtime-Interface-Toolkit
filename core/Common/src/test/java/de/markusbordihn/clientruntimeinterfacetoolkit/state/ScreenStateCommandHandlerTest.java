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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenStateCommandHandlerTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final ScreenStateCommandHandler handler =
      new ScreenStateCommandHandler(this.runtimeStateService);

  @Test
  @DisplayName("The handler requires the screen state capability")
  void handlerRequiresScreenCapability() {
    Assertions.assertEquals("state.screen.get", ScreenStateCommandHandler.COMMAND);
    Assertions.assertEquals(ToolkitCapability.STATE_SCREEN.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Before the first tick the result is unavailable but well formed")
  void resultIsUnavailableBeforeTheFirstTick() {
    JsonObject result = CommandFixtures.result(this.handler);

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.getAsJsonObject("screen").get("open").getAsBoolean());
    Assertions.assertEquals(0, result.getAsJsonObject("window").get("width").getAsInt());
  }

  @Test
  @DisplayName("An open screen carries its identifier, title and kind")
  void openScreenCarriesIdentifierTitleAndKind() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject screen = CommandFixtures.result(this.handler).getAsJsonObject("screen");

    Assertions.assertTrue(screen.get("open").getAsBoolean());
    Assertions.assertEquals("minecraft:inventory", screen.get("id").getAsString());
    Assertions.assertEquals("Crafting", screen.get("title").getAsString());
    Assertions.assertEquals("container.crafting", screen.get("titleKey").getAsString());
    Assertions.assertFalse(screen.get("isPauseScreen").getAsBoolean());
    Assertions.assertTrue(screen.get("isContainerScreen").getAsBoolean());
  }

  @Test
  @DisplayName("A closed screen is reported as available without any screen details")
  void closedScreenIsReportedWithoutDetails() {
    this.runtimeStateService.publish(
        RuntimeSnapshot.captured(
            ConnectionMode.SINGLEPLAYER,
            SnapshotFixtures.GAME_TICK,
            SnapshotFixtures.player(),
            SnapshotFixtures.hotbar(),
            ScreenSnapshot.CLOSED,
            SnapshotFixtures.window(),
            SnapshotFixtures.cursor()));

    JsonObject result = CommandFixtures.result(this.handler);
    JsonObject screen = result.getAsJsonObject("screen");

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(screen.get("open").getAsBoolean());
    Assertions.assertFalse(screen.get("loadingOverlay").getAsBoolean());
    Assertions.assertEquals(2, screen.size());
  }

  @Test
  @DisplayName("The window and the cursor travel with the screen state")
  void windowAndCursorTravelWithTheScreenState() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result = CommandFixtures.result(this.handler);
    JsonObject window = result.getAsJsonObject("window");
    JsonObject cursor = result.getAsJsonObject("cursor");

    Assertions.assertEquals(1920, window.get("width").getAsInt());
    Assertions.assertEquals(3, window.get("guiScale").getAsInt());
    Assertions.assertEquals(640, window.get("guiWidth").getAsInt());
    Assertions.assertTrue(window.get("focused").getAsBoolean());
    Assertions.assertFalse(window.get("minimized").getAsBoolean());
    Assertions.assertEquals(320.0d, cursor.get("x").getAsDouble());
    Assertions.assertEquals(180.5d, cursor.get("y").getAsDouble());
    Assertions.assertEquals("gui", cursor.get("space").getAsString());
  }
}
