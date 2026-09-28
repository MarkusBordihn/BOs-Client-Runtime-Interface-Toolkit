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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.BrowserApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CameraApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CaptureApi;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertStateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ClientProcess;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.ConnectionClosedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeConnection;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeHttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class GameClient implements AutoCloseable {

  public static final String COMMAND_STATE_GUI = "state.gui.get";
  public static final String COMMAND_GUI_CLICK = "gui.click";
  public static final String COMMAND_GUI_HOVER = "gui.hover";
  public static final String COMMAND_GUI_TYPE = "gui.type";
  public static final String COMMAND_GUI_CLOSE = "gui.close";
  public static final String COMMAND_WAIT_UNTIL = "wait.until";
  public static final String COMMAND_ASSERT_STATE = "assert.state";
  public static final String COMMAND_CLIENT_QUIT = "client.quit";
  public static final String COMMAND_EVENTS_SUBSCRIBE = "events.subscribe";
  public static final String COMMAND_EVENTS_UNSUBSCRIBE = "events.unsubscribe";

  private static final String PARAM_ALL = "all";
  private static final String PARAM_ANY = "any";
  private static final String PARAM_TARGET = "target";
  private static final String PARAM_TIMEOUT_MILLIS = "timeoutMillis";
  private static final String PARAM_EXPECT_SCREEN = "expectScreen";
  private static final String PARAM_ON_SCREEN = "onScreen";
  private static final String PARAM_EVENTS = "events";
  private static final String PARAM_TEXT = "text";
  private static final String PARAM_CLEAR = "clear";
  private static final String RESULT_WIDGETS = "widgets";
  private static final String RESULT_SLOTS = "slots";
  private static final String RESULT_SCREEN = "screen";
  private static final String RESULT_SCREEN_OPEN = "open";
  private static final String RESULT_SATISFIED = "satisfied";
  private static final Duration LOCATOR_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration RATE_LIMIT_BACKOFF = Duration.ofMillis(100);
  private static final int RATE_LIMIT_ATTEMPT_COUNT = 20;
  private static final String NOT_CONNECTED =
      "The client is not connected yet. Register the GameClientExtension as a static field, so"
          + " JUnit connects it before the first test, or call start() on a GameClientBuilder.";

  private final GameClientBuilder builder;
  private final Duration requestTimeout;
  private final Duration waitTimeout;
  private final Duration shutdownTimeout;
  private final boolean quitOnClose;
  private final Api api;
  private final AtomicLong maxWaitTimeoutMillis = new AtomicLong();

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
  }

  private GameClient(
      SessionFile session,
      SessionDiscovery discovery,
      RuntimeConnection connection,
      Duration requestTimeout,
      Duration waitTimeout,
      Duration shutdownTimeout) {
    this.builder = null;
    this.requestTimeout = requestTimeout;
    this.waitTimeout = waitTimeout;
    this.shutdownTimeout = shutdownTimeout;
    this.quitOnClose = false;
    this.api = new Api(this);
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
        this.shutdownTimeout);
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

  public JsonValue screen() {
    return this.guiState().find(RESULT_SCREEN).orElse(JsonValue.EMPTY);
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

  private LocatedWidget locate(By locator, Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    JsonValue gui = JsonValue.EMPTY;
    do {
      gui = this.guiState();
      Optional<JsonValue> widget = this.selectFrom(gui, locator);
      if (widget.isPresent()) {
        return new LocatedWidget(gui, widget.get());
      }

      this.sleep(LOCATOR_POLL_INTERVAL);
    } while (System.nanoTime() < deadline);

    throw new WidgetNotFoundException(
        locator, timeout, gui.find(RESULT_SCREEN).orElse(JsonValue.EMPTY));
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
    Path gameDirectory = this.session().directories().game();
    if (gameDirectory == null) {
      throw new IllegalStateException(
          "The session file names no game directory, read "
              + reportedPath
              + " over downloadEvidence instead.");
    }

    return gameDirectory.resolve(reportedPath);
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

    if (this.quitOnClose && this.isOpen()) {
      this.quit();
    }

    this.connection.close();
    if (this.process != null) {
      this.process.stop(this.shutdownTimeout);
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
    boolean screenOpen = screen.find(RESULT_SCREEN_OPEN).map(JsonValue::asBoolean).orElse(false);
    if (!screenOpen) {
      return parameters;
    }

    return screen
        .optionalString(By.FIELD_ID)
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

  private JsonValue wait(String mode, Duration timeout, Until... conditions) {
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
    long published = this.maxWaitTimeoutMillis.get();
    if (published > 0L) {
      return published;
    }

    published = this.api.status().get().limits().maxWaitTimeoutMillis();
    this.maxWaitTimeoutMillis.set(published);

    return published;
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

  private record LocatedWidget(JsonValue gui, JsonValue widget) {}
}
