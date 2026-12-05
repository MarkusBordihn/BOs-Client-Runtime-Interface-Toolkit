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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Loader;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SessionSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotFiles;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ClientProcess;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.CrashReportWatch;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.FmlConfiguration;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ResourcePackFolder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionUnavailableException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ToolkitProperties;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class GameClientBuilder {

  public static final String PROJECT_DIRECTORY_PROPERTY = "clientruntime.projectDirectory";
  public static final String RUN_TASK_PROPERTY = "clientruntime.runTask";
  public static final String GAME_DIRECTORY_PROPERTY = "clientruntime.gameDirectory";
  public static final String LOADER_PROPERTY = "clientruntime.loader";
  public static final String SUITE_NAME_PROPERTY = "clientruntime.suiteName";
  public static final String LAUNCH_LOG_FILE_NAME = "launch.log";
  public static final int EPHEMERAL_PORT = 0;
  public static final int MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND = 10;
  public static final int TEST_RATE_LIMIT_PER_SECOND = 100;
  public static final int TEST_RATE_LIMIT_BURST = 200;
  public static final Duration DEFAULT_STARTUP_TIMEOUT = Duration.ofMinutes(3);
  public static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(30);
  public static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofSeconds(30);
  public static final Duration DEFAULT_SHUTDOWN_TIMEOUT = Duration.ofSeconds(30);

  private static final System.Logger log = System.getLogger(GameClientBuilder.class.getName());

  private final boolean launching;
  private final Map<String, String> configuration = new LinkedHashMap<>();
  private final Map<String, String> environment = new LinkedHashMap<>();
  private final List<String> launchCommand = new ArrayList<>();
  private final List<Path> resourcePacks = new ArrayList<>();

  private Path gameDirectory;
  private Path sessionFile;
  private Path workingDirectory;
  private Path logFile;
  private Path screenshotDirectory;
  private String suiteName;
  private Loader loader;
  private Duration startupTimeout = DEFAULT_STARTUP_TIMEOUT;
  private Duration requestTimeout = DEFAULT_REQUEST_TIMEOUT;
  private Duration waitTimeout = DEFAULT_WAIT_TIMEOUT;
  private Duration shutdownTimeout = DEFAULT_SHUTDOWN_TIMEOUT;
  private boolean quitOnClose;
  private boolean ignoresLaunchConfiguration;
  private SessionSetup sessionSetup = SessionSetup.DEFAULT;

  GameClientBuilder(boolean launching) {
    this.launching = launching;
    this.quitOnClose = launching;
    if (launching) {
      this.configuration.put(ToolkitProperties.KEY_PORT, Integer.toString(EPHEMERAL_PORT));
      this.configuration.put(ToolkitProperties.KEY_RUNTIME_PROFILE, RuntimeProfile.TEST.wireName());
      this.configuration.put(
          ToolkitProperties.KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND,
          Integer.toString(MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND));
      this.configuration.put(
          ToolkitProperties.KEY_RATE_LIMIT_PER_SECOND,
          Integer.toString(TEST_RATE_LIMIT_PER_SECOND));
      this.configuration.put(
          ToolkitProperties.KEY_RATE_LIMIT_BURST, Integer.toString(TEST_RATE_LIMIT_BURST));
    }
  }

  private static Duration positive(Duration timeout, String name) {
    Objects.requireNonNull(timeout, name);
    if (timeout.isZero() || timeout.isNegative()) {
      throw new IllegalArgumentException("The " + name + " must be greater than zero.");
    }

    return timeout;
  }

  static Optional<GameClientBuilder> fromSystemProperties() {
    String runTask = System.getProperty(RUN_TASK_PROPERTY, "").trim();
    if (runTask.isEmpty()) {
      return Optional.empty();
    }

    GameClientBuilder builder =
        new GameClientBuilder(true)
            .withDevelopmentRun(
                requiredPathProperty(PROJECT_DIRECTORY_PROPERTY),
                runTask,
                requiredPathProperty(GAME_DIRECTORY_PROPERTY));
    String loaderName = System.getProperty(LOADER_PROPERTY, "").trim();
    if (!loaderName.isEmpty()) {
      builder.withLoader(Loader.valueOf(loaderName.toUpperCase(Locale.ROOT)));
    }

    return Optional.of(builder);
  }

  private static Path requiredPathProperty(String name) {
    String value = System.getProperty(name, "").trim();
    if (value.isEmpty()) {
      throw new IllegalStateException(
          "The system property " + RUN_TASK_PROPERTY + " also needs " + name + ".");
    }

    return Path.of(value).toAbsolutePath();
  }

  private static String gradleWrapperName() {
    return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")
        ? "gradlew.bat"
        : "gradlew";
  }

  public GameClientBuilder withDevelopmentRun(
      Path projectDirectory, String runTask, Path gameDirectory) {
    Path absoluteProjectDirectory =
        Objects.requireNonNull(projectDirectory, "projectDirectory").toAbsolutePath();
    Path absoluteGameDirectory =
        Objects.requireNonNull(gameDirectory, "gameDirectory").toAbsolutePath();

    return this.withLaunchCommand(
            absoluteProjectDirectory.resolve(gradleWrapperName()).toString(),
            "--console=plain",
            Objects.requireNonNull(runTask, "runTask"))
        .withWorkingDirectory(absoluteProjectDirectory)
        .withGameDirectory(absoluteGameDirectory)
        .withLogFile(
            SessionDiscovery.ofGameDirectory(absoluteGameDirectory)
                .toolkitDirectory()
                .resolve(LAUNCH_LOG_FILE_NAME));
  }

  public GameClientBuilder withGameDirectory(Path gameDirectory) {
    this.gameDirectory = Objects.requireNonNull(gameDirectory, "gameDirectory");

    return this;
  }

  public GameClientBuilder withSessionFile(Path sessionFile) {
    this.sessionFile = Objects.requireNonNull(sessionFile, "sessionFile");

    return this;
  }

  public GameClientBuilder withLoader(Loader loader) {
    this.loader = Objects.requireNonNull(loader, "loader");

    return this;
  }

  public GameClientBuilder withLaunchCommand(String... command) {
    return this.withLaunchCommand(List.of(command));
  }

  public GameClientBuilder withLaunchCommand(List<String> command) {
    this.launchCommand.clear();
    this.launchCommand.addAll(command);

    return this;
  }

  public GameClientBuilder withWorkingDirectory(Path workingDirectory) {
    this.workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");

    return this;
  }

  public GameClientBuilder withEnvironmentVariable(String name, String value) {
    this.environment.put(name, value);

    return this;
  }

  public GameClientBuilder withLogFile(Path logFile) {
    this.logFile = Objects.requireNonNull(logFile, "logFile");

    return this;
  }

  public GameClientBuilder withSuiteName(String suiteName) {
    String strippedSuiteName = Objects.requireNonNull(suiteName, "suiteName").strip();
    if (strippedSuiteName.isEmpty()) {
      throw new IllegalArgumentException("A suite name needs printable text.");
    }

    this.suiteName = strippedSuiteName;

    return this;
  }

  public GameClientBuilder withScreenshotDirectory(Path screenshotDirectory) {
    this.screenshotDirectory = Objects.requireNonNull(screenshotDirectory, "screenshotDirectory");

    return this;
  }

  public GameClientBuilder withWindowSize(int width, int height) {
    if (width <= 0 || height <= 0) {
      throw new IllegalArgumentException("A window size needs a positive width and height.");
    }

    return this.withConfiguration(ToolkitProperties.KEY_WINDOW_WIDTH, Integer.toString(width))
        .withConfiguration(ToolkitProperties.KEY_WINDOW_HEIGHT, Integer.toString(height));
  }

  public GameClientBuilder withGuiScale(int guiScale) {
    if (guiScale < 0) {
      throw new IllegalArgumentException("A gui scale of zero means automatic, less is unknown.");
    }

    return this.withConfiguration(ToolkitProperties.KEY_GUI_SCALE, Integer.toString(guiScale));
  }

  public GameClientBuilder withRuntimeProfile(RuntimeProfile runtimeProfile) {
    return this.withConfiguration(
        ToolkitProperties.KEY_RUNTIME_PROFILE,
        Objects.requireNonNull(runtimeProfile, "runtimeProfile").wireName());
  }

  public GameClientBuilder withResetProfileOnStart(boolean resetProfileOnStart) {
    return this.withConfiguration(
        ToolkitProperties.KEY_RESET_PROFILE_ON_START, Boolean.toString(resetProfileOnStart));
  }

  public GameClientBuilder withPort(int port) {
    if (port < 0 || port > 65535) {
      throw new IllegalArgumentException("A port is between 0 and 65535, zero picks a free one.");
    }

    return this.withConfiguration(ToolkitProperties.KEY_PORT, Integer.toString(port));
  }

  public GameClientBuilder withConfiguration(String key, String value) {
    if (this.acceptsLaunchOption(key)) {
      this.configuration.put(key, value);
    }

    return this;
  }

  public GameClientBuilder withAllowedCommands(String... commandRoots) {
    if (commandRoots.length == 0) {
      throw new IllegalArgumentException("An allowlist names at least one command.");
    }

    return this.withConfiguration(
        ToolkitProperties.KEY_COMMAND_ALLOWLIST, String.join(",", commandRoots));
  }

  public GameClientBuilder withResourcePack(Path resourcePack) {
    Objects.requireNonNull(resourcePack, "resourcePack");
    if (!this.acceptsLaunchOption("the resource pack " + resourcePack)) {
      return this;
    }

    if (!Files.exists(resourcePack)) {
      throw new IllegalArgumentException("The resource pack " + resourcePack + " does not exist.");
    }

    this.resourcePacks.add(resourcePack.toAbsolutePath());

    return this;
  }

  private boolean acceptsLaunchOption(String option) {
    if (this.launching) {
      return true;
    }

    if (!this.ignoresLaunchConfiguration) {
      throw new IllegalStateException(
          "An attached client is already configured, " + option + " would be ignored.");
    }

    log.log(
        System.Logger.Level.WARNING,
        "Ignoring {0}, the attached client is already configured.",
        option);

    return false;
  }

  public GameClientBuilder withStartupTimeout(Duration startupTimeout) {
    this.startupTimeout = positive(startupTimeout, "startupTimeout");

    return this;
  }

  public GameClientBuilder withRequestTimeout(Duration requestTimeout) {
    this.requestTimeout = positive(requestTimeout, "requestTimeout");

    return this;
  }

  public GameClientBuilder withWaitTimeout(Duration waitTimeout) {
    this.waitTimeout = positive(waitTimeout, "waitTimeout");

    return this;
  }

  public GameClientBuilder withShutdownTimeout(Duration shutdownTimeout) {
    this.shutdownTimeout = positive(shutdownTimeout, "shutdownTimeout");

    return this;
  }

  public GameClientBuilder withQuitOnClose(boolean quitOnClose) {
    this.quitOnClose = quitOnClose;

    return this;
  }

  public GameClientBuilder withWorld() {
    return this.withWorld(WorldSetup.DEFAULT);
  }

  public GameClientBuilder withWorld(WorldSetup worldSetup) {
    this.sessionSetup =
        this.sessionSetup.withWorld(Objects.requireNonNull(worldSetup, "worldSetup"));

    return this;
  }

  public GameClientBuilder withRenderProfile(Parameters renderProfile) {
    this.sessionSetup =
        this.sessionSetup.withRenderProfile(Objects.requireNonNull(renderProfile, "renderProfile"));

    return this;
  }

  public GameClientBuilder withRenderSettings(Parameters renderSettings) {
    this.sessionSetup =
        this.sessionSetup.withRenderSettings(
            this.sessionSetup
                .renderSettings()
                .withAll(Objects.requireNonNull(renderSettings, "renderSettings")));

    return this;
  }

  public GameClientBuilder withWindow(WindowState window) {
    this.sessionSetup = this.sessionSetup.withWindow(Objects.requireNonNull(window, "window"));

    return this;
  }

  public GameClientBuilder withoutResetBetweenTests() {
    this.sessionSetup = this.sessionSetup.withResetsBetweenTests(false);

    return this;
  }

  public GameClientBuilder withoutRunEvidence() {
    this.sessionSetup = this.sessionSetup.withRecordsRunEvidence(false);

    return this;
  }

  public GameClientBuilder withCommandSettleTicks(int commandSettleTicks) {
    this.sessionSetup = this.sessionSetup.withCommandSettleTicks(commandSettleTicks);

    return this;
  }

  public GameClientBuilder withLayoutChecksOnScreenshot(String... checks) {
    this.sessionSetup = this.sessionSetup.withScreenshotLayoutChecks(List.of(checks));

    return this;
  }

  public GameClientBuilder withScreenshotOptions(ScreenshotOptions screenshotOptions) {
    this.sessionSetup =
        this.sessionSetup.withScreenshotOptions(
            Objects.requireNonNull(screenshotOptions, "screenshotOptions"));

    return this;
  }

  // One configuration serves both the launched and the attached shared client, so an option only a
  // launch can honor must not fail the attached one.
  GameClientBuilder ignoringLaunchConfiguration() {
    this.ignoresLaunchConfiguration = true;

    return this;
  }

  public Duration requestTimeout() {
    return this.requestTimeout;
  }

  public Duration waitTimeout() {
    return this.waitTimeout;
  }

  public Duration shutdownTimeout() {
    return this.shutdownTimeout;
  }

  public boolean quitOnClose() {
    return this.quitOnClose;
  }

  public SessionSetup sessionSetup() {
    return this.sessionSetup;
  }

  public Optional<String> suiteName() {
    return Optional.ofNullable(this.suiteName)
        .or(() -> Optional.ofNullable(System.getProperty(SUITE_NAME_PROPERTY)))
        .map(String::strip)
        .filter(name -> !name.isEmpty());
  }

  public Path screenshotDirectory() {
    if (this.screenshotDirectory != null) {
      return this.screenshotDirectory;
    }

    return ScreenshotFiles.defaultDirectory();
  }

  public SessionDiscovery discovery() {
    if (this.sessionFile != null) {
      return new SessionDiscovery(this.sessionFile.toAbsolutePath().getParent());
    }

    if (this.gameDirectory != null) {
      return SessionDiscovery.ofGameDirectory(this.gameDirectory);
    }

    return SessionDiscovery.fromSystemProperty()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "A game directory, a session file or the system property "
                        + SessionDiscovery.SESSION_FILE_PROPERTY
                        + " is required."));
  }

  public GameClient start() {
    GameClient client = new GameClient(this);
    client.open();

    return client;
  }

  void startInto(GameClient client) {
    SessionDiscovery discovery = this.discovery();
    if (!this.launching) {
      this.attach(
          client, discovery, null, new CrashReportWatch(discovery.gameDirectory())::failure);

      return;
    }

    this.validateLaunch();
    discovery
        .find()
        .ifPresent(
            leftoverSession ->
                ClientProcess.stop(leftoverSession.processId(), this.shutdownTimeout));
    new ToolkitProperties(discovery.toolkitDirectory()).merge(this.configuration);
    this.pinFmlConfiguration(discovery);
    this.copyResourcePacks(discovery);
    discovery.clear();
    CrashReportWatch crashReports = new CrashReportWatch(discovery.gameDirectory());
    ClientProcess process =
        ClientProcess.start(
            this.launchCommand, this.resolveWorkingDirectory(), this.environment, this.logFile);

    try {
      this.attach(
          client, discovery, process, () -> process.startupFailure().or(crashReports::failure));
    } catch (RuntimeException e) {
      process.stop(this.shutdownTimeout);
      throw e;
    }
  }

  private void attach(
      GameClient client,
      SessionDiscovery discovery,
      ClientProcess process,
      Supplier<Optional<String>> clientFailure) {
    SessionFile session = discovery.await(this.startupTimeout, clientFailure);
    if (process != null) {
      process.trackGame(session.processId());
    }
    this.verifyLoader(session);

    client.connect(
        session,
        discovery,
        RuntimeConnection.open(session, this.startupTimeout),
        process,
        clientFailure);
  }

  private void pinFmlConfiguration(SessionDiscovery discovery) {
    if (this.loader != Loader.FORGE && this.loader != Loader.NEOFORGE) {
      return;
    }

    FmlConfiguration fmlConfiguration = new FmlConfiguration(discovery.configDirectory(), this.loader);
    String width = this.configuration.get(ToolkitProperties.KEY_WINDOW_WIDTH);
    String height = this.configuration.get(ToolkitProperties.KEY_WINDOW_HEIGHT);
    if (width == null || height == null) {
      fmlConfiguration.pinForTestRun();
    } else {
      fmlConfiguration.pinForTestRun(Integer.parseInt(width), Integer.parseInt(height));
    }
  }

  private void copyResourcePacks(SessionDiscovery discovery) {
    ResourcePackFolder resourcePackFolder = new ResourcePackFolder(discovery.gameDirectory());
    this.resourcePacks.forEach(resourcePackFolder::replaceWith);
  }

  private void verifyLoader(SessionFile session) {
    if (this.loader != null && !this.loader.matches(session.loader())) {
      throw new SessionUnavailableException(
          "Expected a " + this.loader.wireName() + " client but found " + session.loader() + ".");
    }
  }

  private Path resolveWorkingDirectory() {
    if (this.workingDirectory != null) {
      return this.workingDirectory;
    }

    return this.gameDirectory;
  }

  private void validateLaunch() {
    if (this.launchCommand.isEmpty()) {
      throw new IllegalStateException("A launched client needs a launch command.");
    }

    if (this.resolveWorkingDirectory() == null) {
      throw new IllegalStateException(
          "A launched client needs a game directory or a working directory.");
    }
  }
}
