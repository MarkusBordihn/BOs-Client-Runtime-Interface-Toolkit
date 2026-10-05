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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.Api;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.AssertApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.BrowserApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CameraApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CaptureApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ClientApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CommandApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CompanionApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ControlApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.DiagnosticsApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.EventsApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.GuiApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.InputApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RecordingApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RenderApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.WaitApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SessionSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.StateCheckResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertStateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertionFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureCompareResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureItemResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Entity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Inventory;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.PngTextMetadata;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotFiles;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotMetadata;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ClientProcess;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.ConnectionClosedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeConnection;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeHttpClient;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GameClient implements AutoCloseable {

  public static final String COMMAND_STATE_GUI = StateApi.COMMAND_GUI_GET;
  public static final String COMMAND_GUI_CLICK = GuiApi.COMMAND_CLICK;
  public static final String COMMAND_GUI_HOVER = GuiApi.COMMAND_HOVER;
  public static final String COMMAND_GUI_TYPE = GuiApi.COMMAND_TYPE;
  public static final String COMMAND_GUI_CLOSE = GuiApi.COMMAND_CLOSE;
  public static final String COMMAND_WAIT_UNTIL = WaitApi.COMMAND_UNTIL;
  public static final String COMMAND_ASSERT_STATE = AssertApi.COMMAND_STATE;
  public static final String COMMAND_CLIENT_QUIT = ClientApi.COMMAND_QUIT;
  public static final String COMMAND_EVENTS_SUBSCRIBE = EventsApi.COMMAND_SUBSCRIBE;
  public static final String COMMAND_EVENTS_UNSUBSCRIBE = EventsApi.COMMAND_UNSUBSCRIBE;
  public static final String TITLE_SCREEN_ID = "minecraft:title";
  public static final String LAYOUT_ISSUES_FILE_NAME = "layout-issues.txt";

  private static final String PARAM_ALL = "all";
  private static final String PARAM_ANY = "any";
  private static final String PARAM_TARGET = "target";
  private static final String PARAM_TIMEOUT_MILLIS = "timeoutMillis";
  private static final String PARAM_EXPECT_SCREEN = "expectScreen";
  private static final String PARAM_ON_SCREEN = "onScreen";
  private static final String PARAM_EVENTS = "events";
  private static final String PARAM_TEXT = "text";
  private static final String PARAM_CLEAR = "clear";
  private static final String PARAM_NAME = "name";
  private static final String PARAM_FORMAT = "format";
  private static final String PARAM_TRANSFER = "transfer";
  private static final String PARAM_ITEM = "item";
  private static final String PARAM_SIZE = "size";
  private static final String PARAM_COUNT = "count";
  private static final String PARAM_SLOT = "slot";
  private static final String PARAM_COMMAND = "command";
  private static final String PARAM_GAME_RULES = "gameRules";
  private static final String PARAM_KEY = "key";
  private static final String PARAM_BINDING = "binding";
  private static final String PARAM_ACTION = "action";
  private static final String PARAM_BUTTON = "button";
  private static final String PARAM_MODE = "mode";
  private static final String PARAM_LOOK_AT = "lookAt";
  private static final String PARAM_X = "x";
  private static final String PARAM_Y = "y";
  private static final String PARAM_Z = "z";
  private static final String GAME_RULE_SEND_COMMAND_FEEDBACK = "sendCommandFeedback";
  private static final String ACTION_TAP = "tap";
  private static final String ACTION_PRESS = "press";
  private static final String ACTION_RELEASE = "release";
  private static final String ACTION_CLICK = "click";
  private static final String BUTTON_RIGHT = "right";
  private static final String MOUSE_MODE_ABSOLUTE = "absolute";
  private static final String FORMAT_PNG = "png";
  private static final String TRANSFER_BINARY = "binary";
  private static final String TRANSFER_RETAIN = "retain";
  private static final String SESSION_LABEL_SEPARATOR = " · ";
  private static final String SESSION_LABEL_ELLIPSIS = "…";
  private static final int SESSION_LABEL_MAXIMUM_LENGTH = 128;
  private static final String CONTRACT_COMMANDS = "commands";
  private static final String CONTRACT_COMMAND = "command";
  private static final String RESULT_WIDGETS = "widgets";
  private static final String RESULT_SLOTS = "slots";
  private static final String RESULT_SCREEN = "screen";
  private static final String RESULT_SCREEN_OPEN = "open";
  private static final String RESULT_SATISFIED = "satisfied";
  private static final String RESULT_ELAPSED_MILLIS = "elapsedMillis";
  private static final String FIELD_ENABLED = "enabled";
  private static final String FIELD_VISIBLE = "visible";
  private static final Duration LOCATOR_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration RATE_LIMIT_BACKOFF = Duration.ofMillis(100);
  private static final int RATE_LIMIT_ATTEMPT_COUNT = 20;
  private static final int MAXIMUM_STACKED_SCREENS = 16;
  private static final Set<ApiErrorCode> RESET_TOLERATED_ERRORS =
      Set.of(ApiErrorCode.CAPABILITY_UNAVAILABLE, ApiErrorCode.TIMEOUT);
  private static final int HOTBAR_SIZE = 9;
  private static final double TELEPORT_RADIUS = 1.0;
  private static final long CURSOR_PARK_TICKS = 2L;
  private static final String NOT_CONNECTED =
      "The client is not connected yet. Register the GameClientExtension as a static field, so"
          + " JUnit connects it before the first test, or call start() on a GameClientBuilder.";

  private static final System.Logger log = System.getLogger(GameClient.class.getName());

  private final GameClientBuilder builder;
  private final Duration requestTimeout;
  private final Duration waitTimeout;
  private final Duration shutdownTimeout;
  private final boolean quitOnClose;
  private final Api api;
  private final Optional<String> suiteName;
  private final ScreenshotFiles screenshotFiles;
  private final SessionSetup sessionSetup;
  private final TestRunEvidence runEvidence;

  // Parallel test methods each run their callbacks and body on one thread, the fallback serves
  // every other thread and the session label.
  private final ThreadLocal<TestIdentity> testOfThread = new ThreadLocal<>();
  private volatile TestIdentity latestTest = TestIdentity.UNNAMED;
  private volatile StatusGetResult clientStatus;
  private volatile String lastSessionLabel;
  private volatile boolean sessionLabelRefusalLogged;

  private volatile SessionFile session;
  private volatile SessionDiscovery discovery;
  private volatile RuntimeConnection connection;
  private volatile RuntimeHttpClient httpClient;
  private volatile ClientProcess process;

  GameClient(GameClientBuilder builder) {
    this.builder = builder;
    this.requestTimeout = builder.requestTimeout();
    this.waitTimeout = builder.waitTimeout();
    this.shutdownTimeout = builder.shutdownTimeout();
    this.quitOnClose = builder.quitOnClose();
    this.api = new Api(this);
    this.suiteName = builder.suiteName();
    this.screenshotFiles = new ScreenshotFiles(builder.screenshotDirectory());
    this.sessionSetup = builder.sessionSetup();
    this.runEvidence = new TestRunEvidence(this, this.screenshotFiles);
  }

  private GameClient(
      SessionFile session,
      SessionDiscovery discovery,
      RuntimeConnection connection,
      Duration requestTimeout,
      Duration waitTimeout,
      Duration shutdownTimeout,
      Optional<String> suiteName,
      ScreenshotFiles screenshotFiles,
      SessionSetup sessionSetup,
      TestIdentity latestTest) {
    this.builder = null;
    this.requestTimeout = requestTimeout;
    this.waitTimeout = waitTimeout;
    this.shutdownTimeout = shutdownTimeout;
    this.quitOnClose = false;
    this.api = new Api(this);
    this.suiteName = suiteName;
    this.screenshotFiles = screenshotFiles;
    this.sessionSetup = sessionSetup;
    this.runEvidence = new TestRunEvidence(this, screenshotFiles);
    this.latestTest = latestTest;
    this.connect(session, discovery, connection, null);
  }

  public static GameClientBuilder launch() {
    return new GameClientBuilder(true);
  }

  public static GameClientBuilder attach() {
    return new GameClientBuilder(false);
  }

  public static Optional<GameClientBuilder> launchFromSystemProperties() {
    return GameClientBuilder.fromSystemProperties();
  }

  private static <T> T requireConnected(T part) {
    if (part == null) {
      throw new IllegalStateException(NOT_CONNECTED);
    }

    return part;
  }

  private static void requireRepeatable(Until[] conditions, long sliceMillis) {
    for (Until condition : conditions) {
      if (condition.countsFromTheRequest()) {
        throw new IllegalArgumentException(
            "A "
                + condition.name()
                + " condition counts from the request, so it cannot wait longer than the "
                + sliceMillis
                + " ms the client accepts for one wait.");
      }
    }
  }

  private static Parameters resolve(By locator, JsonValue widget) {
    return widget
        .optionalString(By.FIELD_ID)
        .map(id -> Parameters.of(By.FIELD_ID, id))
        .orElseGet(() -> locator.targetOf(widget));
  }

  static String shortened(String text, int maximumLength) {
    if (text.length() <= maximumLength) {
      return text;
    }

    int cutIndex = maximumLength - SESSION_LABEL_ELLIPSIS.length();
    if (Character.isHighSurrogate(text.charAt(cutIndex - 1))) {
      cutIndex--;
    }

    return text.substring(0, cutIndex) + SESSION_LABEL_ELLIPSIS;
  }

  private static void runUnlessUnavailableOrBusy(Runnable step) {
    try {
      step.run();
    } catch (CommandFailedException e) {
      if (e.errorCode().filter(RESET_TOLERATED_ERRORS::contains).isEmpty()) {
        throw e;
      }
    }
  }

  private static String commandRootOf(String command) {
    String withoutSlash = command.strip();
    if (withoutSlash.startsWith("/")) {
      withoutSlash = withoutSlash.substring(1);
    }

    int rootEnd = withoutSlash.indexOf(' ');
    if (rootEnd < 0) {
      return withoutSlash;
    }

    return withoutSlash.substring(0, rootEnd);
  }

  private static boolean isClosable(String screenId) {
    return !Until.NO_SCREEN_ID.equals(screenId) && !TITLE_SCREEN_ID.equals(screenId);
  }

  private static List<ItemStack> stacksOf(Inventory inventory, String item) {
    return inventory.slots().stream().filter(stack -> item.equals(stack.item())).toList();
  }

  private static long countOf(Inventory inventory, String item) {
    return stacksOf(inventory, item).stream().mapToLong(ItemStack::count).sum();
  }

  private static Optional<String> openScreenId(JsonValue screen) {
    boolean screenOpen = screen.find(RESULT_SCREEN_OPEN).map(JsonValue::asBoolean).orElse(false);
    if (!screenOpen) {
      return Optional.empty();
    }

    return screen.optionalString(By.FIELD_ID);
  }

  void open() {
    if (this.connection != null) {
      throw new IllegalStateException("The client is already connected.");
    }

    this.builder.startInto(this);
  }

  void openSessionOf(GameClient owner) {
    if (this.connection != null) {
      throw new IllegalStateException("The client is already connected.");
    }

    this.connect(
        owner.session(),
        owner.discovery(),
        RuntimeConnection.open(owner.session(), this.requestTimeout),
        null);
  }

  void connect(
      SessionFile session,
      SessionDiscovery discovery,
      RuntimeConnection connection,
      ClientProcess process) {
    this.session = session;
    this.discovery = discovery;
    this.httpClient = new RuntimeHttpClient(session, this.requestTimeout);
    this.process = process;
    this.connection = connection;
    this.lastSessionLabel = null;
    this.sessionLabelRefusalLogged = false;
    try {
      this.requireCompatibleClient();
      this.relabelSession();
    } catch (RuntimeException e) {
      try {
        this.close();
      } catch (RuntimeException closeFailure) {
        e.addSuppressed(closeFailure);
      }
      throw e;
    }
  }

  private void requireCompatibleClient() {
    Set<String> offeredCommands =
        this.contract().list(CONTRACT_COMMANDS).stream()
            .map(command -> command.string(CONTRACT_COMMAND))
            .collect(Collectors.toSet());
    List<String> missingCommands =
        Api.COMMANDS.stream().filter(command -> !offeredCommands.contains(command)).toList();
    if (missingCommands.isEmpty()) {
      return;
    }

    throw new IncompatibleClientException(
        "The client runs toolkit "
            + this.session.toolkitVersion()
            + ", which lacks "
            + String.join(", ", missingCommands)
            + ". Install the toolkit version of this test runner in the client's mods folder.");
  }

  Optional<String> sessionLabel() {
    TestIdentity test = this.currentTest();
    String label =
        Stream.concat(this.suiteName.stream(), Stream.of(test.testClass(), test.testName()))
            .filter(part -> !part.isEmpty())
            .collect(Collectors.joining(SESSION_LABEL_SEPARATOR));
    if (label.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(shortened(label, SESSION_LABEL_MAXIMUM_LENGTH));
  }

  private void relabelSession() {
    String sessionLabel = this.sessionLabel().orElse("");
    if (sessionLabel.isEmpty() || sessionLabel.equals(this.lastSessionLabel)) {
      return;
    }

    try {
      this.api.session().label(Parameters.of(PARAM_NAME, sessionLabel));
      this.lastSessionLabel = sessionLabel;
    } catch (CommandFailedException e) {
      if (!this.sessionLabelRefusalLogged) {
        this.sessionLabelRefusalLogged = true;
        log.log(
            System.Logger.Level.WARNING,
            "The client refused the session label {0}, the banner keeps its previous label: {1}",
            sessionLabel,
            e.getMessage());
      }
    }
  }

  boolean isSessionAvailable() {
    try {
      return this.builder.discovery().find().isPresent();
    } catch (RuntimeException e) {
      return false;
    }
  }

  public SessionFile session() {
    return requireConnected(this.session);
  }

  public String sessionId() {
    return this.connection().sessionId();
  }

  public String loader() {
    return this.session().loader();
  }

  public boolean isOpen() {
    return this.connection != null && this.connection.isOpen();
  }

  public Optional<SessionShutdown> shutdown() {
    return this.discovery().shutdown();
  }

  public Api api() {
    return this.api;
  }

  public GameClient openSession() {
    return new GameClient(
        this.session(),
        this.discovery(),
        RuntimeConnection.open(this.session(), this.requestTimeout),
        this.requestTimeout,
        this.waitTimeout,
        this.shutdownTimeout,
        this.suiteName,
        this.screenshotFiles,
        this.sessionSetup,
        this.currentTest());
  }

  public Optional<String> suiteName() {
    return this.suiteName;
  }

  public SessionSetup sessionSetup() {
    return this.sessionSetup;
  }

  public TestIdentity currentTest() {
    TestIdentity test = this.testOfThread.get();
    if (test == null) {
      return this.latestTest;
    }

    return test;
  }

  public void beginTest(TestIdentity test) {
    Objects.requireNonNull(test, "test");
    this.testOfThread.set(test);
    this.latestTest = test;
    if (test.testName().isBlank() || !this.isOpen()) {
      return;
    }

    this.relabelSession();
  }

  public void renameTest(String testName) {
    this.beginTest(this.currentTest().withTestName(Objects.requireNonNull(testName, "testName")));
  }

  void enterTestClass(String testClass) {
    this.testOfThread.remove();
    this.latestTest = TestIdentity.ofClass(testClass);
  }

  TestRunEvidence runEvidence() {
    return this.runEvidence;
  }

  String screenIdOrUnknown() {
    try {
      return this.screenId();
    } catch (RuntimeException e) {
      return "unknown (" + e.getMessage() + ")";
    }
  }

  void resetBetweenTests() {
    if (!this.sessionSetup.resetsBetweenTests() || !this.isOpen()) {
      return;
    }

    runUnlessUnavailableOrBusy(this::closeAllScreens);
    runUnlessUnavailableOrBusy(() -> this.control().releaseAll());
  }

  private RuntimeConnection connection() {
    return requireConnected(this.connection);
  }

  private RuntimeHttpClient httpClient() {
    return requireConnected(this.httpClient);
  }

  private SessionDiscovery discovery() {
    return requireConnected(this.discovery);
  }

  public StateApi state() {
    return this.api.state();
  }

  public GuiApi gui() {
    return this.api.gui();
  }

  public InputApi input() {
    return this.api.input();
  }

  public ControlApi control() {
    return this.api.control();
  }

  public CameraApi camera() {
    return this.api.camera();
  }

  public CaptureApi capture() {
    return this.api.capture();
  }

  public EventsApi events() {
    return this.api.events();
  }

  public CompanionApi companion() {
    return this.api.companion();
  }

  public RenderApi render() {
    return this.api.render();
  }

  public RecordingApi recording() {
    return this.api.recording();
  }

  public DiagnosticsApi diagnostics() {
    return this.api.diagnostics();
  }

  public BrowserApi browser() {
    return this.api.browser();
  }

  public CommandApi command() {
    return this.api.command();
  }

  public CommandRunResult runCommand(String command, Until... effects) {
    CommandRunResult result;
    try {
      result = this.command().run(Parameters.of(PARAM_COMMAND, command));
    } catch (CommandFailedException e) {
      if (e.errorCode().filter(ApiErrorCode.POLICY_DENIED::equals).isEmpty()) {
        throw e;
      }

      throw e.withHint(
          "If the command allowlist refused it, allow it with"
              + " GameClientBuilder.withAllowedCommands(\""
              + commandRootOf(command)
              + "\").");
    }

    if (effects.length > 0) {
      this.await(effects);
    } else if (this.sessionSetup.commandSettleTicks() > 0) {
      this.await(Until.ticksElapsed(this.sessionSetup.commandSettleTicks()));
    }

    return result;
  }

  public void ensureWorld() {
    this.ensureWorld(this.sessionSetup.world().orElse(Parameters.of()));
  }

  public void ensureWorld(Parameters worldCreate) {
    if (this.checkState(Until.worldLoaded(true)).passed()) {
      return;
    }

    this.createWorld(worldCreate);
  }

  public void recreateWorld() {
    this.recreateWorld(this.sessionSetup.world().orElse(Parameters.of()));
  }

  public void recreateWorld(Parameters worldCreate) {
    this.leaveWorld();
    this.createWorld(worldCreate);
  }

  public void leaveWorld() {
    if (!this.checkState(Until.worldLoaded(true)).passed()) {
      return;
    }

    this.api.world().leave();
    this.await(Until.worldLoaded(false));
  }

  private void createWorld(Parameters worldCreate) {
    Parameters parameters = worldCreate;
    if (!parameters.has(PARAM_GAME_RULES)) {
      parameters =
          parameters.with(
              PARAM_GAME_RULES, Parameters.of().with(GAME_RULE_SEND_COMMAND_FEEDBACK, false));
    }

    this.await(Until.resourcesLoaded());
    this.api.world().create(parameters);
    this.await(Until.worldLoaded(true), Until.playerAvailable(true));
  }

  void applySessionSetup() {
    if (this.sessionSetup.world().isPresent()) {
      this.ensureWorld();
    }
    this.sessionSetup.renderProfile().ifPresent(profile -> this.render().profile(profile));
  }

  public void closeAllScreens() {
    String screenId = this.screenId();
    for (int closedScreens = 0;
        closedScreens < MAXIMUM_STACKED_SCREENS && isClosable(screenId);
        closedScreens++) {
      String screenIdAfter;
      try {
        screenIdAfter =
            this.gui()
                .close()
                .screenAfter()
                .filter(Screen::open)
                .flatMap(Screen::id)
                .orElse(Until.NO_SCREEN_ID);
      } catch (CommandFailedException e) {
        if (e.errorCode().filter(ApiErrorCode.POLICY_DENIED::equals).isEmpty()) {
          throw e;
        }

        return;
      }

      if (screenIdAfter.equals(screenId)) {
        return;
      }

      screenId = screenIdAfter;
    }
  }

  public void pressKey(String key) {
    this.sendKey(PARAM_KEY, key, ACTION_TAP);
  }

  public void pressBinding(String binding) {
    this.sendKey(PARAM_BINDING, binding, ACTION_TAP);
  }

  public HeldInput holdKey(String key) {
    return this.holdKeyBy(PARAM_KEY, key);
  }

  public HeldInput holdBinding(String binding) {
    return this.holdKeyBy(PARAM_BINDING, binding);
  }

  private HeldInput holdKeyBy(String keyParameter, String keyName) {
    this.sendKey(keyParameter, keyName, ACTION_PRESS);

    return () -> this.sendKey(keyParameter, keyName, ACTION_RELEASE);
  }

  private void sendKey(String keyParameter, String keyName, String action) {
    this.input().key(Parameters.of(keyParameter, keyName).with(PARAM_ACTION, action));
  }

  public JsonValue pressBindingAndAwaitScreen(String binding, Until... screenConditions) {
    String previousScreenId = this.screenId();
    this.pressBinding(binding);

    return this.awaitScreenChange(previousScreenId, this.waitTimeout, screenConditions);
  }

  public void lookAt(int x, int y, int z) {
    this.camera()
        .look(
            Parameters.of()
                .with(
                    PARAM_LOOK_AT,
                    Parameters.of().with(PARAM_X, x).with(PARAM_Y, y).with(PARAM_Z, z)));
    this.await(Until.targetBlockAt(x, y, z));
  }

  public void useHeldItem() {
    this.input()
        .mouseButton(Parameters.of(PARAM_BUTTON, BUTTON_RIGHT).with(PARAM_ACTION, ACTION_CLICK));
  }

  public void useOnBlock(int x, int y, int z) {
    this.lookAt(x, y, z);
    this.useHeldItem();
  }

  public JsonValue openBlockScreen(int x, int y, int z, Until... screenConditions) {
    String previousScreenId = this.screenId();
    this.useOnBlock(x, y, z);

    return this.awaitScreenChange(previousScreenId, this.waitTimeout, screenConditions);
  }

  public void teleport(double x, double y, double z) {
    boolean applied =
        this.control()
            .playerTeleport(Parameters.of().with(PARAM_X, x).with(PARAM_Y, y).with(PARAM_Z, z))
            .applied();
    if (!applied) {
      throw new IllegalStateException(
          "The server refused to move the player to " + x + ", " + y + ", " + z + ".");
    }

    this.await(Until.positionWithin(x, y, z, TELEPORT_RADIUS));
  }

  public Inventory inventory() {
    return this.state()
        .inventoryGet()
        .inventory()
        .orElseThrow(
            () -> new IllegalStateException("The client has no player inventory, load a world."));
  }

  public int giveItem(String item) {
    return this.giveItem(item, 1);
  }

  public int giveItem(String item, int count) {
    long countBefore = countOf(this.inventory(), item);
    boolean applied =
        this.control()
            .inventoryGive(Parameters.of(PARAM_ITEM, item).with(PARAM_COUNT, count))
            .applied();
    if (!applied) {
      throw new IllegalStateException("The server refused to give " + count + " " + item + ".");
    }

    long deadline = System.nanoTime() + this.waitTimeout.toNanos();
    do {
      Inventory inventory = this.inventory();
      if (countOf(inventory, item) > countBefore) {
        return (int) stacksOf(inventory, item).get(0).slot();
      }

      this.sleep(LOCATOR_POLL_INTERVAL);
    } while (System.nanoTime() < deadline);

    throw new IllegalStateException(
        count
            + " "
            + item
            + " did not arrive in the inventory within "
            + this.waitTimeout.toMillis()
            + " ms, a full inventory drops them at the player.");
  }

  public int equip(String item) {
    int slot =
        stacksOf(this.inventory(), item).stream()
            .mapToInt(stack -> (int) stack.slot())
            .filter(stackSlot -> stackSlot < HOTBAR_SIZE)
            .findFirst()
            .orElseGet(() -> this.giveItem(item));
    if (slot >= HOTBAR_SIZE) {
      throw new IllegalStateException(
          item + " landed in inventory slot " + slot + ", free a hotbar slot to equip it.");
    }

    this.control().hotbarSelect(Parameters.of().with(PARAM_SLOT, slot));
    this.await(Until.hotbarSlot(slot));

    return slot;
  }

  public JsonValue run(String command) {
    return this.run(command, Parameters.of());
  }

  public JsonValue run(String command, Parameters parameters) {
    return this.send(command, parameters, this.requestTimeout);
  }

  private JsonValue send(String command, Parameters parameters, Duration timeout) {
    CommandFailedException rateLimited = null;
    for (int attempt = 0; attempt < RATE_LIMIT_ATTEMPT_COUNT; attempt++) {
      try {
        return this.connection().send(command, parameters, timeout);
      } catch (CommandFailedException e) {
        if (e.errorCode().orElse(null) != ApiErrorCode.RATE_LIMITED) {
          throw e;
        }

        rateLimited = e;
        this.sleep(RATE_LIMIT_BACKOFF);
      }
    }

    throw rateLimited;
  }

  public JsonValue await(Until... conditions) {
    return this.await(this.waitTimeout, conditions);
  }

  public JsonValue await(Duration timeout, Until... conditions) {
    return this.wait(PARAM_ALL, timeout, conditions);
  }

  public JsonValue awaitAny(Until... conditions) {
    return this.awaitAny(this.waitTimeout, conditions);
  }

  public JsonValue awaitAny(Duration timeout, Until... conditions) {
    return this.wait(PARAM_ANY, timeout, conditions);
  }

  public AssertStateResult assertState(Until... conditions) {
    return this.assertState(PARAM_ALL, conditions);
  }

  public AssertStateResult assertAnyState(Until... conditions) {
    return this.assertState(PARAM_ANY, conditions);
  }

  public StateCheckResult checkState(Until... conditions) {
    return this.checkState(PARAM_ALL, conditions);
  }

  public StateCheckResult checkAnyState(Until... conditions) {
    return this.checkState(PARAM_ANY, conditions);
  }

  public List<String> layoutIssues() {
    return this.layoutIssuesOf(Until.layoutClean());
  }

  public void assertLayoutClean() {
    this.assertState(Until.layoutClean());
  }

  public List<String> layoutIssues(List<String> checks, List<String> ignoredWidgetIds) {
    return this.layoutIssuesOf(Until.layoutClean(checks, ignoredWidgetIds));
  }

  private List<String> layoutIssuesOf(Until layoutCondition) {
    return this.checkState(layoutCondition).failures().stream()
        .flatMap(outcome -> outcome.actual().lines())
        .toList();
  }

  public void assertLayoutClean(List<String> checks, List<String> ignoredWidgetIds) {
    this.assertState(Until.layoutClean(checks, ignoredWidgetIds));
  }

  public void assertNever(Duration duration, Until... violations) {
    JsonValue result;
    try {
      result = this.waitInSlices(PARAM_ANY, duration, violations);
    } catch (ConditionNotMetException e) {
      return;
    }

    throw new AssertionError(
        "Expected none of "
            + Stream.of(violations)
                .map(violation -> violation.condition().toJson())
                .collect(Collectors.joining(", ", "[", "]"))
            + " to hold for "
            + duration.toMillis()
            + " ms, but one held after "
            + result.find(RESULT_ELAPSED_MILLIS).map(JsonValue::asLong).orElse(-1L)
            + " ms on screen "
            + this.screenId()
            + ".");
  }

  public JsonValue screen() {
    return this.guiState().find(RESULT_SCREEN).orElse(JsonValue.EMPTY);
  }

  public String screenId() {
    return openScreenId(this.screen()).orElse(Until.NO_SCREEN_ID);
  }

  public JsonValue guiState() {
    return this.run(COMMAND_STATE_GUI);
  }

  public List<JsonValue> widgets() {
    return this.guiState().list(RESULT_WIDGETS);
  }

  public List<JsonValue> slots() {
    return this.guiState().list(RESULT_SLOTS);
  }

  public Optional<JsonValue> findWidget(By locator) {
    return this.selectFrom(this.guiState(), locator);
  }

  public List<JsonValue> findWidgets(By locator) {
    return this.widgets().stream().filter(locator::matches).toList();
  }

  public JsonValue widget(By locator) {
    return this.widget(locator, this.waitTimeout);
  }

  public JsonValue widget(By locator, Duration timeout) {
    return this.locate(locator, timeout).widget();
  }

  public JsonValue awaitWidget(By locator, Predicate<JsonValue> condition) {
    return this.awaitWidget(locator, condition, this.waitTimeout);
  }

  public JsonValue awaitWidget(By locator, Predicate<JsonValue> condition, Duration timeout) {
    return this.locate(locator, condition, timeout).widget();
  }

  public boolean isEnabled(By locator) {
    return this.widget(locator).flag(FIELD_ENABLED);
  }

  public boolean isVisible(By locator) {
    return this.widget(locator).flag(FIELD_VISIBLE);
  }

  private LocatedWidget locate(By locator, Duration timeout) {
    return this.locate(locator, widget -> true, timeout);
  }

  private LocatedWidget locate(By locator, Predicate<JsonValue> condition, Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    JsonValue gui;
    do {
      gui = this.guiState();
      Optional<JsonValue> widget = this.selectFrom(gui, locator).filter(condition);
      if (widget.isPresent()) {
        return new LocatedWidget(gui, widget.get());
      }

      this.sleep(LOCATOR_POLL_INTERVAL);
    } while (System.nanoTime() < deadline);

    throw new WidgetNotFoundException(
        locator,
        timeout,
        gui.find(RESULT_SCREEN).orElse(JsonValue.EMPTY),
        gui.list(RESULT_WIDGETS));
  }

  public Entity awaitEntity(Parameters query, Predicate<Entity> condition) {
    return this.awaitEntity(query, condition, this.waitTimeout);
  }

  public Entity awaitEntity(Parameters query, Predicate<Entity> condition, Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    List<Entity> entities;
    do {
      entities = this.state().entitiesGet(query).entities();
      Optional<Entity> match = entities.stream().filter(condition).findFirst();
      if (match.isPresent()) {
        return match.get();
      }

      this.sleep(LOCATOR_POLL_INTERVAL);
    } while (System.nanoTime() < deadline);

    throw new EntityNotFoundException(query, timeout, entities);
  }

  public void click(By locator) {
    this.click(locator, null);
  }

  public void click(By locator, String expectedScreenId) {
    Parameters parameters = this.targetOf(locator);
    this.run(
        COMMAND_GUI_CLICK,
        expectedScreenId == null
            ? parameters
            : parameters.with(PARAM_EXPECT_SCREEN, expectedScreenId));
  }

  public JsonValue clickAndAwaitScreen(By locator) {
    return this.clickAndAwaitScreen(locator, this.waitTimeout);
  }

  public JsonValue clickAndAwaitScreen(By locator, Duration timeout) {
    String previousScreenId = this.screenId();
    this.click(locator);

    return this.awaitScreenChange(previousScreenId, timeout);
  }

  public JsonValue clickAndAwait(By locator, Until... effects) {
    return this.clickAndAwait(locator, this.waitTimeout, effects);
  }

  public JsonValue clickAndAwait(By locator, Duration timeout, Until... effects) {
    if (effects.length == 0) {
      throw new IllegalArgumentException(
          "clickAndAwait needs at least one condition, use click without one.");
    }

    this.click(locator);

    return this.await(timeout, effects);
  }

  private JsonValue awaitScreenChange(
      String previousScreenId, Duration timeout, Until... screenConditions) {
    Until[] conditions =
        Stream.concat(
                Stream.of(Until.screenNot(previousScreenId), Until.screenNot(Until.NO_SCREEN_ID)),
                Stream.of(screenConditions))
            .toArray(Until[]::new);

    return this.await(timeout, conditions);
  }

  public void hover(By locator) {
    this.run(COMMAND_GUI_HOVER, this.targetOf(locator));
  }

  public void type(By locator, String text) {
    this.run(COMMAND_GUI_TYPE, this.targetOf(locator).with(PARAM_TEXT, text));
  }

  public void type(By locator, String text, boolean clear) {
    this.run(
        COMMAND_GUI_TYPE, this.targetOf(locator).with(PARAM_TEXT, text).with(PARAM_CLEAR, clear));
  }

  public void closeScreen() {
    this.run(COMMAND_GUI_CLOSE);
  }

  public Screenshot screenshot() {
    return this.screenshot(Parameters.of());
  }

  public Screenshot screenshot(Parameters parameters) {
    CaptureScreenshotResult result =
        CaptureScreenshotResult.from(this.run(CaptureApi.COMMAND_SCREENSHOT, parameters));

    return new Screenshot(result, this.imageBytesOf(result));
  }

  public Path saveScreenshot() {
    return this.saveScreenshot("");
  }

  public Path saveScreenshot(String label) {
    return this.saveScreenshot(label, this.sessionSetup.screenshotOptions());
  }

  public Path saveScreenshot(String label, ScreenshotOptions options) {
    return this.saveScreenshot(label, this.screenshotParameters(options));
  }

  public String retainFrame() {
    return this.retainFrame(this.sessionSetup.screenshotOptions());
  }

  public String retainFrame(ScreenshotOptions options) {
    CaptureImage image =
        CaptureScreenshotResult.from(
                this.run(
                    CaptureApi.COMMAND_SCREENSHOT,
                    this.screenshotParameters(options).with(PARAM_TRANSFER, TRANSFER_RETAIN)))
            .image();

    return image
        .frameId()
        .orElseThrow(
            () -> new IllegalStateException("The retained frame carries no frame id: " + image));
  }

  public CaptureCompareResult compare(String baselineFrameId) {
    return this.compare(baselineFrameId, CompareOptions.DEFAULT);
  }

  public CaptureCompareResult compare(String baselineFrameId, CompareOptions options) {
    return this.capture().compare(CaptureParameters.compare(baselineFrameId, options));
  }

  private Parameters screenshotParameters(ScreenshotOptions options) {
    if (options.parksCursor()) {
      this.parkCursor();
    }

    return CaptureParameters.screenshot(options);
  }

  public Path saveScreenshot(String label, Parameters parameters) {
    Objects.requireNonNull(label, "label");

    Path screenshotFile =
        this.saveScreenshot(
            label,
            this.screenshot(
                parameters.with(PARAM_FORMAT, FORMAT_PNG).with(PARAM_TRANSFER, TRANSFER_BINARY)));
    this.sessionSetup
        .screenshotLayoutChecks()
        .ifPresent(checks -> this.recordLayoutIssues(screenshotFile, checks));

    return screenshotFile;
  }

  private void parkCursor() {
    if (Until.NO_SCREEN_ID.equals(this.screenId())) {
      return;
    }

    this.input()
        .mouseMove(
            Parameters.of(PARAM_MODE, MOUSE_MODE_ABSOLUTE).with(PARAM_X, 0L).with(PARAM_Y, 0L));
    this.await(Until.ticksElapsed(CURSOR_PARK_TICKS));
  }

  private void recordLayoutIssues(Path screenshotFile, List<String> checks) {
    try {
      List<String> issues = this.layoutIssues(checks, List.of());
      if (issues.isEmpty()) {
        return;
      }

      List<String> lines = new ArrayList<>();
      lines.add(
          this.screenshotDirectory().relativize(screenshotFile).toString().replace('\\', '/'));
      issues.forEach(issue -> lines.add("  " + issue));
      Files.write(
          this.screenshotDirectory().resolve(LAYOUT_ISSUES_FILE_NAME),
          lines,
          StandardCharsets.UTF_8,
          StandardOpenOption.CREATE,
          StandardOpenOption.APPEND);
    } catch (IOException | RuntimeException e) {
      log.log(
          System.Logger.Level.WARNING, "Unable to record layout issues of " + screenshotFile, e);
    }
  }

  public Path saveScreenshot(String label, Screenshot screenshot) {
    Objects.requireNonNull(label, "label");
    if (!FORMAT_PNG.equals(screenshot.format())) {
      throw new IllegalArgumentException(
          "saveScreenshot writes PNG files only, take the screenshot with format "
              + FORMAT_PNG
              + " instead of "
              + screenshot.format()
              + ".");
    }

    TestIdentity test = this.currentTest();
    byte[] imageBytes =
        PngTextMetadata.withText(
            screenshot.imageBytes(),
            ScreenshotMetadata.of(
                this.clientStatus(), screenshot.result(), this.suiteName, test, label));

    return new Screenshot(screenshot.result(), imageBytes)
        .writeTo(this.screenshotFiles.next(test, label));
  }

  public Screenshot itemRender(String item, int size) {
    CaptureItemResult itemResult =
        CaptureItemResult.from(
            this.run(
                CaptureApi.COMMAND_ITEM,
                Parameters.of()
                    .with(PARAM_ITEM, Objects.requireNonNull(item, "item"))
                    .with(PARAM_SIZE, size)
                    .with(PARAM_TRANSFER, TRANSFER_BINARY)));
    CaptureScreenshotResult result =
        new CaptureScreenshotResult(
            itemResult.sequence(),
            itemResult.gameTick(),
            itemResult.capturedAt(),
            itemResult.image(),
            itemResult.window(),
            itemResult.screen());

    return new Screenshot(result, this.imageBytesOf(result));
  }

  public Path saveItemRender(String label, String item, int size) {
    Objects.requireNonNull(label, "label");

    return this.saveScreenshot(label, this.itemRender(item, size));
  }

  public Path screenshotDirectory() {
    return this.screenshotFiles.directory();
  }

  private StatusGetResult clientStatus() {
    StatusGetResult status = this.clientStatus;
    if (status == null) {
      status = this.api.status().get();
      this.clientStatus = status;
    }

    return status;
  }

  private byte[] imageBytesOf(CaptureScreenshotResult result) {
    CaptureImage image = result.image();
    if (image.base64().isPresent()) {
      return Base64.getDecoder().decode(image.base64().orElseThrow());
    }

    String frameId =
        image
            .frameId()
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "The screenshot answer carries neither image bytes nor a frame id: "
                            + result));

    return this.connection().binaryFrame(frameId, this.requestTimeout).imageBytes();
  }

  public void onEvent(Consumer<RuntimeEvent> listener) {
    this.connection().addEventListener(listener);
  }

  public void removeEventListener(Consumer<RuntimeEvent> listener) {
    this.connection().removeEventListener(listener);
  }

  public EventRecorder record() {
    return new EventRecorder(this, this.waitTimeout);
  }

  public JsonValue subscribe(String... events) {
    return this.run(
        COMMAND_EVENTS_SUBSCRIBE, Parameters.of().withStrings(PARAM_EVENTS, List.of(events)));
  }

  public JsonValue unsubscribe(String... events) {
    return this.run(
        COMMAND_EVENTS_UNSUBSCRIBE, Parameters.of().withStrings(PARAM_EVENTS, List.of(events)));
  }

  public JsonValue status() {
    return this.httpClient().status();
  }

  public JsonValue contract() {
    return this.httpClient().contract();
  }

  public Path downloadEvidence(String relativePath, Path target) {
    return this.httpClient().downloadEvidence(relativePath, target);
  }

  public Path evidence(String reportedPath) {
    return this.gameDirectory()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "The session file names no game directory, read "
                        + reportedPath
                        + " over downloadEvidence instead."))
        .resolve(reportedPath);
  }

  public Optional<Path> gameDirectory() {
    return Optional.ofNullable(this.session().directories().game());
  }

  public void quit() {
    try {
      this.run(COMMAND_CLIENT_QUIT);
    } catch (ConnectionClosedException e) {
      this.acceptClosedConnectionOnQuit();
    }
  }

  @Override
  public void close() {
    if (this.connection == null) {
      return;
    }

    try {
      if (this.quitOnClose && this.isOpen()) {
        this.quit();
      }
    } finally {
      try {
        this.connection.close();
      } finally {
        if (this.process != null) {
          this.process.stop(this.shutdownTimeout);
        }
        this.connection = null;
        this.httpClient = null;
        this.process = null;
        this.clientStatus = null;
      }
    }
  }

  private void acceptClosedConnectionOnQuit() {
    this.discovery()
        .shutdown()
        .filter(SessionShutdown::requested)
        .orElseThrow(
            () ->
                new ConnectionClosedException(
                    "The client dropped the connection without writing "
                        + SessionShutdown.FILE_NAME
                        + "."));
  }

  private Optional<JsonValue> selectFrom(JsonValue gui, By locator) {
    return locator
        .selectFrom(gui.list(RESULT_WIDGETS))
        .or(() -> locator.selectFrom(gui.list(RESULT_SLOTS)));
  }

  private List<JsonValue> matchesOf(JsonValue gui, By locator) {
    List<JsonValue> widgets = gui.list(RESULT_WIDGETS).stream().filter(locator::matches).toList();
    if (!widgets.isEmpty()) {
      return widgets;
    }

    return gui.list(RESULT_SLOTS).stream().filter(locator::matches).toList();
  }

  private Parameters targetOf(By locator) {
    LocatedWidget located = this.locate(locator, this.waitTimeout);
    JsonValue screen = located.gui().find(RESULT_SCREEN).orElse(JsonValue.EMPTY);
    if (!locator.acceptsSeveralMatches()) {
      List<JsonValue> matches = this.matchesOf(located.gui(), locator);
      if (matches.size() > 1) {
        throw new AmbiguousWidgetException(locator, screen, matches);
      }
    }

    Parameters parameters = Parameters.of().with(PARAM_TARGET, resolve(locator, located.widget()));

    return openScreenId(screen)
        .map(screenId -> parameters.with(PARAM_ON_SCREEN, screenId))
        .orElse(parameters);
  }

  private AssertStateResult assertState(String mode, Until... conditions) {
    if (conditions.length == 0) {
      throw new IllegalArgumentException("An assertion needs at least one condition.");
    }

    return AssertStateResult.from(
        this.run(
            COMMAND_ASSERT_STATE,
            Parameters.of()
                .withObjects(mode, Stream.of(conditions).map(Until::condition).toList())));
  }

  private StateCheckResult checkState(String mode, Until... conditions) {
    try {
      return StateCheckResult.of(this.assertState(mode, conditions));
    } catch (CommandFailedException e) {
      if (e.errorCode().filter(ApiErrorCode.ASSERTION_FAILED::equals).isEmpty()) {
        throw e;
      }

      return StateCheckResult.of(AssertionFailure.from(e.data()));
    }
  }

  private JsonValue wait(String mode, Duration timeout, Until... conditions) {
    try {
      return this.waitInSlices(mode, timeout, conditions);
    } catch (ConditionNotMetException e) {
      throw this.withObservation(e, conditions);
    }
  }

  private ConditionNotMetException withObservation(
      ConditionNotMetException notMet, Until... conditions) {
    Until[] observable =
        Stream.of(conditions)
            .filter(condition -> !condition.countsFromTheRequest())
            .toArray(Until[]::new);
    if (observable.length == 0 || !this.isOpen()) {
      return notMet;
    }

    try {
      return notMet.withObservation(
          this.checkState(PARAM_ALL, observable).conditions(), this.screenIdOrUnknown());
    } catch (RuntimeException e) {
      notMet.addSuppressed(e);
      return notMet;
    }
  }

  private JsonValue waitInSlices(String mode, Duration timeout, Until... conditions) {
    if (conditions.length == 0) {
      throw new IllegalArgumentException("A wait needs at least one condition.");
    }

    long sliceMillis = this.maxWaitTimeoutMillis();
    if (timeout.toMillis() <= sliceMillis) {
      return this.waitOnce(mode, timeout, conditions);
    }

    requireRepeatable(conditions, sliceMillis);

    long deadline = System.nanoTime() + timeout.toNanos();
    long remainingMillis = timeout.toMillis();
    ConditionNotMetException notMet = null;
    while (remainingMillis > 0L) {
      Duration slice = Duration.ofMillis(Math.min(remainingMillis, sliceMillis));
      try {
        return this.waitOnce(mode, slice, conditions);
      } catch (ConditionNotMetException e) {
        notMet = e;
      }

      remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
    }

    throw new ConditionNotMetException(
        mode, List.of(conditions), timeout, notMet.result(), notMet.getCause());
  }

  private long maxWaitTimeoutMillis() {
    return this.clientStatus().limits().maxWaitTimeoutMillis();
  }

  private JsonValue waitOnce(String mode, Duration timeout, Until... conditions) {
    Parameters parameters =
        Parameters.of()
            .withObjects(mode, Stream.of(conditions).map(Until::condition).toList())
            .with(PARAM_TIMEOUT_MILLIS, timeout.toMillis());
    JsonValue result;
    try {
      result = this.send(COMMAND_WAIT_UNTIL, parameters, timeout.plus(this.requestTimeout));
    } catch (CommandFailedException e) {
      if (e.errorCode().orElse(null) != ApiErrorCode.TIMEOUT) {
        throw e;
      }

      throw new ConditionNotMetException(mode, List.of(conditions), timeout, e.data(), e);
    }

    if (!result.flag(RESULT_SATISFIED)) {
      throw new ConditionNotMetException(mode, List.of(conditions), timeout, result);
    }

    return result;
  }

  private void sleep(Duration interval) {
    try {
      Thread.sleep(interval.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the client.", e);
    }
  }

  public interface HeldInput extends AutoCloseable {

    @Override
    void close();
  }

  private record LocatedWidget(JsonValue gui, JsonValue widget) {}
}
