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

package de.markusbordihn.clientruntimeinterfacetoolkit.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToolkitConfigLoaderTest {

  @TempDir Path configDirectory;

  private Path gameConfigDirectory;
  private Path toolkitDirectory;

  @BeforeEach
  void redirectConfigDirectory() throws IOException {
    this.gameConfigDirectory = Constants.CONFIG_DIR;
    Constants.CONFIG_DIR = this.configDirectory;
    this.toolkitDirectory = ConfigLoader.configDirectory();
    Files.createDirectories(this.toolkitDirectory);
  }

  @AfterEach
  void restoreConfigDirectory() {
    Constants.CONFIG_DIR = this.gameConfigDirectory;
  }

  @Test
  @DisplayName("First start writes the annotated default configuration")
  void firstStartWritesDefaults() throws IOException {
    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.DEFAULT, config);

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("bind_address=127.0.0.1"));
    Assertions.assertTrue(written.contains("# rate_limit_burst"));
  }

  @Test
  @DisplayName("Values are read from an existing configuration")
  void valuesAreReadFromExistingConfiguration() throws IOException {
    this.writeConfiguration(
        """
        enabled=false
        bind_address=localhost
        port=25700
        rate_limit_per_second=5
        rate_limit_burst=9
        allowed_origins=http://localhost:3000, http://127.0.0.1:3000
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertFalse(config.enabled());
    Assertions.assertEquals("localhost", config.bindAddress());
    Assertions.assertEquals(25700, config.port());
    Assertions.assertEquals(5, config.rateLimitPerSecond());
    Assertions.assertEquals(9, config.rateLimitBurst());
    Assertions.assertEquals(
        List.of("http://localhost:3000", "http://127.0.0.1:3000"), config.allowedOrigins());
  }

  @Test
  @DisplayName("Malformed values fall back to the defaults")
  void malformedValuesFallBackToDefaults() throws IOException {
    this.writeConfiguration(
        """
        enabled=yes
        port=70000
        rate_limit_per_second=-1
        rate_limit_burst=many
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.DEFAULT.enabled(), config.enabled());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.port(), config.port());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.rateLimitPerSecond(), config.rateLimitPerSecond());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.rateLimitBurst(), config.rateLimitBurst());
  }

  @Test
  @DisplayName("Remote connections and disabled authentication are refused")
  void remoteAccessIsRefused() throws IOException {
    this.writeConfiguration(
        """
        bind_address=0.0.0.0
        remote_connections=true
        authentication=false
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.LOOPBACK_ADDRESS, config.bindAddress());
    Assertions.assertFalse(config.remoteConnections());
    Assertions.assertTrue(config.authentication());
  }

  @Test
  @DisplayName("Sanitizing keeps a loopback configuration untouched")
  void sanitizingKeepsLoopbackConfiguration() {
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT, ToolkitConfigLoader.INSTANCE.sanitize(ToolkitConfig.DEFAULT));
    Assertions.assertEquals(
        "::1",
        ToolkitConfigLoader.INSTANCE
            .sanitize(ToolkitConfig.DEFAULT.with(ToolkitConfig.KEY_BIND_ADDRESS, "::1"))
            .bindAddress());
  }

  @Test
  @DisplayName("Missing options and refused values are written back")
  void missingOptionsAreWrittenBack() throws IOException {
    this.writeConfiguration(
        """
        port=25700
        remote_connections=true
        """);

    ToolkitConfigLoader.INSTANCE.load();

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("port=25700"));
    Assertions.assertTrue(written.contains("remote_connections=false"));
    Assertions.assertTrue(written.contains("rate_limit_burst=40"));
  }

  @Test
  @DisplayName("Empty origin list blocks every browser origin")
  void emptyOriginListBlocksEveryOrigin() {
    Assertions.assertTrue(ToolkitConfig.DEFAULT.allowedOrigins().isEmpty());
    Assertions.assertFalse(ToolkitConfig.DEFAULT.originAllowed("http://localhost:3000"));
  }

  private void writeConfiguration(String content) throws IOException {
    Files.writeString(
        this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
        content,
        StandardCharsets.UTF_8);
  }
}
