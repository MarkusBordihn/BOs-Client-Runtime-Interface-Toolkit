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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Loader;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SessionSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureWindow;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.FmlConfiguration;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ResourcePackFolder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionUnavailableException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ToolkitProperties;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GameClientBuilderTest {

  private static final String MISSING_LAUNCH_COMMAND =
      "client-runtime-interface-toolkit-does-not-exist";

  @TempDir Path gameDirectory;

  private static ToolkitProperties propertiesOf(GameClientBuilder builder) {
    return new ToolkitProperties(builder.discovery().toolkitDirectory());
  }

  private Path fmlConfigurationFile() {
    return this.gameDirectory.resolve("config").resolve(FmlConfiguration.FILE_NAME);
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
    Assertions.assertThrows(
        IllegalStateException.class, () -> builder.withResourcePack(this.gameDirectory));
  }

  @Test
  @DisplayName("A shared client ignores launch options while it attaches")
  void sharedClientIgnoresLaunchOptionsWhileAttaching() {
    Assertions.assertDoesNotThrow(
        () ->
            GameClientExtension.shared(
                builder ->
                    builder
                        .withWindowSize(854, 480)
                        .withRuntimeProfile(RuntimeProfile.TEST)
                        .withResourcePack(this.gameDirectory)));
  }

  @Test
  @DisplayName("A launch copies a zipped and a folder resource pack before the client starts")
  void launchCopiesResourcePacks() throws Exception {
    Path sources = Files.createDirectories(this.gameDirectory.resolve("sources"));
    Path zippedPack = Files.writeString(sources.resolve("zipped_pack.zip"), "zip");
    Path folderPack = Files.createDirectories(sources.resolve("folder_pack"));
    Files.writeString(folderPack.resolve("pack.mcmeta"), "{}");
    Files.writeString(
        Files.createDirectories(folderPack.resolve("assets/minecraft/textures/item"))
            .resolve("diamond.png"),
        "png");
    Path resourcePacks = new ResourcePackFolder(this.gameDirectory).directory();
    Path installedFolderPack = resourcePacks.resolve("folder_pack");
    Files.writeString(Files.createDirectories(installedFolderPack).resolve("stale.txt"), "stale");
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withResourcePack(zippedPack)
            .withResourcePack(folderPack)
            .withLaunchCommand(MISSING_LAUNCH_COMMAND);

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertEquals("zip", Files.readString(resourcePacks.resolve("zipped_pack.zip")));
    Assertions.assertEquals("{}", Files.readString(installedFolderPack.resolve("pack.mcmeta")));
    Assertions.assertEquals(
        "png",
        Files.readString(
            installedFolderPack.resolve("assets/minecraft/textures/item/diamond.png")));
    Assertions.assertFalse(Files.exists(installedFolderPack.resolve("stale.txt")));
  }

  @Test
  @DisplayName("A resource pack that does not exist is refused where it is given")
  void missingResourcePackIsRefused() {
    GameClientBuilder builder = GameClient.launch();

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> builder.withResourcePack(this.gameDirectory.resolve("missing_pack.zip")));
  }

  @Test
  @DisplayName("An attached client takes a suite name and a screenshot directory")
  void attachedClientTakesNamesAndScreenshotDirectory() {
    GameClientBuilder builder =
        GameClient.attach()
            .withSuiteName("  Easy NPC config-ui ")
            .withScreenshotDirectory(this.gameDirectory);

    Assertions.assertEquals(Optional.of("Easy NPC config-ui"), builder.suiteName());
    Assertions.assertEquals(this.gameDirectory, builder.screenshotDirectory());
  }

  @Test
  @DisplayName("A suite name without printable text is refused")
  void blankSuiteNameIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GameClient.attach().withSuiteName(" \t"));
  }

  @Test
  @DisplayName("The suite name property names a suite the builder left unnamed")
  void suiteNamePropertyIsTheFallback() {
    System.setProperty(GameClientBuilder.SUITE_NAME_PROPERTY, " Fabric ");
    try {
      Assertions.assertEquals(Optional.of("Fabric"), GameClient.attach().suiteName());
      Assertions.assertEquals(
          Optional.of("Easy NPC"), GameClient.attach().withSuiteName("Easy NPC").suiteName());
    } finally {
      System.clearProperty(GameClientBuilder.SUITE_NAME_PROPERTY);
    }
  }

  @Test
  @DisplayName("The session label joins suite and test class and is absent without both")
  void sessionLabelJoinsSuiteAndTestClass() {
    GameClient client = new GameClient(GameClient.attach().withSuiteName("Easy NPC"));
    GameClient unnamed = new GameClient(GameClient.attach());

    Assertions.assertEquals(Optional.of("Easy NPC"), client.sessionLabel());
    client.beginTest(TestIdentity.ofClass("SkinTabTest"));
    Assertions.assertEquals(Optional.of("Easy NPC · SkinTabTest"), client.sessionLabel());
    Assertions.assertEquals(Optional.empty(), unnamed.sessionLabel());
  }

  @Test
  @DisplayName("The session label names the running test method")
  void sessionLabelNamesTheTestMethod() {
    GameClient client = new GameClient(GameClient.attach().withSuiteName("Easy NPC"));
    client.beginTest(TestIdentity.ofClass("SkinTabTest"));

    client.renameTest("opensSkinTab");

    Assertions.assertEquals(
        Optional.of("Easy NPC · SkinTabTest · opensSkinTab"), client.sessionLabel());
  }

  @Test
  @DisplayName("Parallel tests each keep their own name, other threads see the latest one")
  void parallelTestsKeepTheirOwnName() {
    GameClient client = new GameClient(GameClient.attach());
    TestIdentity first = new TestIdentity("SkinTabTest", "opensSkinTab", "");
    TestIdentity second = new TestIdentity("SkinTabTest", "closesSkinTab", "");
    client.beginTest(first);

    TestIdentity secondThreadTest =
        CompletableFuture.supplyAsync(
                () -> {
                  client.beginTest(second);
                  return client.currentTest();
                })
            .join();
    TestIdentity otherThreadTest = CompletableFuture.supplyAsync(client::currentTest).join();

    Assertions.assertEquals(second, secondThreadTest);
    Assertions.assertEquals(first, client.currentTest());
    Assertions.assertEquals(second, otherThreadTest);
  }

  @Test
  @DisplayName("After a test the thread falls back to its test class")
  void afterATestTheThreadFallsBackToItsClass() {
    GameClient client = new GameClient(GameClient.attach());
    client.beginTest(new TestIdentity("SkinTabTest", "opensSkinTab", ""));

    client.enterTestClass("SkinTabTest");

    Assertions.assertEquals(TestIdentity.ofClass("SkinTabTest"), client.currentTest());
  }

  @Test
  @DisplayName("Saving a JPEG screenshot names the format instead of failing on the bytes")
  void savingAJpegScreenshotNamesTheFormat() {
    GameClient client = new GameClient(GameClient.attach());
    Screenshot jpeg =
        new Screenshot(
            new CaptureScreenshotResult(
                1,
                Optional.empty(),
                "",
                new CaptureImage(
                    "jpeg",
                    1,
                    1,
                    "gui",
                    1,
                    Optional.empty(),
                    "binary",
                    Optional.of(0L),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty()),
                new CaptureWindow(1, 1, 1, 1, 1),
                new CaptureScreen(false, Optional.empty())),
            new byte[0]);

    IllegalArgumentException failure =
        Assertions.assertThrows(
            IllegalArgumentException.class, () -> client.saveScreenshot("title", jpeg));

    Assertions.assertTrue(failure.getMessage().contains("jpeg"), failure.getMessage());
  }

  @Test
  @DisplayName("A session label over 128 characters is cut with an ellipsis")
  void longSessionLabelIsCut() {
    GameClient client = new GameClient(GameClient.attach().withSuiteName("x".repeat(80)));
    client.beginTest(TestIdentity.ofClass("y".repeat(80)));

    String label = client.sessionLabel().orElseThrow();

    Assertions.assertEquals(128, label.length());
    Assertions.assertTrue(label.endsWith("…"), label);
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
  @DisplayName("A launch writes a free port, the test profile and the screenshot budget first")
  void launchWritesItsConfiguration() {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withWindowSize(854, 480)
            .withGuiScale(2)
            .withLaunchCommand(MISSING_LAUNCH_COMMAND);

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Map<String, String> written = propertiesOf(builder).read();
    Assertions.assertEquals("0", written.get(ToolkitProperties.KEY_PORT));
    Assertions.assertEquals(
        RuntimeProfile.TEST.wireName(), written.get(ToolkitProperties.KEY_RUNTIME_PROFILE));
    Assertions.assertEquals(
        Integer.toString(ToolkitConfig.MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND),
        written.get(ToolkitProperties.KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND));
    Assertions.assertEquals("854", written.get(ToolkitProperties.KEY_WINDOW_WIDTH));
    Assertions.assertEquals("480", written.get(ToolkitProperties.KEY_WINDOW_HEIGHT));
    Assertions.assertEquals("2", written.get(ToolkitProperties.KEY_GUI_SCALE));
  }

  @ParameterizedTest
  @EnumSource(value = Loader.class, names = {"FORGE", "NEOFORGE"})
  @DisplayName("A Forge or NeoForge launch pins the early window size into fml.toml")
  void fmlLaunchPinsTheEarlyWindowSize(Loader loader) {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withLoader(loader)
            .withWindowSize(854, 480)
            .withLaunchCommand(MISSING_LAUNCH_COMMAND);

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertTrue(Files.exists(this.fmlConfigurationFile()));
  }

  @Test
  @DisplayName("A Forge launch without a window size still turns off the version check")
  void forgeLaunchWithoutWindowSizeTurnsOffVersionCheck() throws IOException {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withLoader(Loader.FORGE)
            .withLaunchCommand(MISSING_LAUNCH_COMMAND);

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertEquals(
        List.of("versionCheck = false"), Files.readAllLines(this.fmlConfigurationFile()));
  }

  @Test
  @DisplayName("A Fabric launch leaves fml.toml alone")
  void fabricLaunchWritesNoFmlConfiguration() {
    GameClientBuilder builder =
        GameClient.launch()
            .withGameDirectory(this.gameDirectory)
            .withLoader(Loader.FABRIC)
            .withWindowSize(854, 480)
            .withLaunchCommand(MISSING_LAUNCH_COMMAND);

    Assertions.assertThrows(SessionUnavailableException.class, builder::start);

    Assertions.assertFalse(Files.exists(this.fmlConfigurationFile()));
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

  @Test
  @DisplayName("A session hides chat, toasts and recipe viewers and pins a clear noon, overridable")
  void sessionHidesOverlaysAndPinsAClearNoonByDefault() {
    Parameters clearNoon =
        Parameters.of()
            .with("dayTime", 6000L)
            .with("daylightCycle", false)
            .with("weather", "clear")
            .with("weatherCycle", false);
    SessionSetup shownChat =
        GameClient.attach()
            .withRenderSettings(Parameters.of().with("chat", true))
            .sessionSetup();

    Assertions.assertEquals(
        Parameters.of()
            .with("chat", false)
            .with("toasts", false)
            .withAll(clearNoon)
            .with("recipeViewer", false),
        GameClient.attach().sessionSetup().renderSettings());
    Assertions.assertEquals(
        Parameters.of()
            .with("chat", true)
            .with("toasts", false)
            .withAll(clearNoon)
            .with("recipeViewer", false),
        shownChat.renderSettings());
    Assertions.assertEquals(clearNoon, shownChat.worldRenderSettings());
  }

  @Test
  @DisplayName("A session render profile takes over the pinned day time and weather it names")
  void sessionRenderProfileTakesOverItsDayTimeAndWeather() {
    SessionSetup midnight =
        GameClient.attach()
            .withRenderProfile(Parameters.of("preset", "deterministic").with("dayTime", 18000L))
            .sessionSetup();

    Assertions.assertEquals(
        Parameters.of()
            .with("dayTime", 18000L)
            .with("daylightCycle", false)
            .with("weather", "clear")
            .with("weatherCycle", false),
        midnight.worldRenderSettings());
  }

  @Test
  @DisplayName("Client test worlds stop natural mob spawning unless the setup names the rule")
  void clientTestWorldsStopNaturalMobSpawningUnlessNamed() {
    Assertions.assertEquals(
        Parameters.of().with("send_command_feedback", false).with("spawn_mobs", false),
        GameClient.withTestGameRuleDefaults(WorldSetup.DEFAULT).gameRules());
    Assertions.assertEquals(
        Parameters.of().with("spawn_mobs", true).with("send_command_feedback", false),
        GameClient.withTestGameRuleDefaults(WorldSetup.DEFAULT.withGameRule("spawn_mobs", true))
            .gameRules());
  }

  @Test
  @DisplayName("A session leaves the window alone unless a window state is asked for")
  void sessionLeavesTheWindowAloneByDefault() {
    Assertions.assertEquals(Optional.empty(), GameClient.attach().sessionSetup().window());
    Assertions.assertEquals(
        Optional.of(WindowState.MAXIMIZED),
        GameClient.attach().withWindow(WindowState.MAXIMIZED).sessionSetup().window());
  }

  @Test
  @DisplayName("A command timing out on a stalled client tick is retried until it succeeds")
  void retryWhileClientTickStallsRetriesTimeouts() {
    AtomicInteger attempts = new AtomicInteger();

    String result =
        GameClient.retryWhileClientTickStalls(
            () -> {
              if (attempts.incrementAndGet() < 3) {
                throw commandFailure(ApiErrorCode.TIMEOUT);
              }
              return "applied";
            },
            Duration.ofSeconds(30));

    Assertions.assertEquals("applied", result);
    Assertions.assertEquals(3, attempts.get());
  }

  @Test
  @DisplayName("Any other command failure and a timeout past the deadline are thrown at once")
  void retryWhileClientTickStallsThrowsOtherFailures() {
    AtomicInteger attempts = new AtomicInteger();

    CommandFailedException policyDenied =
        Assertions.assertThrows(
            CommandFailedException.class,
            () ->
                GameClient.retryWhileClientTickStalls(
                    () -> {
                      attempts.incrementAndGet();
                      throw commandFailure(ApiErrorCode.POLICY_DENIED);
                    },
                    Duration.ofSeconds(30)));
    CommandFailedException timeout =
        Assertions.assertThrows(
            CommandFailedException.class,
            () ->
                GameClient.retryWhileClientTickStalls(
                    () -> {
                      attempts.incrementAndGet();
                      throw commandFailure(ApiErrorCode.TIMEOUT);
                    },
                    Duration.ZERO));

    Assertions.assertEquals(Optional.of(ApiErrorCode.POLICY_DENIED), policyDenied.errorCode());
    Assertions.assertEquals(Optional.of(ApiErrorCode.TIMEOUT), timeout.errorCode());
    Assertions.assertEquals(2, attempts.get());
  }

  private static CommandFailedException commandFailure(ApiErrorCode code) {
    return new CommandFailedException("render.settings.set", code.name(), "", JsonValue.EMPTY);
  }

  @Test
  @DisplayName("A session creates no world unless one is asked for, then the creative default")
  void worldIsOnlyCreatedOnRequest() {
    WorldSetup survival = WorldSetup.survival().withType(WorldType.VOID);

    Assertions.assertEquals(Optional.empty(), GameClient.attach().sessionSetup().world());
    Assertions.assertEquals(
        Optional.of(WorldSetup.DEFAULT), GameClient.attach().withWorld().sessionSetup().world());
    Assertions.assertEquals(
        Optional.of(survival), GameClient.attach().withWorld(survival).sessionSetup().world());
  }
}
