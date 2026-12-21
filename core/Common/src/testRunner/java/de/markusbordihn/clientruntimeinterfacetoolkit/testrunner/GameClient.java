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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ChatApi;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ResourcesApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StateApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.WaitApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.WindowApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.WorldApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.BlockFace;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.EntitySpawn;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SceneReset;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenshotOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SessionSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.StateCheckResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WalkOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Weather;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertStateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureCompareResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureComparison;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureItemResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlCommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlEntityClearResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlEntitySpawnResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerWalkResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldDataResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldResetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldStructurePlaceResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldStructureSaveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Entity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.EntityBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputMouseButtonResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Inventory;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Movement;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettingsSetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateServerPlayerCanBreakResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Target;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WorldCreateResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.PngTextMetadata;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotFiles;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotMetadata;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotOverview;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.ClientHealthWatch;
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
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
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
  private static final String PARAM_ADDRESS = "address";
  private static final String PARAM_LEVEL_ID = "levelId";
  private static final String MULTIPLAYER_CONNECTION = "MULTIPLAYER";
  private static final String PARAM_GAME_RULES = "gameRules";
  private static final String PARAM_KEYS = "keys";
  private static final String PARAM_KEY = "key";
  private static final String PARAM_BINDING = "binding";
  private static final String PARAM_ACTION = "action";
  private static final String PARAM_BUTTON = "button";
  private static final String PARAM_MODE = "mode";
  private static final String PARAM_LOOK_AT = "lookAt";
  private static final String PARAM_FACE = "face";
  private static final String PARAM_POINTS = "points";
  private static final String PARAM_MODIFIERS = "modifiers";
  private static final String PARAM_RECORD_FAILURE = "recordFailure";
  private static final String MODIFIER_SHIFT = "shift";
  private static final String PARAM_YAW = "yaw";
  private static final String PARAM_PITCH = "pitch";
  private static final String PARAM_X = "x";
  private static final String PARAM_Y = "y";
  private static final String PARAM_Z = "z";
  private static final String PARAM_FROM = "from";
  private static final String PARAM_TO = "to";
  private static final String PARAM_BLOCK = "block";
  private static final String PARAM_TYPE = "type";
  private static final String PARAM_RADIUS = "radius";
  private static final String PARAM_NO_AI = "noAi";
  private static final String PARAM_NBT = "nbt";
  private static final String PARAM_ARGUMENTS = "arguments";
  private static final String PARAM_UUID = "uuid";
  private static final String PARAM_STRUCTURE = "structure";
  private static final String PARAM_POSITION = "position";
  private static final String PARAM_ROTATION = "rotation";
  private static final String PARAM_MIRROR = "mirror";
  private static final String PARAM_DAY_TIME = "dayTime";
  private static final String PARAM_GAME_MODE = "gameMode";
  private static final String PARAM_OBJECTIVE = "objective";
  private static final String PARAM_DISPLAY_NAME = "displayName";
  private static final String PARAM_VALUE = "value";
  private static final String PARAM_COLOR = "color";
  private static final String PARAM_WEATHER = "weather";
  private static final String RENDER_SETTING_CHAT = "chat";
  private static final String SCOREBOARD_ADD = "add";
  private static final String SCOREBOARD_REMOVE = "remove";
  private static final String SCOREBOARD_SET = "set";
  private static final String SCOREBOARD_RESET = "reset";
  private static final String SCOREBOARD_JOIN = "join";
  private static final String SCOREBOARD_LEAVE = "leave";
  private static final String PARAM_LOOK_AT_POINT = "lookAtPoint";
  private static final String PARAM_WINDOW_STATE = "state";
  private static final long TICKS_PER_DAY = 24000L;
  private static final long DAY_TIME_SYNC_TOLERANCE_TICKS = 100L;
  private static final String GENERATED_STRUCTURE_NAMESPACE = "client_test";
  private static final int GENERATED_STRUCTURE_HASH_LENGTH = 16;
  private static final String BLOCK_AIR = "minecraft:air";
  private static final String GAME_RULE_SEND_COMMAND_FEEDBACK = "send_command_feedback";
  private static final String GAME_RULE_DO_MOB_SPAWNING = "spawn_mobs";
  private static final String NATURAL_SPAWNING_OFF_NOTE =
      "Client test worlds turn natural mob spawning off ("
          + GAME_RULE_DO_MOB_SPAWNING
          + "=false). Spawn the entity in the test, or turn it back on with"
          + " WorldSetup.withGameRule(\""
          + GAME_RULE_DO_MOB_SPAWNING
          + "\", true).";
  private static final String TERRAIN_LOADING_SCREEN_ID = "minecraft:receiving_level";
  private static final String DEATH_SCREEN_ID = "minecraft:death";
  private static final By RESPAWN_BUTTON = By.translationKey("deathScreen.respawn");
  private static final double ALIVE_HEALTH = 0.01d;
  private static final int PLAYER_INVENTORY_MENU_SLOTS = 36;
  private static final long AIM_CHECK_TICKS = 10L;
  private static final int AIM_CHECKS_OF_THE_SAME_OBSTACLE = 3;
  private static final String ACTION_TAP = "tap";
  private static final String ACTION_PRESS = "press";
  private static final String ACTION_RELEASE = "release";
  private static final String ACTION_CLICK = "click";
  private static final String BUTTON_RIGHT = "right";
  private static final String BUTTON_LEFT = "left";
  private static final String PARAM_HOLD_TICKS = "holdTicks";
  private static final String TARGET_KIND_ENTITY = "entity";
  private static final int ATTACK_ENTITY_SEARCH_RADIUS_BLOCKS = 16;
  private static final long MILLIS_PER_TICK = 50L;
  private static final String MODE_ABSOLUTE = "absolute";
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
  private static final String RESULT_SEQUENCE = "sequence";
  private static final String RESULT_MATCHED = "matched";
  private static final String RESULT_ELAPSED_MILLIS = "elapsedMillis";
  private static final String FIELD_ENABLED = "enabled";
  private static final String FIELD_VISIBLE = "visible";
  private static final Duration LOCATOR_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration RATE_LIMIT_BACKOFF = Duration.ofMillis(100);
  private static final String RATE_LIMIT_RETRY_AFTER_MILLIS = "retryAfterMillis";
  private static final List<String> INPUT_COMMAND_PREFIXES = List.of("input.", "gui.", "camera.");
  private static final Set<String> INPUT_COMMANDS =
      Set.of("control.player.move", "control.player.walk", "control.hotbar.select");
  private static final int RATE_LIMIT_ATTEMPT_COUNT = 20;
  private static final int MAXIMUM_STACKED_SCREENS = 16;
  private static final Set<ApiErrorCode> RESET_TOLERATED_ERRORS =
      Set.of(ApiErrorCode.CAPABILITY_UNAVAILABLE, ApiErrorCode.TIMEOUT);
  private static final int HOTBAR_SIZE = 9;
  private static final int FULL_FOOD_LEVEL = 20;
  private static final String DEFAULT_NAMESPACE = "minecraft:";
  private static final String ITEM_ENTITY_TYPE = "minecraft:item";
  private static final int CLIENT_ENTITY_MAXIMUM_RADIUS = 32;
  private static final int PLAYER_HEIGHT_MARGIN = 2;
  private static final double TELEPORT_RADIUS = 1.0;
  private static final long CURSOR_PARK_TICKS = 2L;
  private static final String NOT_CONNECTED =
      "The client is not connected yet. Register the GameClientExtension as a static field, so"
          + " JUnit connects it before the first test, or call start() on a GameClientBuilder.";

  private static final System.Logger log = System.getLogger(GameClient.class.getName());
  private static final AtomicBoolean naturalSpawningNoteGiven = new AtomicBoolean();

  private static volatile CreatedWorld lastCreatedWorld;
  private static volatile SettledPosition firstSettledPosition;
  private static volatile boolean naturalSpawningOffByDefault;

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
  private final Set<String> changedRenderSettings = ConcurrentHashMap.newKeySet();
  private final WorldFixtures worldFixtures = new WorldFixtures();
  private final AtomicInteger requestCount = new AtomicInteger();
  private final AtomicInteger rateLimitedRetryCount = new AtomicInteger();
  private final AtomicBoolean inputSentSinceRelease = new AtomicBoolean(true);

  // Parallel test methods each run their callbacks and body on one thread, the fallback serves
  // every other thread and the session label.
  private final ThreadLocal<TestIdentity> testOfThread = new ThreadLocal<>();
  private volatile TestIdentity latestTest = TestIdentity.UNNAMED;
  private volatile StatusGetResult clientStatus;
  private volatile Set<String> offeredCommands = Set.of();
  private volatile String lastSessionLabel;
  private volatile boolean sessionLabelRefusalLogged;

  private volatile SessionFile session;
  private volatile SessionDiscovery discovery;
  private volatile RuntimeConnection connection;
  private volatile RuntimeHttpClient httpClient;
  private volatile ClientProcess process;
  private volatile ClientHealthWatch healthWatch;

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
    this.connect(session, discovery, connection, null, null);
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

  private static Parameters positionOf(int x, int y, int z) {
    return Parameters.of().with(PARAM_X, x).with(PARAM_Y, y).with(PARAM_Z, z);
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

  private static boolean mayDeliverInput(String command) {
    return !Api.COMMANDS.contains(command)
        || INPUT_COMMANDS.contains(command)
        || INPUT_COMMAND_PREFIXES.stream().anyMatch(command::startsWith);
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

  private static long countInSlot(Inventory inventory, String item, long slot) {
    return stacksOf(inventory, item).stream()
        .filter(stack -> stack.slot() == slot)
        .mapToLong(ItemStack::count)
        .sum();
  }

  private static String itemIdOf(String item) {
    int componentsStart = item.indexOf('[');

    return componentsStart < 0 ? item : item.substring(0, componentsStart);
  }

  private static Optional<String> openScreenId(JsonValue screen) {
    boolean screenOpen = screen.find(RESULT_SCREEN_OPEN).map(JsonValue::asBoolean).orElse(false);
    if (!screenOpen) {
      return Optional.empty();
    }

    return screen.optionalString(By.FIELD_ID);
  }

  private static void requireApplied(boolean applied, String refusedAction) {
    if (!applied) {
      throw new IllegalStateException("The server refused to " + refusedAction + ".");
    }
  }

  private static CommandFailedException withAllowlistHint(
      CommandFailedException failure, String command) {
    if (!failure.hasErrorCode(ApiErrorCode.POLICY_DENIED)) {
      return failure;
    }

    return failure.withHint(
        "If the command allowlist refused it, allow it with"
            + " GameClientBuilder.withAllowedCommands(\""
            + commandRootOf(command)
            + "\").");
  }

  private Runnable armCommandEffects(Until... effects) {
    if (effects.length > 0) {
      return this.armEffects(this.waitTimeout, effects)::get;
    }

    if (this.sessionSetup.commandSettleTicks() > 0) {
      return () -> this.await(Until.ticksElapsed(this.sessionSetup.commandSettleTicks()));
    }

    return () -> {};
  }

  private boolean armsBeforeTheRequest(Duration timeout, Until... effects) {
    return Stream.of(effects).anyMatch(Until::missesWhatHappensBeforeTheRequest)
        && timeout.toMillis() <= this.maxWaitTimeoutMillis();
  }

  private RuntimeException withArmedWaitCancelled(
      RuntimeException failure, Duration timeout, Until... effects) {
    if (this.armsBeforeTheRequest(timeout, effects)) {
      return this.withWaitCancelled(failure);
    }

    return failure;
  }

  private RuntimeException withWaitCancelled(RuntimeException failure) {
    try {
      this.api.waits().cancel();
    } catch (RuntimeException e) {
      failure.addSuppressed(e);
    }

    return failure;
  }

  private Supplier<JsonValue> armEffects(Duration timeout, Until... effects) {
    if (!this.armsBeforeTheRequest(timeout, effects)) {
      return () -> this.await(timeout, effects);
    }

    return this.armBeforeTheRequest(timeout, effects);
  }

  private Supplier<JsonValue> armBeforeTheRequest(Duration timeout, Until... effects) {
    if (timeout.toMillis() > this.maxWaitTimeoutMillis()) {
      return () -> this.await(timeout, effects);
    }

    Supplier<JsonValue> armedWait = this.submitWaitOnce(PARAM_ALL, timeout, effects);

    return () -> {
      try {
        return armedWait.get();
      } catch (ConditionNotMetException e) {
        throw this.withObservation(e, effects);
      }
    };
  }

  private static String structureNameOf(Path structureFile) {
    String fileName = structureFile.getFileName().toString();
    int extension = fileName.lastIndexOf('.');
    String baseName = extension > 0 ? fileName.substring(0, extension) : fileName;
    return baseName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
  }

  private static String contentHashOf(byte[] content) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
      return HexFormat.of().formatHex(digest).substring(0, GENERATED_STRUCTURE_HASH_LENGTH);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("The Java runtime offers no SHA-256.", e);
    }
  }

  private static <T> void cleanUpEach(List<T> fixtures, Consumer<T> cleanUp, String failure) {
    for (T fixture : fixtures) {
      try {
        cleanUp.accept(fixture);
      } catch (CommandFailedException | IllegalStateException e) {
        log.log(System.Logger.Level.WARNING, failure + " " + fixture, e);
      }
    }
  }

  private static List<Until> sceneClearedConditionsOf(SceneReset reset) {
    OptionalInt clientRadius = clientBoxRadiusInsideServerSphere(reset.radius());
    boolean keptEntitiesLookLikeRemovedOnes = !reset.keepTags().isEmpty();
    if (clientRadius.isEmpty() || keptEntitiesLookLikeRemovedOnes) {
      return List.of();
    }

    int radius = clientRadius.getAsInt();
    List<Until> conditions = new ArrayList<>();
    if (reset.entities() && reset.entityTypes().isEmpty() && reset.items()) {
      conditions.add(Until.entityAbsent(Parameters.of().with(PARAM_RADIUS, radius)));
      return conditions;
    }

    if (reset.entities()) {
      reset.entityTypes().stream()
          .map(GameClient::namespacedIdOf)
          .forEach(entityType -> conditions.add(entityTypeAbsent(entityType, radius)));
    }
    if (reset.items()) {
      conditions.add(entityTypeAbsent(ITEM_ENTITY_TYPE, radius));
    }

    return conditions;
  }

  private static Until entityTypeAbsent(String entityType, int radius) {
    return Until.entityAbsent(Parameters.of(PARAM_TYPE, entityType).with(PARAM_RADIUS, radius));
  }

  private static OptionalInt clientBoxRadiusInsideServerSphere(int serverSphereRadius) {
    int clientBoxRadius =
        Math.min(
            CLIENT_ENTITY_MAXIMUM_RADIUS,
            (int) Math.floor(serverSphereRadius / Math.sqrt(3.0)) - PLAYER_HEIGHT_MARGIN);

    return clientBoxRadius < 1 ? OptionalInt.empty() : OptionalInt.of(clientBoxRadius);
  }

  private static boolean isRestoredBy(SceneReset reset, Player player) {
    return (!reset.health() || player.vitals().health() >= player.vitals().maxHealth())
        && (!reset.food() || player.vitals().food() >= FULL_FOOD_LEVEL)
        && (!reset.fire() || !player.onFire())
        && (!reset.effects() || player.effects().isEmpty());
  }

  private static String namespacedIdOf(String id) {
    return id.indexOf(':') < 0 ? DEFAULT_NAMESPACE + id : id;
  }

  private static long occupiedSlotsOf(Inventory inventory) {
    return inventory.slots().stream().filter(stack -> stack.count() > 0).count();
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
        null,
        null);
  }

  void connect(
      SessionFile session,
      SessionDiscovery discovery,
      RuntimeConnection connection,
      ClientProcess process,
      Supplier<Optional<String>> clientFailure) {
    this.session = session;
    this.discovery = discovery;
    this.httpClient = new RuntimeHttpClient(session, this.requestTimeout);
    this.process = process;
    this.connection = connection;
    this.stopHealthWatch();
    if (clientFailure != null) {
      this.healthWatch =
          ClientHealthWatch.start(clientFailure, reason -> this.failConnection(connection, reason));
    }
    this.lastSessionLabel = null;
    this.sessionLabelRefusalLogged = false;
    this.inputSentSinceRelease.set(true);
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
    Set<String> offered =
        this.contract().list(CONTRACT_COMMANDS).stream()
            .map(command -> command.string(CONTRACT_COMMAND))
            .collect(Collectors.toUnmodifiableSet());
    this.offeredCommands = offered;
    List<String> missingCommands =
        Api.COMMANDS.stream().filter(command -> !offered.contains(command)).toList();
    if (missingCommands.isEmpty()) {
      return;
    }

    throw new IncompatibleClientException(
        "The client runs toolkit "
            + this.session.toolkitVersion()
            + ", which lacks "
            + String.join(", ", missingCommands)
            + ". The client holds an older build than this test runner: install the matching"
            + " version, or refresh a cached jar of a republished version (Fabric Loom:"
            + " --refresh-dependencies).");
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
    this.inputSentSinceRelease.set(true);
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

  void closeScreensAndReleaseInput() {
    if (!this.sessionSetup.resetsBetweenTests() || !this.isOpen()) {
      return;
    }

    runUnlessUnavailableOrBusy(this::respawnAndCloseAllScreens);
    if (this.inputSentSinceRelease.getAndSet(false)) {
      runUnlessUnavailableOrBusy(() -> this.control().releaseAll());
    }
  }

  void resetBetweenTests() {
    this.cleanUpFixtures();
    if (!this.sessionSetup.resetsBetweenTests() || !this.isOpen()) {
      return;
    }

    if (this.changedRenderSettings.isEmpty()) {
      runUnlessUnavailableOrBusy(this::pinSessionWorld);
      return;
    }

    this.resetChangedRenderSettings();
  }

  private void resetChangedRenderSettings() {
    List<String> changedKeys = List.copyOf(this.changedRenderSettings);
    this.changedRenderSettings.clear();
    runUnlessUnavailableOrBusy(
        () -> this.render().settingsReset(Parameters.of().withStrings(PARAM_KEYS, changedKeys)));
    this.sessionSetup
        .renderProfile()
        .ifPresent(profile -> runUnlessUnavailableOrBusy(() -> this.render().profile(profile)));
    runUnlessUnavailableOrBusy(this::applySessionRenderSettings);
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

  public RenderSettingsSetResult renderSettings(Parameters settings) {
    RenderSettingsSetResult result = this.render().settingsSet(settings);
    this.changedRenderSettings.addAll(settings.names());

    return result;
  }

  public ChatApi chat() {
    return this.api.chat();
  }

  public void clearChat() {
    this.chat().clear();
  }

  public TemporaryChange withChat(boolean show, boolean clearHistory) {
    Optional<Boolean> previousChat = this.render().settingsGet().settings().chat();
    boolean chatAlreadyChanged = this.changedRenderSettings.contains(RENDER_SETTING_CHAT);
    if (clearHistory) {
      this.clearChat();
    }
    this.renderSettings(Parameters.of().with(RENDER_SETTING_CHAT, show));
    return () -> {
      this.restoreChat(previousChat);
      if (!chatAlreadyChanged) {
        this.changedRenderSettings.remove(RENDER_SETTING_CHAT);
      }
    };
  }

  private void restoreChat(Optional<Boolean> previousChat) {
    if (previousChat.isPresent()) {
      this.render().settingsSet(Parameters.of().with(RENDER_SETTING_CHAT, previousChat.get()));
      return;
    }

    this.render()
        .settingsReset(Parameters.of().withStrings(PARAM_KEYS, List.of(RENDER_SETTING_CHAT)));
  }

  public ResourcesApi resources() {
    return this.api.resources();
  }

  public WindowApi window() {
    return this.api.window();
  }

  public WorldApi world() {
    return this.api.world();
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
    return this.requestCommand(
        command, () -> this.command().run(Parameters.of(PARAM_COMMAND, command)), effects);
  }

  public ControlCommandRunResult runCommandSilently(String command, Until... effects) {
    return this.requestCommand(
        command,
        () -> {
          ControlCommandRunResult result =
              this.control().commandRun(Parameters.of(PARAM_COMMAND, command));
          requireApplied(result.applied(), "run " + command);
          return result;
        },
        effects);
  }

  private <T> T requestCommand(String command, Supplier<T> request, Until... effects) {
    Runnable awaitEffects = this.armCommandEffects(effects);
    T result;
    try {
      result = request.get();
    } catch (CommandFailedException e) {
      throw this.withArmedWaitCancelled(withAllowlistHint(e, command), this.waitTimeout, effects);
    } catch (RuntimeException e) {
      throw this.withArmedWaitCancelled(e, this.waitTimeout, effects);
    }
    awaitEffects.run();

    return result;
  }

  public void ensureWorld() {
    this.ensureWorld(this.sessionSetup.world().orElse(WorldSetup.DEFAULT));
  }

  public void ensureWorld(WorldSetup worldSetup) {
    if (this.onMultiplayerServer()) {
      throw new IllegalStateException(
          "ensureWorld creates a singleplayer world, but this client is on a multiplayer server."
              + " Call leaveWorld first, or test the server without ensureWorld.");
    }

    WorldSetup completeSetup = withTestGameRuleDefaults(worldSetup);
    if (this.checkState(Until.worldLoaded(true)).passed()
        && this.loadedWorldMatches(completeSetup)) {
      this.respawn();
      this.alignWorld(completeSetup);
      this.returnUnsettledPlayerToFirstSettledPosition();
    } else {
      this.leaveWorld();
      this.createWorld(completeSetup);
    }
    this.pinTestWorld(worldSetup, completeSetup);
    this.rememberFirstSettledPosition(this.awaitPlayerSettled());
  }

  public void recreateWorld() {
    this.recreateWorld(this.sessionSetup.world().orElse(WorldSetup.DEFAULT));
  }

  public void recreateWorld(WorldSetup worldSetup) {
    WorldSetup completeSetup = withTestGameRuleDefaults(worldSetup);
    this.leaveWorld();
    this.createWorld(completeSetup);
    this.pinTestWorld(worldSetup, completeSetup);
    this.rememberFirstSettledPosition(this.awaitPlayerSettled());
  }

  public void leaveWorld() {
    if (!this.checkState(Until.worldLoaded(true)).passed()) {
      return;
    }

    this.api.world().leave();
    this.await(Until.worldLoaded(false));
  }

  public void joinServer(String address) {
    this.leaveWorld();
    this.await(Until.resourcesLoaded());
    this.api.world().join(Parameters.of(PARAM_ADDRESS, address));
    this.awaitWorldEntered();
  }

  public List<SavedWorld> savedWorlds() {
    return this.api.world().list().worlds();
  }

  public void openWorld(String levelName) {
    this.openSavedWorld(Parameters.of(PARAM_NAME, levelName));
  }

  public void openWorldByLevelId(String levelId) {
    this.openSavedWorld(Parameters.of(PARAM_LEVEL_ID, levelId));
  }

  public void reopenWorld() {
    String levelId =
        this.loadedLevelId()
            .orElseThrow(
                () -> new IllegalStateException("No singleplayer world is loaded to reopen."));
    this.openWorldByLevelId(levelId);
  }

  private void openSavedWorld(Parameters parameters) {
    this.leaveWorld();
    this.await(Until.resourcesLoaded());
    this.api.world().open(parameters);
    this.awaitWorldEntered();
    this.pinSessionWorld();
  }

  public boolean onMultiplayerServer() {
    return MULTIPLAYER_CONNECTION.equals(this.api.status().get().connectionMode());
  }

  static WorldSetup withTestGameRuleDefaults(WorldSetup worldSetup) {
    WorldSetup completeSetup = worldSetup;
    if (!worldSetup.gameRules().has(GAME_RULE_SEND_COMMAND_FEEDBACK)) {
      completeSetup = completeSetup.withGameRule(GAME_RULE_SEND_COMMAND_FEEDBACK, false);
    }
    if (!worldSetup.gameRules().has(GAME_RULE_DO_MOB_SPAWNING)) {
      completeSetup = completeSetup.withGameRule(GAME_RULE_DO_MOB_SPAWNING, false);
    }

    return completeSetup;
  }

  private void pinTestWorld(WorldSetup requestedSetup, WorldSetup completeSetup) {
    naturalSpawningOffByDefault = !requestedSetup.gameRules().has(GAME_RULE_DO_MOB_SPAWNING);
    this.pinSessionWorld();
    log.log(
        System.Logger.Level.INFO,
        "Pinned the client test world: render settings {0}, game rules {1}",
        this.sessionSetup.worldRenderSettings(),
        completeSetup.gameRules());
  }

  private void pinSessionWorld() {
    Parameters worldRenderSettings = this.sessionSetup.worldRenderSettings();
    if (worldRenderSettings.isEmpty() || !this.offersCommand(RenderApi.COMMAND_SETTINGS_SET)) {
      return;
    }

    retryWhileClientTickStalls(
        () -> this.render().settingsSet(worldRenderSettings), this.waitTimeout);
  }

  private void createWorld(WorldSetup worldSetup) {
    this.await(Until.resourcesLoaded());
    WorldCreateResult result = this.api.world().create(worldSetup.toWorldCreate());
    lastCreatedWorld = new CreatedWorld(result.levelId(), worldSetup.type(), result.seed());
    this.awaitWorldEntered();
  }

  private void awaitWorldEntered() {
    this.await(
        Until.worldLoaded(true),
        Until.playerAvailable(true),
        Until.screenNot(TERRAIN_LOADING_SCREEN_ID));
  }

  private boolean loadedWorldMatches(WorldSetup worldSetup) {
    Optional<World> world = this.state().worldGet().world();
    if (world.isEmpty() || !world.get().difficulty().equals(worldSetup.difficulty().wireName())) {
      return false;
    }

    CreatedWorld createdWorld = lastCreatedWorld;
    if (createdWorld == null || !world.get().levelId().equals(Optional.of(createdWorld.levelId()))) {
      return true;
    }

    return createdWorld.type() == worldSetup.type()
        && (worldSetup.seed().isEmpty() || worldSetup.seed().getAsLong() == createdWorld.seed());
  }

  private void alignWorld(WorldSetup worldSetup) {
    this.await(Until.playerAvailable(true));
    if (!worldSetup.gameRules().isEmpty()) {
      this.control().worldGameRules(gameRulesParameters(worldSetup.gameRules()));
    }
    if (this.gameMode() != worldSetup.gameMode()) {
      this.switchGameMode(worldSetup.gameMode());
    }
  }

  private Player awaitPlayerSettled() {
    return this.awaitValue(
        "the player standing, swimming or flying",
        this::player,
        player -> isSettled(player.movement()));
  }

  private static boolean isSettled(Movement movement) {
    return movement.onGround() || movement.swimming() || movement.flying();
  }

  private Optional<String> loadedLevelId() {
    return this.state().worldGet().world().flatMap(World::levelId);
  }

  // GameClient.cleanUpFixtures may remove the test scene a later settled position stands on.
  private void rememberFirstSettledPosition(Player player) {
    Optional<String> levelId = this.loadedLevelId();
    SettledPosition settledPosition = firstSettledPosition;
    if (levelId.isEmpty()
        || (settledPosition != null && settledPosition.levelId().equals(levelId.get()))) {
      return;
    }

    firstSettledPosition =
        new SettledPosition(levelId.get(), player.dimension(), player.position());
  }

  private void returnUnsettledPlayerToFirstSettledPosition() {
    SettledPosition settledPosition = firstSettledPosition;
    Player player = this.player();
    if (settledPosition == null
        || isSettled(player.movement())
        || !player.dimension().equals(settledPosition.dimension())
        || !this.loadedLevelId().equals(Optional.of(settledPosition.levelId()))) {
      return;
    }

    Position position = settledPosition.position();
    this.control()
        .playerTeleport(
            Parameters.of()
                .with(PARAM_X, position.x())
                .with(PARAM_Y, position.y())
                .with(PARAM_Z, position.z()));
  }

  void applySessionSetup() {
    this.sessionSetup.renderProfile().ifPresent(profile -> this.render().profile(profile));
    this.applySessionRenderSettings();
    this.applySessionWindow();
    if (this.sessionSetup.world().isPresent()) {
      this.ensureWorld();
    }
  }

  private void applySessionRenderSettings() {
    if (this.sessionSetup.renderSettings().isEmpty()
        || !this.offersCommand(RenderApi.COMMAND_SETTINGS_SET)) {
      return;
    }

    retryWhileClientTickStalls(
        () -> this.render().settingsSet(this.sessionSetup.renderSettings()), this.waitTimeout);
  }

  private void applySessionWindow() {
    if (this.sessionSetup.window().isEmpty() || !this.offersCommand(WindowApi.COMMAND_SET)) {
      return;
    }

    Parameters window =
        Parameters.of().with(PARAM_WINDOW_STATE, this.sessionSetup.window().get().wireName());
    retryWhileClientTickStalls(() -> this.window().set(window), this.waitTimeout);
  }

  static <T> T retryWhileClientTickStalls(Supplier<T> command, Duration timeout) {
    long deadlineNanos = System.nanoTime() + timeout.toNanos();
    while (true) {
      try {
        return command.get();
      } catch (CommandFailedException e) {
        if (!e.hasErrorCode(ApiErrorCode.TIMEOUT) || System.nanoTime() >= deadlineNanos) {
          throw e;
        }
      }
    }
  }

  private void respawnAndCloseAllScreens() {
    String screenId = this.screenId();
    if (!DEATH_SCREEN_ID.equals(screenId)) {
      this.closeAllScreens(screenId);
      return;
    }

    try {
      this.respawn();
    } catch (ConditionNotMetException e) {
      log.log(System.Logger.Level.WARNING, "The dead player did not respawn after the test.", e);
    }
  }

  public void respawn() {
    if (!DEATH_SCREEN_ID.equals(this.screenId()) && this.playerHealth() > 0.0d) {
      return;
    }

    // The game rule do_immediate_respawn revives the player without a death screen.
    Until alive = Until.healthAtLeast(ALIVE_HEALTH);
    if (this.awaitFirst(Until.widgetEnabled(RESPAWN_BUTTON), alive) != alive) {
      this.click(RESPAWN_BUTTON);
    }
    this.await(alive, Until.screenNot(DEATH_SCREEN_ID), Until.screenNot(TERRAIN_LOADING_SCREEN_ID));
    this.awaitPlayerSettled();
  }

  public void closeAllScreens() {
    this.closeAllScreens(this.screenId());
  }

  private void closeAllScreens(String openScreenId) {
    String screenId = openScreenId;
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
        if (!e.hasErrorCode(ApiErrorCode.POLICY_DENIED)) {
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
    this.aimAtBlock(new BlockPosition(x, y, z), Optional.empty());
  }

  public void lookAt(int x, int y, int z, BlockFace face) {
    this.lookAt(new BlockPosition(x, y, z), face);
  }

  public void lookAt(BlockPosition block, BlockFace face) {
    this.aimAtBlock(block, Optional.of(face));
  }

  private void aimAtBlock(BlockPosition block, Optional<BlockFace> face) {
    Parameters blockParameter =
        Parameters.of()
            .with(
                PARAM_LOOK_AT,
                positionOf(
                    Math.toIntExact(block.x()),
                    Math.toIntExact(block.y()),
                    Math.toIntExact(block.z())));
    Parameters look =
        face.map(side -> blockParameter.with(PARAM_FACE, side.wireName())).orElse(blockParameter);
    Until blockTargeted = Until.targetBlockAt(block);
    Duration aimTimeout =
        Duration.ofMillis(Math.min(this.waitTimeout.toMillis(), this.maxWaitTimeoutMillis()));
    long deadlineNanos = System.nanoTime() + this.waitTimeout.toNanos();
    String lastObstacle = null;
    Position lastPosition = null;
    int checksOfTheSameObstacle = 0;
    while (true) {
      this.camera().look(look);
      boolean targeted =
          this.awaitFirst(aimTimeout, blockTargeted, Until.ticksElapsed(AIM_CHECK_TICKS))
              == blockTargeted;
      if (targeted && face.isEmpty()) {
        return;
      }

      Optional<Target> target = this.state().targetGet().target();
      if (targeted && target.flatMap(Target::side).equals(face.map(BlockFace::wireName))) {
        return;
      }

      Position position = this.playerPosition();
      String obstacle = describeObstacle(target);
      boolean repeated = obstacle.equals(lastObstacle) && position.equals(lastPosition);
      checksOfTheSameObstacle = repeated ? checksOfTheSameObstacle + 1 : 1;
      lastObstacle = obstacle;
      lastPosition = position;
      if (checksOfTheSameObstacle >= AIM_CHECKS_OF_THE_SAME_OBSTACLE
          || System.nanoTime() >= deadlineNanos) {
        throw new IllegalStateException(
            "Expected the block at "
                + describe(block)
                + face.map(side -> ", face " + side.wireName()).orElse("")
                + ", but the crosshair hits "
                + obstacle
                + target.flatMap(Target::distance).map(GameClient::describeDistance).orElse("")
                + ". The player stands at "
                + describe(position)
                + ".");
      }
    }
  }

  private static String describeObstacle(Optional<Target> target) {
    return target
        .filter(hit -> hit.id().isPresent())
        .map(hit ->
            hit.id().orElseThrow()
                + hit.position().map(position -> " at " + describe(position)).orElse("")
                + hit.side().map(side -> ", face " + side).orElse(""))
        .orElse("nothing in reach");
  }

  private static String describeDistance(double distance) {
    return String.format(Locale.ROOT, ", %.1f blocks away", distance);
  }

  private static String describe(BlockPosition block) {
    return block.x() + ", " + block.y() + ", " + block.z();
  }

  private static String describe(Position position) {
    return String.format(
        Locale.ROOT, "%.2f, %.2f, %.2f", position.x(), position.y(), position.z());
  }

  public void lookAt(BlockPosition block) {
    this.lookAt(
        Math.toIntExact(block.x()), Math.toIntExact(block.y()), Math.toIntExact(block.z()));
  }

  public void lookAtPoint(double x, double y, double z) {
    this.camera()
        .look(
            Parameters.of()
                .with(
                    PARAM_LOOK_AT_POINT,
                    Parameters.of().with(PARAM_X, x).with(PARAM_Y, y).with(PARAM_Z, z)));
  }

  public void lookAtPoint(Position point) {
    this.lookAtPoint(point.x(), point.y(), point.z());
  }

  public Position playerPosition() {
    return this.player().position();
  }

  public double playerHealth() {
    return this.player().vitals().health();
  }

  private Player player() {
    return this.state()
        .playerGet()
        .player()
        .orElseThrow(() -> new IllegalStateException("No player is in a world."));
  }

  public ControlPlayerWalkResult walkTo(double x, double y, double z) {
    return this.walkTo(new Position(x, y, z));
  }

  public ControlPlayerWalkResult walkTo(Position point) {
    return this.walkTo(point, WalkOptions.DEFAULT);
  }

  public ControlPlayerWalkResult walkTo(Position point, WalkOptions options) {
    return this.walkAlong(List.of(point), options);
  }

  public ControlPlayerWalkResult walkAlong(List<Position> points) {
    return this.walkAlong(points, WalkOptions.DEFAULT);
  }

  public ControlPlayerWalkResult walkAlong(List<Position> points, WalkOptions options) {
    List<Parameters> route =
        points.stream()
            .map(point ->
                Parameters.of()
                    .with(PARAM_X, point.x())
                    .with(PARAM_Y, point.y())
                    .with(PARAM_Z, point.z()))
            .toList();

    return ControlPlayerWalkResult.from(
        this.send(
            ControlApi.COMMAND_PLAYER_WALK,
            options.toWalk().withObjects(PARAM_POINTS, route),
            options.timeout().plus(this.requestTimeout)));
  }

  public void useHeldItem() {
    this.input()
        .mouseButton(Parameters.of(PARAM_BUTTON, BUTTON_RIGHT).with(PARAM_ACTION, ACTION_CLICK));
  }

  public void useOnBlock(int x, int y, int z) {
    this.lookAt(x, y, z);
    this.useHeldItem();
  }

  public void useOnBlock(BlockPosition block) {
    this.lookAt(block);
    this.useHeldItem();
  }

  public void useOnBlock(int x, int y, int z, BlockFace face) {
    this.useOnBlock(new BlockPosition(x, y, z), face);
  }

  public void useOnBlock(BlockPosition block, BlockFace face) {
    this.lookAt(block, face);
    this.useHeldItem();
  }

  public void attack() {
    this.input()
        .mouseButton(Parameters.of(PARAM_BUTTON, BUTTON_LEFT).with(PARAM_ACTION, ACTION_CLICK));
  }

  public HeldInput holdAttack(int holdTicks) {
    this.pressMouseButton(BUTTON_LEFT, holdTicks);

    return () -> this.releaseMouseButton(BUTTON_LEFT);
  }

  public HeldInput holdUse(int holdTicks) {
    this.pressMouseButton(BUTTON_RIGHT, holdTicks);

    return () -> this.releaseMouseButton(BUTTON_RIGHT);
  }

  private InputMouseButtonResult pressMouseButton(String button, int holdTicks) {
    return this.input()
        .mouseButton(
            Parameters.of(PARAM_BUTTON, button)
                .with(PARAM_ACTION, ACTION_PRESS)
                .with(PARAM_HOLD_TICKS, holdTicks));
  }

  private void releaseMouseButton(String button) {
    this.input()
        .mouseButton(Parameters.of(PARAM_BUTTON, button).with(PARAM_ACTION, ACTION_RELEASE));
  }

  public long mineBlock(int x, int y, int z, int holdTicks) {
    this.lookAt(x, y, z);
    Until broken = Until.blockState(x, y, z, BLOCK_AIR);
    Duration timeout = Duration.ofMillis(holdTicks * MILLIS_PER_TICK).plus(this.waitTimeout);
    Supplier<JsonValue> awaitBroken = this.armBeforeTheRequest(timeout, broken);
    long pressedAtSequence;
    try {
      pressedAtSequence = this.pressMouseButton(BUTTON_LEFT, holdTicks).sequenceAfter();
    } catch (RuntimeException e) {
      throw this.withWaitCancelled(e);
    }

    try {
      return awaitBroken.get().integer(RESULT_SEQUENCE) - pressedAtSequence;
    } finally {
      this.releaseMouseButton(BUTTON_LEFT);
    }
  }

  public long mineBlock(BlockPosition block, int holdTicks) {
    return this.mineBlock(
        Math.toIntExact(block.x()),
        Math.toIntExact(block.y()),
        Math.toIntExact(block.z()),
        holdTicks);
  }

  public StateServerPlayerCanBreakResult canBreak(int x, int y, int z) {
    return this.state().serverPlayerCanBreak(positionOf(x, y, z));
  }

  public StateServerPlayerCanBreakResult canBreak(BlockPosition block) {
    return this.canBreak(
        Math.toIntExact(block.x()), Math.toIntExact(block.y()), Math.toIntExact(block.z()));
  }

  public void assertUnbreakable(int x, int y, int z) {
    StateServerPlayerCanBreakResult answer = this.canBreak(x, y, z);
    if (answer.breakable()) {
      throw new AssertionError(
          "Expected " + answer.block() + " at " + x + " " + y + " " + z + " to be unbreakable.");
    }
  }

  public void assertUnbreakable(BlockPosition block) {
    this.assertUnbreakable(
        Math.toIntExact(block.x()), Math.toIntExact(block.y()), Math.toIntExact(block.z()));
  }

  public void assertBreakable(int x, int y, int z) {
    StateServerPlayerCanBreakResult answer = this.canBreak(x, y, z);
    if (!answer.breakable()) {
      throw new AssertionError(
          "Expected "
              + answer.block()
              + " at "
              + x
              + " "
              + y
              + " "
              + z
              + " to be breakable, the server refuses it: "
              + answer.reason().orElse("")
              + ".");
    }
  }

  public void assertBreakable(BlockPosition block) {
    this.assertBreakable(
        Math.toIntExact(block.x()), Math.toIntExact(block.y()), Math.toIntExact(block.z()));
  }

  public void attackEntity(UUID entity) {
    this.lookAtEntity(entity);
    this.attack();
  }

  public void lookAtEntity(UUID entity) {
    Parameters entityQuery =
        Parameters.of(PARAM_UUID, entity.toString())
            .with(PARAM_RADIUS, ATTACK_ENTITY_SEARCH_RADIUS_BLOCKS);
    EntityBounds bounds = this.awaitEntity(entityQuery, found -> true).boundingBox();
    this.lookAtPoint(
        (bounds.min().x() + bounds.max().x()) / 2.0d,
        (bounds.min().y() + bounds.max().y()) / 2.0d,
        (bounds.min().z() + bounds.max().z()) / 2.0d);
    this.await(Until.targetKind(TARGET_KIND_ENTITY));
    if (this.state().entitiesGet(entityQuery).entities().stream().noneMatch(Entity::targeted)) {
      throw new IllegalStateException(
          "A "
              + this.state().targetGet().target().flatMap(Target::id).orElse("target")
              + " blocks the line of sight to the entity "
              + entity
              + ".");
    }
  }

  public JsonValue openBlockScreen(int x, int y, int z, Until... screenConditions) {
    String previousScreenId = this.screenId();
    this.useOnBlock(x, y, z);

    return this.awaitScreenChange(previousScreenId, this.waitTimeout, screenConditions);
  }

  public JsonValue openBlockScreen(BlockPosition block, Until... screenConditions) {
    return this.openBlockScreen(
        Math.toIntExact(block.x()),
        Math.toIntExact(block.y()),
        Math.toIntExact(block.z()),
        screenConditions);
  }

  public void teleport(double x, double y, double z) {
    requireApplied(
        this.control()
            .playerTeleport(Parameters.of().with(PARAM_X, x).with(PARAM_Y, y).with(PARAM_Z, z))
            .applied(),
        "move the player to " + x + ", " + y + ", " + z);
    this.await(Until.positionWithin(x, y, z, TELEPORT_RADIUS));
  }

  public void teleport(double x, double y, double z, float yaw, float pitch) {
    this.teleport(x, y, z);
    this.camera()
        .look(
            Parameters.of(PARAM_MODE, MODE_ABSOLUTE).with(PARAM_YAW, yaw).with(PARAM_PITCH, pitch));
  }

  public void teleport(Position position) {
    this.teleport(position.x(), position.y(), position.z());
  }

  public void teleport(Position position, float yaw, float pitch) {
    this.teleport(position.x(), position.y(), position.z(), yaw, pitch);
  }

  public void setBlock(int x, int y, int z, String block) {
    this.fill(TestArea.block(x, y, z), block);
  }

  public void setBlock(BlockPosition position, String block) {
    this.setBlock(
        Math.toIntExact(position.x()),
        Math.toIntExact(position.y()),
        Math.toIntExact(position.z()),
        block);
  }

  public void fill(TestArea area, String block) {
    for (TestArea slab : area.slabs()) {
      this.fillSlab(slab, block);
      this.worldFixtures.touched(slab);
    }
  }

  public UUID spawnEntity(String type, double x, double y, double z) {
    return this.spawnEntity(EntitySpawn.of(type, x, y, z));
  }

  public UUID spawnEntity(String type, double x, double y, double z, boolean noAi) {
    return this.spawnEntity(EntitySpawn.of(type, x, y, z).withNoAi(noAi));
  }

  public UUID spawnEntity(EntitySpawn spawn) {
    Position position = spawn.position();
    Parameters parameters =
        Parameters.of()
            .with(PARAM_TYPE, spawn.type())
            .with(PARAM_X, position.x())
            .with(PARAM_Y, position.y())
            .with(PARAM_Z, position.z())
            .with(PARAM_YAW, spawn.yaw())
            .with(PARAM_PITCH, spawn.pitch())
            .with(PARAM_NO_AI, spawn.noAi());
    ControlEntitySpawnResult result =
        this.control()
            .entitySpawn(
                spawn.nbt().map(nbt -> parameters.with(PARAM_NBT, nbt)).orElse(parameters));
    requireApplied(
        result.applied(),
        "spawn "
            + spawn.type()
            + " at "
            + position.x()
            + ", "
            + position.y()
            + ", "
            + position.z());
    UUID entity = UUID.fromString(result.uuid());
    this.worldFixtures.spawned(entity);
    return entity;
  }

  public void removeEntity(UUID entity) {
    requireApplied(
        this.control().entityRemove(Parameters.of().with(PARAM_UUID, entity.toString())).applied(),
        "remove the entity " + entity);
  }

  public ControlWorldDataResult mergeEntityNbt(UUID entity, String snbt) {
    ControlWorldDataResult result =
        this.control()
            .worldData(Parameters.of(PARAM_ARGUMENTS, "merge entity " + entity + " " + snbt));
    requireApplied(result.applied(), "merge NBT into the entity " + entity);
    return result;
  }

  public TestArea placeStructure(String structure, int x, int y, int z) {
    return this.placeStructure(structure, x, y, z, StructureRotation.NONE, StructureMirror.NONE);
  }

  public TestArea placeStructure(
      String structure, int x, int y, int z, StructureRotation rotation, StructureMirror mirror) {
    ControlWorldStructurePlaceResult result =
        this.control()
            .worldStructurePlace(
                Parameters.of()
                    .with(PARAM_STRUCTURE, structure)
                    .with(PARAM_POSITION, positionOf(x, y, z))
                    .with(PARAM_ROTATION, rotation.wireName())
                    .with(PARAM_MIRROR, mirror.wireName()));
    requireApplied(result.applied(), "place " + structure + " at " + x + ", " + y + ", " + z);
    TestArea placed = TestArea.between(result.from(), result.to());
    this.worldFixtures.touched(placed);
    return placed;
  }

  public TestArea placeStructure(Path structureFile, int x, int y, int z) {
    return this.placeStructure(
        structureFile, x, y, z, StructureRotation.NONE, StructureMirror.NONE);
  }

  public TestArea placeStructure(
      Path structureFile, int x, int y, int z, StructureRotation rotation, StructureMirror mirror) {
    return this.placeStructure(this.installStructure(structureFile), x, y, z, rotation, mirror);
  }

  // The server caches every template id it was asked for, a missing one included, so a changed
  // file needs a new id; the content hash in the name provides it.
  private String installStructure(Path structureFile) {
    try {
      byte[] content = Files.readAllBytes(structureFile);
      String name = structureNameOf(structureFile) + "_" + contentHashOf(content);
      Path target = this.generatedStructureFile(name);
      if (!Files.exists(target)) {
        Files.createDirectories(target.getParent());
        Files.write(target, content);
      }
      return GENERATED_STRUCTURE_NAMESPACE + ":" + name;
    } catch (IOException e) {
      throw new IllegalStateException("Unable to install the structure file " + structureFile, e);
    }
  }

  public TestArea saveStructure(TestArea area, Path structureFile) {
    String name = structureNameOf(structureFile);
    ControlWorldStructureSaveResult result =
        this.control()
            .worldStructureSave(
                Parameters.of()
                    .with(PARAM_STRUCTURE, GENERATED_STRUCTURE_NAMESPACE + ":" + name)
                    .with(PARAM_FROM, positionOf(area.minX(), area.minY(), area.minZ()))
                    .with(PARAM_TO, positionOf(area.maxX(), area.maxY(), area.maxZ())));
    requireApplied(result.applied(), "save " + area + " as " + name);
    try {
      Path parent = structureFile.toAbsolutePath().getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Files.copy(
          this.generatedStructureFile(name), structureFile, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new IllegalStateException("Unable to copy the saved structure to " + structureFile, e);
    }
    return TestArea.between(result.from(), result.to());
  }

  private Path generatedStructureFile(String name) {
    String levelId =
        this.state()
            .worldGet()
            .world()
            .flatMap(World::levelId)
            .orElseThrow(
                () ->
                    new IllegalStateException("Structure files need a local singleplayer world."));
    return this.requireGameDirectory()
        .resolve("saves")
        .resolve(levelId)
        .resolve("generated")
        .resolve(GENERATED_STRUCTURE_NAMESPACE)
        .resolve("structure")
        .resolve(name + ".nbt");
  }

  public void cleanUpFixtures() {
    List<UUID> spawnedEntities = this.worldFixtures.takeSpawnedEntities();
    List<TestArea> touchedAreas = this.worldFixtures.takeTouchedAreas();
    if (!this.isOpen()) {
      return;
    }

    cleanUpEach(spawnedEntities, this::removeEntity, "Unable to remove the test entity");
    cleanUpEach(
        touchedAreas, area -> this.fillSlab(area, BLOCK_AIR), "Unable to clear the test area");
  }

  private void fillSlab(TestArea slab, String block) {
    requireApplied(
        this.control()
            .worldFill(
                Parameters.of()
                    .with(PARAM_FROM, positionOf(slab.minX(), slab.minY(), slab.minZ()))
                    .with(PARAM_TO, positionOf(slab.maxX(), slab.maxY(), slab.maxZ()))
                    .with(PARAM_BLOCK, block))
            .applied(),
        "fill " + slab + " with " + block);
  }

  public Inventory inventory() {
    return this.state()
        .inventoryGet()
        .inventory()
        .orElseThrow(
            () -> new IllegalStateException("The client has no player inventory, load a world."));
  }

  public long itemCount(String item) {
    return countOf(this.inventory(), itemIdOf(item));
  }

  public List<ItemStack> itemStacks(String item) {
    return stacksOf(this.inventory(), itemIdOf(item));
  }

  public OptionalInt slotOf(String item) {
    return this.itemStacks(item).stream().mapToInt(stack -> (int) stack.slot()).findFirst();
  }

  public int giveItem(String item) {
    return this.giveItem(item, 1);
  }

  public int giveItem(String item, int count) {
    String itemId = itemIdOf(item);
    Inventory inventoryBefore = this.inventory();
    long countBefore = countOf(inventoryBefore, itemId);
    requireApplied(
        this.control()
            .inventoryGive(Parameters.of(PARAM_ITEM, item).with(PARAM_COUNT, count))
            .applied(),
        "give " + count + " " + item);
    try {
      this.await(Until.itemCount(itemId, Math.toIntExact(countBefore + count)));
    } catch (ConditionNotMetException e) {
      throw new IllegalStateException(
          count + " " + item + " did not arrive, a full inventory drops them at the player.", e);
    }

    // An item with components shares its id with plain stacks, so only a slot that grew holds the new one.
    return stacksOf(this.inventory(), itemId).stream()
        .filter(stack -> stack.count() > countInSlot(inventoryBefore, itemId, stack.slot()))
        .mapToInt(stack -> (int) stack.slot())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException(item + " arrived in no inventory slot."));
  }

  public void setItemInSlot(int slot, String item) {
    this.setItemInSlot(slot, item, 1);
  }

  public void setItemInSlot(int slot, String item, int count) {
    requireApplied(
        this.control()
            .inventoryGive(
                Parameters.of(PARAM_ITEM, item).with(PARAM_COUNT, count).with(PARAM_SLOT, slot))
            .applied(),
        "put " + count + " " + item + " into inventory slot " + slot);
    this.await(Until.itemInSlot(slot, itemIdOf(item), count));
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

  public void clearInventory() {
    requireApplied(this.control().inventoryClear().applied(), "clear the inventory");
    this.awaitEmptyInventory();
  }

  public ControlWorldResetResult resetScene() {
    return this.resetScene(SceneReset.DEFAULT);
  }

  public ControlWorldResetResult resetScene(SceneReset reset) {
    ControlWorldResetResult result = this.control().worldReset(reset.toWorldReset());
    requireApplied(result.applied(), "reset the scene");
    if (reset.inventory()) {
      this.awaitEmptyInventory();
    }
    List<Until> sceneCleared = sceneClearedConditionsOf(reset);
    if (!sceneCleared.isEmpty()) {
      this.await(sceneCleared.toArray(Until[]::new));
    }
    this.pollUntilFound(
        this.waitTimeout,
        this::player,
        player -> isRestoredBy(reset, player) ? Optional.of(player) : Optional.empty(),
        player ->
            new IllegalStateException(
                "The player was not restored by the scene reset, last observed " + player));

    return result;
  }

  public long clearEntities(String type, int radius) {
    ControlEntityClearResult result =
        this.control().entityClear(Parameters.of(PARAM_TYPE, type).with(PARAM_RADIUS, radius));
    requireApplied(result.applied(), "clear " + type + " within " + radius + " blocks");
    clientBoxRadiusInsideServerSphere(radius)
        .ifPresent(
            clientRadius -> this.await(entityTypeAbsent(namespacedIdOf(type), clientRadius)));

    return result.removed();
  }

  private void awaitEmptyInventory() {
    this.pollUntilFound(
        this.waitTimeout,
        this::inventory,
        inventory -> occupiedSlotsOf(inventory) == 0 ? Optional.of(inventory) : Optional.empty(),
        inventory ->
            new IllegalStateException(
                "The inventory still holds "
                    + occupiedSlotsOf(inventory)
                    + " stacks after it was cleared."));
  }

  public JsonValue run(String command) {
    return this.run(command, Parameters.of());
  }

  public JsonValue run(String command, Parameters parameters) {
    return this.send(command, parameters, this.requestTimeout);
  }

  private JsonValue send(String command, Parameters parameters, Duration timeout) {
    return this.submit(command, parameters, timeout).get();
  }

  private Supplier<JsonValue> submit(String command, Parameters parameters, Duration timeout) {
    this.requestCount.incrementAndGet();
    if (mayDeliverInput(command)) {
      this.inputSentSinceRelease.set(true);
    }
    Supplier<JsonValue> firstResponse = this.connection().submit(command, parameters, timeout);

    return () -> this.awaitRetryingRateLimits(firstResponse, command, parameters, timeout);
  }

  private JsonValue awaitRetryingRateLimits(
      Supplier<JsonValue> firstResponse, String command, Parameters parameters, Duration timeout) {
    Supplier<JsonValue> response = firstResponse;
    for (int attempt = 1; ; attempt++) {
      try {
        return response.get();
      } catch (CommandFailedException e) {
        if (!e.hasErrorCode(ApiErrorCode.RATE_LIMITED) || attempt >= RATE_LIMIT_ATTEMPT_COUNT) {
          throw e;
        }

        this.rateLimitedRetryCount.incrementAndGet();
        this.sleep(
            e.data()
                .find(RATE_LIMIT_RETRY_AFTER_MILLIS)
                .map(retryAfter -> Duration.ofMillis(retryAfter.asLong()))
                .orElse(RATE_LIMIT_BACKOFF));
        response = this.connection().submit(command, parameters, timeout);
      }
    }
  }

  String takeRequestStatistics() {
    return "requests="
        + this.requestCount.getAndSet(0)
        + ", rateLimitedRetries="
        + this.rateLimitedRetryCount.getAndSet(0);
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

  public Until awaitFirst(Until... conditions) {
    return this.awaitFirst(this.waitTimeout, conditions);
  }

  public Until awaitFirst(Duration timeout, Until... conditions) {
    JsonValue result = this.awaitAny(timeout, conditions);

    return conditions[Math.toIntExact(result.list(RESULT_MATCHED).get(0).asLong())];
  }

  public boolean tryAwait(Until... conditions) {
    return this.tryAwait(this.waitTimeout, conditions);
  }

  public boolean tryAwait(Duration timeout, Until... conditions) {
    try {
      this.waitInSlices(PARAM_ALL, timeout, conditions);
    } catch (ConditionNotMetException e) {
      return false;
    }

    return true;
  }

  public <T> T awaitValue(String expectation, Supplier<T> observation, Predicate<T> condition) {
    return this.awaitValue(expectation, observation, condition, this.waitTimeout);
  }

  public <T> T awaitValue(
      String expectation, Supplier<T> observation, Predicate<T> condition, Duration timeout) {
    return this.pollUntilFound(
        timeout,
        observation,
        observed -> condition.test(observed) ? Optional.of(observed) : Optional.empty(),
        observed ->
            new AssertionError(
                "Expected "
                    + expectation
                    + " within "
                    + timeout.toMillis()
                    + " ms, last observed "
                    + observed));
  }

  public List<String> grantedCapabilities() {
    return this.api.status().get().capabilities().stream().map(Capability::id).toList();
  }

  public void awaitCapability(String capabilityId) {
    this.awaitCapability(capabilityId, this.waitTimeout);
  }

  public void awaitCapability(String capabilityId, Duration timeout) {
    this.awaitValue(
        "the capability " + capabilityId + " to be granted",
        this::grantedCapabilities,
        granted -> granted.contains(capabilityId),
        timeout);
  }

  public AssertStateResult assertState(Until... conditions) {
    return this.assertState(PARAM_ALL, true, conditions);
  }

  public AssertStateResult assertAnyState(Until... conditions) {
    return this.assertState(PARAM_ANY, true, conditions);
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

  public boolean isScreenInstanceOf(String className) {
    return this.checkState(Until.screenInstanceOf(className)).passed();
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

  public List<GuiSlot> menuSlots() {
    return this.slots().stream().map(GuiSlot::from).toList();
  }

  public GuiSlot menuSlot(int index) {
    return this.menuSlots().stream()
        .filter(slot -> slot.index() == index)
        .findFirst()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "The screen " + this.screenId() + " shows no menu slot " + index + "."));
  }

  public void quickMoveSlot(int index) {
    this.gui()
        .click(
            Parameters.of()
                .with(PARAM_TARGET, By.slot(index).asTarget())
                .withStrings(PARAM_MODIFIERS, List.of(MODIFIER_SHIFT)));
  }

  public int takeItem(String item) {
    String itemId = itemIdOf(item);
    List<GuiSlot> slots = this.menuSlots();
    GuiSlot source =
        slots.stream()
            .limit(Math.max(0, slots.size() - PLAYER_INVENTORY_MENU_SLOTS))
            .filter(slot -> slot.item().count() > 0 && slot.item().item().equals(itemId))
            .findFirst()
            .orElseThrow(() ->
                new IllegalStateException(
                    "The container on screen " + this.screenId() + " holds no " + itemId + "."));
    long countBefore = this.itemCount(itemId);
    this.quickMoveSlot(Math.toIntExact(source.index()));
    try {
      this.await(Until.itemCount(itemId, Math.toIntExact(countBefore + 1L)));
    } catch (ConditionNotMetException e) {
      throw new IllegalStateException(
          itemId + " stayed in the container, is the player inventory full?", e);
    }

    return Math.toIntExact(this.itemCount(itemId) - countBefore);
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
    return this.pollUntilFound(
        timeout,
        this::guiState,
        gui ->
            this.selectFrom(gui, locator)
                .filter(condition)
                .map(widget -> new LocatedWidget(gui, widget)),
        (gui, remaining) -> this.awaitWidget(gui, locator, remaining),
        gui ->
            new WidgetNotFoundException(
                locator,
                timeout,
                gui.find(RESULT_SCREEN).orElse(JsonValue.EMPTY),
                gui.list(RESULT_WIDGETS)));
  }

  public Entity awaitEntity(Parameters query, Predicate<Entity> condition) {
    return this.awaitEntity(query, condition, this.waitTimeout);
  }

  public Entity awaitEntity(Parameters query, Predicate<Entity> condition, Duration timeout) {
    return this.pollUntilFound(
        timeout,
        () -> this.state().entitiesGet(query).entities(),
        entities -> entities.stream().filter(condition).findFirst(),
        entities -> new EntityNotFoundException(query, timeout, entities));
  }

  private <S, T, X extends Throwable> T pollUntilFound(
      Duration timeout,
      Supplier<S> reader,
      Function<S, Optional<T>> finder,
      Function<S, X> notFound)
      throws X {
    return this.pollUntilFound(
        timeout, reader, finder, (observed, remaining) -> this.pause(remaining), notFound);
  }

  private <S, T, X extends Throwable> T pollUntilFound(
      Duration timeout,
      Supplier<S> reader,
      Function<S, Optional<T>> finder,
      BiConsumer<S, Duration> awaitChange,
      Function<S, X> notFound)
      throws X {
    long deadline = System.nanoTime() + timeout.toNanos();
    while (true) {
      S observed = reader.get();
      Optional<T> found = finder.apply(observed);
      if (found.isPresent()) {
        return found.get();
      }

      long remainingNanos = deadline - System.nanoTime();
      if (remainingNanos <= 0L) {
        throw notFound.apply(observed);
      }

      awaitChange.accept(observed, Duration.ofNanos(remainingNanos));
    }
  }

  private void pause(Duration remaining) {
    this.sleep(remaining.compareTo(LOCATOR_POLL_INTERVAL) < 0 ? remaining : LOCATOR_POLL_INTERVAL);
  }

  private void awaitWidget(JsonValue gui, By locator, Duration remaining) {
    if (this.selectFrom(gui, locator).isPresent()) {
      this.pause(remaining);
      return;
    }

    try {
      this.tryAwait(remaining, Until.widgetPresent(locator));
    } catch (CommandFailedException e) {
      this.pause(remaining);
    }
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

    Supplier<JsonValue> awaitEffects = this.armEffects(timeout, effects);
    try {
      this.click(locator);
    } catch (RuntimeException e) {
      throw this.withArmedWaitCancelled(e, timeout, effects);
    }

    return awaitEffects.get();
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

  public Set<ScreenArea> changedAreas(String baselineFrameId) {
    return this.changedAreas(baselineFrameId, CompareOptions.DEFAULT);
  }

  public Set<ScreenArea> changedAreas(String baselineFrameId, CompareOptions options) {
    CaptureComparison comparison = this.compare(baselineFrameId, options).comparison();
    if (comparison.changedBounds().isEmpty()) {
      return Set.of();
    }

    return ScreenArea.areasCovering(
        comparison.changedBounds().get(), comparison.spaceWidth(), comparison.spaceHeight());
  }

  public Set<ScreenArea> assertChangedIn(String baselineFrameId, ScreenArea... expectedAreas) {
    return this.assertChangedIn(baselineFrameId, CompareOptions.DEFAULT, expectedAreas);
  }

  public Set<ScreenArea> assertChangedIn(
      String baselineFrameId, CompareOptions options, ScreenArea... expectedAreas) {
    if (expectedAreas.length == 0) {
      throw new IllegalArgumentException("assertChangedIn needs at least one expected area.");
    }

    Set<ScreenArea> expected =
        Stream.of(expectedAreas)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(ScreenArea.class)));
    Set<ScreenArea> changed = this.changedAreas(baselineFrameId, options);
    if (changed.isEmpty() || !expected.containsAll(changed)) {
      throw new AssertionError(
          "Expected the frame to change only in "
              + expected
              + " against the baseline "
              + baselineFrameId
              + ", but it changed in "
              + (changed.isEmpty() ? "no area" : changed)
              + ".");
    }

    return changed;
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
        .mouseMove(Parameters.of(PARAM_MODE, MODE_ABSOLUTE).with(PARAM_X, 0L).with(PARAM_Y, 0L));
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

    Path file =
        new Screenshot(screenshot.result(), imageBytes)
            .writeTo(this.screenshotFiles.next(test, label));
    this.screenshotFiles.overview().recordScreenshot(test, this.suiteName, file);

    return file;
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

  ScreenshotOverview screenshotOverview() {
    return this.screenshotFiles.overview();
  }

  public boolean offersCommand(String command) {
    requireConnected(this.connection);
    return this.offeredCommands.contains(command);
  }

  public boolean isModLoaded(String modId) {
    return this.clientStatus().mods().contains(modId);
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

  public RuntimeEvent awaitExtensionEvent(String name, Runnable trigger) {
    try (EventRecorder recorder = this.record()) {
      this.subscribe(ApiEvent.EXTENSION_EVENT.wireName());
      try {
        trigger.run();
        return recorder.await(name);
      } finally {
        this.unsubscribe(ApiEvent.EXTENSION_EVENT.wireName());
      }
    }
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

  public Path requireGameDirectory() {
    return this.gameDirectory()
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "The session file names no game directory, the client runs elsewhere."));
  }

  public Path configDirectory() {
    return this.requireGameDirectory().resolve("config");
  }

  public FileOverride overrideFile(Path file, String content) {
    return this.overrideFile(file, content.getBytes(StandardCharsets.UTF_8));
  }

  public FileOverride overrideFile(Path file, byte[] content) {
    return FileOverride.write(file, content);
  }

  public GameLog gameLog() {
    return new GameLog(this.requireGameDirectory().resolve("logs").resolve("latest.log"));
  }

  public String awaitLogLine(GameLog.Mark since, Pattern line) {
    return this.awaitLogLine(since, line, this.waitTimeout);
  }

  public String awaitLogLine(GameLog.Mark since, Pattern line, Duration timeout) {
    GameLog gameLog = this.gameLog();
    return this.pollUntilFound(
        timeout,
        () -> gameLog.linesSince(since),
        written -> written.stream().filter(line.asPredicate()).findFirst(),
        written ->
            new AssertionError(
                "Expected a line matching "
                    + line
                    + " in "
                    + gameLog.file()
                    + " within "
                    + timeout.toMillis()
                    + " ms, "
                    + written.size()
                    + " line(s) were written since the mark"));
  }

  public TemporaryChange setGameMode(GameMode gameMode) {
    GameMode previousGameMode = this.gameMode();
    this.switchGameMode(gameMode);
    return () -> this.switchGameMode(previousGameMode);
  }

  public GameMode gameMode() {
    return GameMode.fromWireName(this.player().gameMode());
  }

  private void switchGameMode(GameMode gameMode) {
    this.control().playerGameMode(Parameters.of(PARAM_GAME_MODE, gameMode.wireName()));
    this.awaitValue("the game mode " + gameMode.wireName(), this::gameMode, gameMode::equals);
  }

  public TemporaryChange setGameRule(String name, boolean value) {
    return this.setGameRules(Parameters.of().with(name, value));
  }

  public TemporaryChange setGameRule(String name, long value) {
    return this.setGameRules(Parameters.of().with(name, value));
  }

  public TemporaryChange setGameRules(Parameters gameRules) {
    Parameters previousGameRules =
        gameRulesOf(
            this.control().worldGameRules(gameRulesParameters(gameRules)).previousGameRules());
    return () -> this.control().worldGameRules(gameRulesParameters(previousGameRules));
  }

  private static Parameters gameRulesParameters(Parameters gameRules) {
    return Parameters.of().with(PARAM_GAME_RULES, gameRules);
  }

  private static Parameters gameRulesOf(JsonValue values) {
    Parameters gameRules = Parameters.of();
    for (String name : values.names()) {
      JsonValue value = values.get(name);
      if (value.isNumber()) {
        gameRules = gameRules.with(name, value.asLong());
      } else {
        gameRules = gameRules.with(name, value.asBoolean());
      }
    }

    return gameRules;
  }

  public TemporaryChange setDayTime(long dayTime) {
    long previousDayTime = this.switchDayTime(dayTime);
    return () -> this.switchDayTime(previousDayTime);
  }

  private long switchDayTime(long dayTime) {
    long previousDayTime =
        this.control().worldTime(Parameters.of().with(PARAM_DAY_TIME, dayTime)).previousDayTime();
    long timeOfDay = Math.floorMod(dayTime, TICKS_PER_DAY);
    this.await(
        Until.dayTimeWithin(
            timeOfDay, Math.floorMod(timeOfDay + DAY_TIME_SYNC_TOLERANCE_TICKS, TICKS_PER_DAY)));
    return previousDayTime;
  }

  public TemporaryChange addScoreboardObjective(String name, String displayName) {
    this.control()
        .scoreboardObjective(
            Parameters.of(PARAM_ACTION, SCOREBOARD_ADD)
                .with(PARAM_NAME, name)
                .with(PARAM_DISPLAY_NAME, displayName));
    return () ->
        this.control()
            .scoreboardObjective(
                Parameters.of(PARAM_ACTION, SCOREBOARD_REMOVE).with(PARAM_NAME, name));
  }

  public TemporaryChange showScoreboard(String objective) {
    this.control().scoreboardDisplay(Parameters.of(PARAM_OBJECTIVE, objective));
    return () -> this.control().scoreboardDisplay();
  }

  public TemporaryChange setScore(String objective, String target, int value) {
    this.control()
        .scoreboardScore(
            Parameters.of(PARAM_ACTION, SCOREBOARD_SET)
                .with(PARAM_OBJECTIVE, objective)
                .with(PARAM_TARGET, target)
                .with(PARAM_VALUE, value));
    return () ->
        this.control()
            .scoreboardScore(
                Parameters.of(PARAM_ACTION, SCOREBOARD_RESET)
                    .with(PARAM_OBJECTIVE, objective)
                    .with(PARAM_TARGET, target));
  }

  public TemporaryChange addTeam(String name, String color) {
    this.control()
        .scoreboardTeam(
            Parameters.of(PARAM_ACTION, SCOREBOARD_ADD)
                .with(PARAM_NAME, name)
                .with(PARAM_COLOR, color));
    return () ->
        this.control()
            .scoreboardTeam(Parameters.of(PARAM_ACTION, SCOREBOARD_REMOVE).with(PARAM_NAME, name));
  }

  public TemporaryChange joinTeam(String name) {
    this.control()
        .scoreboardTeam(Parameters.of(PARAM_ACTION, SCOREBOARD_JOIN).with(PARAM_NAME, name));
    return () -> this.control().scoreboardTeam(Parameters.of(PARAM_ACTION, SCOREBOARD_LEAVE));
  }

  public TemporaryChange setWeather(Weather weather) {
    Weather previousWeather = this.switchWeather(weather);
    return () -> this.switchWeather(previousWeather);
  }

  private Weather switchWeather(Weather weather) {
    return Weather.fromWireName(
        this.control()
            .worldWeather(Parameters.of(PARAM_WEATHER, weather.wireName()))
            .previousWeather());
  }

  public void quit() {
    this.stopHealthWatch();
    try {
      this.run(COMMAND_CLIENT_QUIT);
    } catch (ConnectionClosedException e) {
      this.acceptClosedConnectionOnQuit();
    }
  }

  private void failConnection(RuntimeConnection failedConnection, String reason) {
    log.log(System.Logger.Level.ERROR, "Dropping the connection to a failed client: {0}", reason);
    failedConnection.fail(reason);
  }

  @Override
  public void close() {
    if (this.connection == null) {
      return;
    }

    this.stopHealthWatch();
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
        this.offeredCommands = Set.of();
      }
    }
  }

  private void stopHealthWatch() {
    if (this.healthWatch != null) {
      this.healthWatch.close();
      this.healthWatch = null;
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

  private AssertStateResult assertState(
      String mode, boolean recordsFailure, Until... conditions) {
    if (conditions.length == 0) {
      throw new IllegalArgumentException("An assertion needs at least one condition.");
    }

    try {
      return AssertStateResult.from(
          this.run(
              COMMAND_ASSERT_STATE,
              Parameters.of()
                  .withObjects(mode, Stream.of(conditions).map(Until::condition).toList())
                  .with(PARAM_RECORD_FAILURE, recordsFailure)));
    } catch (CommandFailedException e) {
      if (!e.hasErrorCode(ApiErrorCode.ASSERTION_FAILED)) {
        throw e;
      }

      throw new StateAssertionError(e);
    }
  }

  private StateCheckResult checkState(String mode, Until... conditions) {
    try {
      return StateCheckResult.of(this.assertState(mode, false, conditions));
    } catch (StateAssertionError e) {
      return StateCheckResult.of(e.failure());
    }
  }

  private JsonValue wait(String mode, Duration timeout, Until... conditions) {
    try {
      return this.waitInSlices(mode, timeout, conditions);
    } catch (ConditionNotMetException e) {
      throw withNaturalSpawningNote(this.withObservation(e, conditions), conditions);
    }
  }

  private static ConditionNotMetException withNaturalSpawningNote(
      ConditionNotMetException notMet, Until... conditions) {
    if (!naturalSpawningOffByDefault
        || Stream.of(conditions).noneMatch(Until::waitsForAnEntityToAppear)
        || naturalSpawningNoteGiven.getAndSet(true)) {
      return notMet;
    }

    return notMet.withNote(NATURAL_SPAWNING_OFF_NOTE);
  }

  private ConditionNotMetException withObservation(
      ConditionNotMetException notMet, Until... conditions) {
    Until[] observable =
        Stream.of(conditions).filter(condition -> !condition.isWaitOnly()).toArray(Until[]::new);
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
    return this.submitWaitOnce(mode, timeout, conditions).get();
  }

  private Supplier<JsonValue> submitWaitOnce(String mode, Duration timeout, Until... conditions) {
    Parameters parameters =
        Parameters.of()
            .withObjects(mode, Stream.of(conditions).map(Until::condition).toList())
            .with(PARAM_TIMEOUT_MILLIS, timeout.toMillis());
    Supplier<JsonValue> response =
        this.submit(COMMAND_WAIT_UNTIL, parameters, timeout.plus(this.requestTimeout));

    return () -> {
      JsonValue result;
      try {
        result = response.get();
      } catch (CommandFailedException e) {
        if (!e.hasErrorCode(ApiErrorCode.TIMEOUT)) {
          throw e;
        }

        throw new ConditionNotMetException(mode, List.of(conditions), timeout, e.data(), e);
      }

      if (!result.flag(RESULT_SATISFIED)) {
        throw new ConditionNotMetException(mode, List.of(conditions), timeout, result);
      }

      return result;
    };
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

  public interface TemporaryChange extends AutoCloseable {

    @Override
    void close();
  }

  private record LocatedWidget(JsonValue gui, JsonValue widget) {}

  private record CreatedWorld(String levelId, WorldType type, long seed) {}

  private record SettledPosition(String levelId, String dimension, Position position) {}
}
