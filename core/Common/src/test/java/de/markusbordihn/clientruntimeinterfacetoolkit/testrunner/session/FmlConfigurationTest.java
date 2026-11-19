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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Loader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FmlConfigurationTest {

  @TempDir Path configDirectory;

  @Test
  @DisplayName("A missing fml.toml is created with window size and without version check")
  void missingFileIsCreated() throws IOException {
    FmlConfiguration configuration =
        new FmlConfiguration(this.configDirectory.resolve("config"), Loader.FORGE);

    configuration.pinForTestRun(854, 480);

    Assertions.assertEquals(
        List.of("earlyWindowWidth = 854", "earlyWindowHeight = 480", "versionCheck = false"),
        Files.readAllLines(configuration.file(), StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("Without a window size only the version check is turned off")
  void withoutWindowSizeOnlyVersionCheckIsPinned() throws IOException {
    FmlConfiguration configuration = new FmlConfiguration(this.configDirectory, Loader.FORGE);
    Files.write(
        configuration.file(),
        List.of("earlyWindowWidth = 1920", "versionCheck = true"),
        StandardCharsets.UTF_8);

    configuration.pinForTestRun();

    Assertions.assertEquals(
        List.of("earlyWindowWidth = 1920", "versionCheck = false"),
        Files.readAllLines(configuration.file(), StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("Existing values are replaced in place and every other line is kept")
  void existingValuesAreReplacedInPlace() throws IOException {
    FmlConfiguration configuration = new FmlConfiguration(this.configDirectory, Loader.FORGE);
    Files.write(
        configuration.file(),
        List.of(
            "# earlyWindowWidth = 1",
            "earlyWindowWidth = 1920",
            "versionCheck = true",
            "earlyWindowProvider = \"fmlearlywindow\"",
            "earlyWindowHeight=1080"),
        StandardCharsets.UTF_8);

    configuration.pinForTestRun(854, 480);

    Assertions.assertEquals(
        List.of(
            "# earlyWindowWidth = 1",
            "earlyWindowWidth = 854",
            "versionCheck = false",
            "earlyWindowProvider = \"fmlearlywindow\"",
            "earlyWindowHeight = 480"),
        Files.readAllLines(configuration.file(), StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("NeoForge gets an empty dependencyOverrides table only when the key is missing")
  void neoForgeGetsMissingDependencyOverrides() throws IOException {
    FmlConfiguration configuration = new FmlConfiguration(this.configDirectory, Loader.NEOFORGE);

    configuration.pinForTestRun();
    configuration.pinForTestRun();

    Assertions.assertEquals(
        List.of("versionCheck = false", "dependencyOverrides = {}"),
        Files.readAllLines(configuration.file(), StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("Existing NeoForge dependency overrides are kept")
  void neoForgeKeepsDependencyOverrides() throws IOException {
    FmlConfiguration configuration = new FmlConfiguration(this.configDirectory, Loader.NEOFORGE);
    Files.write(
        configuration.file(),
        List.of("versionCheck = true", "[dependencyOverrides]", "targetMod = [\"-dep1\"]"),
        StandardCharsets.UTF_8);

    configuration.pinForTestRun();

    Assertions.assertEquals(
        List.of("versionCheck = false", "[dependencyOverrides]", "targetMod = [\"-dep1\"]"),
        Files.readAllLines(configuration.file(), StandardCharsets.UTF_8));
  }
}
