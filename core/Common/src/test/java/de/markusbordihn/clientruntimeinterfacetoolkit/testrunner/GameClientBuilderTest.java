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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Loader;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.FmlConfiguration;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionUnavailableException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ToolkitProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameClientBuilderTest {

  @TempDir Path gameDirectory;

  private static ToolkitProperties propertiesOf(GameClientBuilder builder) {
    return new ToolkitProperties(builder.discovery().toolkitDirectory());
  }

  @Test
  @DisplayName("Every runner profile names a profile of the mod")
  void runnerProfilesMatchTheMod() {
    Assertions.assertEquals(
        WireNamed.wireNames(
            de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile.class),
        Arrays.stream(RuntimeProfile.values())
            .map(RuntimeProfile::wireName)
            .collect(Collectors.joining(", ")));
  }

  @Test
  @DisplayName("A game directory points the discovery below config")
  void gameDirectoryDrivesDiscovery() {
    SessionDiscovery discovery =
        GameClient.attach().withGameDirectory(this.gameDirectory).discovery();

    Assertions.assertEquals(
        this.gameDirectory.resolve("config").resolve(SessionDiscovery.TOOLKIT_DIRECTORY_NAME),
        discovery.toolkitDirectory());
  }

  @Test
  @DisplayName("A session file points the discovery at its own directory")
  void sessionFileDrivesDiscovery() {
    Path sessionFile = this.gameDirectory.resolve(SessionFile.FILE_NAME);

    SessionDiscovery discovery = GameClient.attach().withSessionFile(sessionFile).discovery();

    Assertions.assertEquals(this.gameDirectory, discovery.toolkitDirectory());
    Assertions.assertEquals(sessionFile, discovery.sessionFile());
  }

  @Test
  @DisplayName("A session file wins over a game directory")
  void sessionFileWinsOverGameDirectory() {
    Path sessionFile = this.gameDirectory.resolve("elsewhere").resolve(SessionFile.FILE_NAME);

    SessionDiscovery discovery =
        GameClient.attach()
            .withGameDirectory(this.gameDirectory)
            .withSessionFile(sessionFile)
            .discovery();

    Assertions.assertEquals(sessionFile, discovery.sessionFile());
  }

  @Test
  @DisplayName("Without a location the discovery names the system property")
  void discoveryNeedsALocation() {
    GameClientBuilder builder = GameClient.attach();

    IllegalStateException failure =
        Assertions.assertThrows(IllegalStateException.class, builder::discovery);

    Assertions.assertTrue(failure.getMessage().contains(SessionDiscovery.SESSION_FILE_PROPERTY));
  }

  @Test
  @DisplayName("An attached client refuses configuration it could no longer apply")
  void attachedClientRefusesConfiguration() {
    GameClientBuilder builder = GameClient.attach();

    Assertions.assertThrows(IllegalStateException.class, () -> builder.withPort(0));
    Assertions.assertThrows(IllegalStateException.class, () -> builder.withWindowSize(854, 480));
    Assertions.assertThrows(
        IllegalStateException.class, () -> builder.withRuntimeProfile(RuntimeProfile.TEST));
  }

  @Test
  @DisplayName("A launch without a command says so before writing anything")
  void launchNeedsACommand() {
    GameClientBuilder builder = GameClient.launch().withGameDirectory(this.gameDirectory);

    Assertions.assertThrows(IllegalStateException.class, builder::start);
    Assertions.assertFalse(Files.exists(propertiesOf(builder).file()));
  }

  @Test
  @DisplayName("A launch without a directory says so before starting anything")
  void launchNeedsADirectory() {
    GameClientBuilder builder =
        GameClient.launch()
            .withSessionFile(this.gameDirectory.resolve(SessionFile.FILE_NAME))
            .withLaunchCommand("java");

    Assertions.assertThrows(IllegalStateException.class, builder::start);
  }

  @Test
  @DisplayName("A launch writes a free port and the test profile before the client starts")
  void launchWritesItsConfiguration() {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withWindowSize(854, 480)
            .withGuiScale(2)
            .withLaunchCommand("client-runtime-interface-toolkit-does-not-exist");

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Map<String, String> written = propertiesOf(builder).read();
    Assertions.assertEquals("0", written.get(ToolkitProperties.KEY_PORT));
    Assertions.assertEquals(
        RuntimeProfile.TEST.wireName(), written.get(ToolkitProperties.KEY_RUNTIME_PROFILE));
    Assertions.assertEquals("854", written.get(ToolkitProperties.KEY_WINDOW_WIDTH));
    Assertions.assertEquals("480", written.get(ToolkitProperties.KEY_WINDOW_HEIGHT));
    Assertions.assertEquals("2", written.get(ToolkitProperties.KEY_GUI_SCALE));
  }

  @Test
  @DisplayName("A Forge launch pins the early window size into fml.toml")
  void forgeLaunchPinsTheEarlyWindowSize() {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withLoader(Loader.FORGE)
            .withWindowSize(854, 480)
            .withLaunchCommand("client-runtime-interface-toolkit-does-not-exist");

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertTrue(
        Files.exists(this.gameDirectory.resolve("config").resolve(FmlConfiguration.FILE_NAME)));
  }

  @Test
  @DisplayName("A Fabric launch leaves fml.toml alone")
  void fabricLaunchWritesNoFmlConfiguration() {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withLoader(Loader.FABRIC)
            .withWindowSize(854, 480)
            .withLaunchCommand("client-runtime-interface-toolkit-does-not-exist");

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertFalse(
        Files.exists(this.gameDirectory.resolve("config").resolve(FmlConfiguration.FILE_NAME)));
  }

  @Test
  @DisplayName("A development run points the discovery below its game directory")
  void developmentRunDrivesDiscovery() {
    Path gameDirectory = this.gameDirectory.resolve("run");

    SessionDiscovery discovery =
        GameClient.launch()
            .withDevelopmentRun(this.gameDirectory, ":Fabric:runClient", gameDirectory)
            .discovery();

    Assertions.assertEquals(
        gameDirectory.resolve("config").resolve(SessionDiscovery.TOOLKIT_DIRECTORY_NAME),
        discovery.toolkitDirectory());
  }

  @Test
  @DisplayName("Without a run task property no development run is configured")
  void noRunTaskPropertyMeansNoDevelopmentRun() {
    Assertions.assertEquals(Optional.empty(), GameClientBuilder.fromSystemProperties());
  }

  @Test
  @DisplayName("An attached client writes no configuration at all")
  void attachedClientWritesNothing() {
    GameClientBuilder builder =
        GameClient.attach()
            .withGameDirectory(this.gameDirectory)
            .withStartupTimeout(Duration.ofMillis(1));

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertFalse(Files.exists(propertiesOf(builder).file()));
  }

  @Test
  @DisplayName("A timeout of zero or less is refused")
  void timeoutsMustBePositive() {
    GameClientBuilder builder = GameClient.attach();

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> builder.withRequestTimeout(Duration.ZERO));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> builder.withWaitTimeout(Duration.ofSeconds(-1)));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> builder.withStartupTimeout(Duration.ZERO));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> builder.withShutdownTimeout(Duration.ZERO));
  }

  @Test
  @DisplayName("A builder keeps the documented default timeouts")
  void defaultTimeoutsAreKept() {
    GameClientBuilder builder = GameClient.attach();

    Assertions.assertEquals(GameClientBuilder.DEFAULT_REQUEST_TIMEOUT, builder.requestTimeout());
    Assertions.assertEquals(GameClientBuilder.DEFAULT_WAIT_TIMEOUT, builder.waitTimeout());
  }

  @Test
  @DisplayName("A value the client could not apply is refused where it is given")
  void presentationValuesAreValidated() {
    GameClientBuilder builder = GameClient.launch();

    Assertions.assertThrows(IllegalArgumentException.class, () -> builder.withWindowSize(0, 480));
    Assertions.assertThrows(IllegalArgumentException.class, () -> builder.withWindowSize(854, 0));
    Assertions.assertThrows(IllegalArgumentException.class, () -> builder.withGuiScale(-1));
    Assertions.assertThrows(IllegalArgumentException.class, () -> builder.withPort(-1));
    Assertions.assertThrows(IllegalArgumentException.class, () -> builder.withPort(65536));
  }
}
