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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session;

import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToolkitPropertiesTest {

  @TempDir Path toolkitDirectory;

  private List<String> lines() throws IOException {
    return Files.readAllLines(
        this.toolkitDirectory.resolve(ToolkitProperties.FILE_NAME), StandardCharsets.UTF_8);
  }

  @Test
  @DisplayName("Every runner key names the file and the configuration keys of the mod")
  void runnerKeysMatchTheMod() {
    Assertions.assertEquals(ToolkitConfigLoader.FILE_NAME, ToolkitProperties.FILE_NAME);
    Assertions.assertEquals(
        ConfigKey.RUNTIME_PROFILE.wireName(), ToolkitProperties.KEY_RUNTIME_PROFILE);
    Assertions.assertEquals(ConfigKey.BIND_ADDRESS.wireName(), ToolkitProperties.KEY_BIND_ADDRESS);
    Assertions.assertEquals(ConfigKey.PORT.wireName(), ToolkitProperties.KEY_PORT);
    Assertions.assertEquals(
        ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND.wireName(),
        ToolkitProperties.KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND);
    Assertions.assertEquals(ConfigKey.WINDOW_WIDTH.wireName(), ToolkitProperties.KEY_WINDOW_WIDTH);
    Assertions.assertEquals(
        ConfigKey.WINDOW_HEIGHT.wireName(), ToolkitProperties.KEY_WINDOW_HEIGHT);
    Assertions.assertEquals(ConfigKey.GUI_SCALE.wireName(), ToolkitProperties.KEY_GUI_SCALE);
    Assertions.assertEquals(
        ConfigKey.RESET_PROFILE_ON_START.wireName(), ToolkitProperties.KEY_RESET_PROFILE_ON_START);
  }

  @Test
  @DisplayName("Merging keeps the comments and the order of the existing file")
  void mergeKeepsCommentsAndOrder() throws IOException {
    Files.write(
        this.toolkitDirectory.resolve(ToolkitProperties.FILE_NAME),
        List.of(
            "# Toolkit configuration",
            "bind_address=127.0.0.1",
            "port=8642",
            "",
            "# Presentation",
            "gui_scale=-1"),
        StandardCharsets.UTF_8);

    new ToolkitProperties(this.toolkitDirectory)
        .merge(Map.of(ToolkitProperties.KEY_PORT, "0", ToolkitProperties.KEY_GUI_SCALE, "2"));

    Assertions.assertEquals(
        List.of(
            "# Toolkit configuration",
            "bind_address=127.0.0.1",
            "port=0",
            "",
            "# Presentation",
            "gui_scale=2"),
        this.lines());
  }

  @Test
  @DisplayName("A key the file does not have yet is appended")
  void unknownKeyIsAppended() throws IOException {
    Files.write(
        this.toolkitDirectory.resolve(ToolkitProperties.FILE_NAME),
        List.of("port=8642"),
        StandardCharsets.UTF_8);

    new ToolkitProperties(this.toolkitDirectory)
        .merge(Map.of(ToolkitProperties.KEY_RUNTIME_PROFILE, "test"));

    Assertions.assertEquals(List.of("port=8642", "runtime_profile=test"), this.lines());
  }

  @Test
  @DisplayName("Merging into a missing file writes only what was asked for")
  void mergeCreatesTheFile() throws IOException {
    new ToolkitProperties(this.toolkitDirectory).merge(Map.of(ToolkitProperties.KEY_PORT, "0"));

    Assertions.assertEquals(List.of("port=0"), this.lines());
  }

  @Test
  @DisplayName("Merging nothing leaves the file untouched")
  void emptyMergeWritesNothing() {
    ToolkitProperties properties = new ToolkitProperties(this.toolkitDirectory);

    properties.merge(Map.of());

    Assertions.assertFalse(Files.exists(properties.file()));
  }

  @Test
  @DisplayName("Reading skips comments and blank lines")
  void readSkipsComments() throws IOException {
    Files.write(
        this.toolkitDirectory.resolve(ToolkitProperties.FILE_NAME),
        List.of("# a comment", "", "port = 8642", "runtime_profile=test"),
        StandardCharsets.UTF_8);

    Assertions.assertEquals(
        Map.of("port", "8642", "runtime_profile", "test"),
        new ToolkitProperties(this.toolkitDirectory).read());
  }
}
