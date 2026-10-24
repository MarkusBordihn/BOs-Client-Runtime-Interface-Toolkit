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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsToolkitSceneTest {

  @Test
  @DisplayName("The window setting escapes colons and hashes the way OBS stores them")
  void windowSettingEscapesSeparators() {
    Assertions.assertEquals(
        "Minecraft#3A 1.21.11:GLFW30:java#22w.exe",
        ObsToolkitScene.windowSetting("Minecraft: 1.21.11", "GLFW30", "java#w.exe"));
  }

  @Test
  @DisplayName("The game capture matches the game window of the given executable with its sound")
  void gameCaptureMatchesTheGameWindow() {
    JsonObject settings = ObsToolkitScene.gameCaptureSettings("java.exe");

    Assertions.assertEquals("window", settings.get("capture_mode").getAsString());
    Assertions.assertEquals("Minecraft:GLFW30:java.exe", settings.get("window").getAsString());
    Assertions.assertEquals(2, settings.get("priority").getAsInt());
    Assertions.assertEquals(3, settings.get("hook_rate").getAsInt());
    Assertions.assertTrue(settings.get("capture_audio").getAsBoolean());
  }

  @Test
  @DisplayName("The newest text source version of the platform is chosen")
  void newestTextSourceVersionIsChosen() {
    Assertions.assertEquals(
        Optional.of("text_gdiplus_v3"),
        ObsToolkitScene.textInputKind(
            List.of("text_gdiplus_v3", "image_source", "text_gdiplus", "text_gdiplus_v2")));
    Assertions.assertEquals(
        Optional.of("text_ft2_source_v2"),
        ObsToolkitScene.textInputKind(List.of("text_ft2_source", "text_ft2_source_v2")));
  }

  @Test
  @DisplayName("Without a text source no marker kind is offered")
  void withoutTextSourceNoMarkerKind() {
    Assertions.assertEquals(
        Optional.empty(), ObsToolkitScene.textInputKind(List.of("image_source", "game_capture")));
  }

  @Test
  @DisplayName("The current game executable is a file name, never a path")
  void currentGameExecutableIsAFileName() {
    String executable = ObsToolkitScene.currentGameExecutable();

    Assertions.assertFalse(executable.isEmpty());
    Assertions.assertFalse(executable.contains("/") || executable.contains("\\"), executable);
  }
}
