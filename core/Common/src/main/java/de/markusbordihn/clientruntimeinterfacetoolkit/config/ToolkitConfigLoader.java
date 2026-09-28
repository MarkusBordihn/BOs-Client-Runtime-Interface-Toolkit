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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ServerCooperation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class ToolkitConfigLoader extends ConfigLoader<ToolkitConfig> {

  public static final String FILE_NAME = "toolkit.properties";

  public static final ToolkitConfigLoader INSTANCE = new ToolkitConfigLoader();

  private static final int MINIMUM_PORT = 0;
  private static final int MAXIMUM_PORT = 65535;
  private static final int MAXIMUM_WINDOW_EDGE = 16384;
  private static final int MAXIMUM_GUI_SCALE = 8;
  private static final int MINIMUM_RATE_LIMIT = 1;
  private static final int MINIMUM_WINDOW_PIXELS = 1280 * 720;
  private static final int MINIMUM_ACTION_QUEUE_CAPACITY = 1;
  private static final int MAXIMUM_ACTION_QUEUE_CAPACITY = 256;
  private static final int MINIMUM_ACTION_DEADLINE_MILLIS = 50;
  private static final int MAXIMUM_ACTION_DEADLINE_MILLIS = 10000;
  private static final int MINIMUM_GUI_MAX_WIDGETS = 16;
  private static final int MAXIMUM_GUI_MAX_WIDGETS = 4096;
  private static final int MINIMUM_GUI_MAX_DEPTH = 1;
  private static final int MAXIMUM_GUI_MAX_DEPTH = 32;
  private static final int MINIMUM_EVENT_QUEUE_CAPACITY = 16;
  private static final int MAXIMUM_EVENT_QUEUE_CAPACITY = 4096;
  private static final int MINIMUM_EVIDENCE_KEEP_RUNS = 1;
  private static final int MAXIMUM_EVIDENCE_KEEP_RUNS = 500;
  private static final int MINIMUM_EVIDENCE_SNAPSHOT_RING_SIZE = 10;
  private static final int MAXIMUM_EVIDENCE_SNAPSHOT_RING_SIZE = 5000;
  private static final int MINIMUM_WAIT_MAX_TIMEOUT_MILLIS = 100;
  private static final int MAXIMUM_WAIT_MAX_TIMEOUT_MILLIS = 600000;
  private static final int MINIMUM_COMPANION_FEED_RATE = 1;
  private static final int MAXIMUM_COMPANION_FEED_RATE = 20;
  private static final int MINIMUM_FRAME_RATE_LIMIT = 10;
  private static final int MAXIMUM_FRAME_RATE_LIMIT = 260;
  private static final int MINIMUM_RENDER_DISTANCE_LIMIT = 2;
  private static final int MAXIMUM_RENDER_DISTANCE_LIMIT = 32;

  private static final String HEADER =
      """
      # Client Runtime Interface Toolkit
      #
      # runtime_profile                  How far the toolkit reaches into a running client. attended
      #                                  hands the mouse back as soon as somebody clicks into the
      #                                  window, test and movie keep the desktop cursor free for the
      #                                  whole run, observer leaves the client to the player, custom
      #                                  leaves every option below to this file. Every profile
      #                                  except custom sets mouse_grab_policy,
      #                                  disable_pause_on_lost_focus, control_overlay,
      #                                  master_volume_limit_percent, mute_music,
      #                                  skip_first_launch_hints, frame_rate_limit,
      #                                  render_distance_limit and reduced_graphics itself and
      #                                  writes its values back here. No profile ever changes a
      #                                  port, an origin, a rate limit, a queue size,
      #                                  control_access or allow_multiplayer_control.
      # enabled                          Starts the local runtime interface on client start.
      # bind_address                     Listen address. Only loopback addresses are accepted.
      # port                             Listen port of the WebSocket and HTTP status endpoint. A
      #                                  value of 0 takes a free port from the operating system and
      #                                  writes it to session.json, so several prepared clients run
      #                                  side by side without agreeing on a number beforehand.
      # remote_connections               Reserved. A value of true is refused and logged.
      # authentication                   Reserved. A value of false is refused and logged.
      # rate_limit_per_second            Sustained request budget per authenticated session.
      # rate_limit_burst                 Maximum burst above the sustained budget.
      # allowed_origins                  Comma separated browser origins allowed on every route.
      #                                  Empty blocks every request that carries an Origin header.
      #                                  A native client sends none and stays unaffected; the
      #                                  session secret is what authenticates it.
      # disable_pause_on_lost_focus      Keeps the game running while a session is attached, so a
      #                                  screenshot of an unfocused window still renders.
      # screenshot_rate_limit_per_second Screenshot budget per client, at most 10.
      # screenshot_max_window_pixels     Refuses space=window captures above this many pixels.
      # max_binary_frame_bytes           Upper bound for an encoded image frame, at most 32 MiB.
      # control_access                   What an attached session may do. full reads and drives this
      #                                  client, none only reads it: no input, camera or control
      #                                  command exists, the desktop mouse is left alone and no
      #                                  overlay is drawn, whatever the profile asks for. No profile
      #                                  changes this key, so a profile can never hand control back
      #                                  to a session. Read once while the client starts and in
      #                                  effect until it is restarted: editing this line in a
      #                                  running client changes nothing, so no mod and no other
      #                                  program can widen it behind your back.
      # allow_multiplayer_control        Allows synthetic input while connected to a server. Chat
      #                                  input stays denied there either way.
      # server_cooperation               Whether a server that runs the toolkit may grant this client
      #                                  extra capabilities on its own world. accept lets a granted
      #                                  capability appear with source server, reject refuses every
      #                                  grant, so a cooperating server changes nothing here. This
      #                                  key can only remove capabilities, never add one, and no
      #                                  profile pins it.
      # mouse_grab_policy              Keeps the desktop cursor free while a session or a client
      #                                  test drives the client: attended grabs the mouse again as
      #                                  soon as somebody clicks into the focused window, never
      #                                  keeps it free, vanilla disables the protection.
      # control_overlay                  On screen notice that the toolkit drives this client. It is
      #                                  drawn after a screenshot of the frame was taken, so it
      #                                  never appears in a capture of this interface. hint shows an
      #                                  introduction and asks for a click while the mouse is kept
      #                                  free, intro only shows the introduction, off draws nothing.
      # master_volume_limit_percent      Ceiling for the master volume while a session is attached
      #                                  or a client test runs, 0 to 100. A lower volume of the
      #                                  player stays as it is; the player's own value returns when
      #                                  the session ends.
      # mute_music                       Silences the music while a session is attached or a client
      #                                  test runs, and restores it when the session ends.
      #                                  F1 hides it like any other overlay. A pairing code and a
      #                                  granted browser origin are drawn whatever this key says,
      #                                  the same way the control_access notice is.
      # skip_first_launch_hints          Closes the accessibility onboarding screen, ends the
      #                                  tutorial and turns off the first join, multiplayer,
      #                                  bundle and Realms hints once while the client starts,
      #                                  and saves them into the client's own options.
      # frame_rate_limit                 Ceiling for the frame rate while a session is attached or a
      #                                  client test runs, 10 to 260. 0 leaves the player's limit
      #                                  alone. A lower limit of the player stays as it is; the
      #                                  player's own value returns when the session ends.
      # render_distance_limit            Ceiling for the render distance in chunks while a session is
      #                                  attached or a client test runs, 2 to 32. The simulation
      #                                  distance follows it down to its own minimum of 5. 0 leaves
      #                                  both alone.
      # reduced_graphics                 Switches to fast graphics without clouds and entity shadows
      #                                  while a session is attached or a client test runs, and
      #                                  restores the player's choice when the session ends.
      # window_width                     Width the game window is resized to while the client
      # window_height                    starts, so an unattended run sets up its own window
      #                                  instead of inheriting the one the last player session
      #                                  saved. 0 leaves the window as the client opened it. No
      #                                  profile pins these three keys: a window size is not a
      #                                  reach into the running client, and pinning it would force
      #                                  runtime_profile=custom on everyone who wants a window of
      #                                  their own and thereby give up the mouse and focus
      #                                  guarantees of a profile.
      # gui_scale                        GUI scale the client starts with. -1 leaves the player's
      #                                  own scale alone, 0 is the automatic scale of the game, a
      #                                  larger value pins that factor.
      # reset_profile_on_start           Writes the gui scale above and the focus behaviour of the
      #                                  profile into the client's own options while it starts, so
      #                                  a prepared instance begins from a known window whatever a
      #                                  session changed before. A value of false changes the live
      #                                  window only and leaves options.txt to the player.
      # action_queue_capacity            Pending input actions across all sessions, 1 to 256.
      # action_deadline_millis           Drops a queued action that did not run in time, 50 to
      #                                  10000.
      # gui_max_widgets                  Widgets reported per screen inspection, 16 to 4096. A
      #                                  larger screen is cut off and marked as truncated.
      # gui_max_depth                    Nesting levels an inspection may walk, 1 to 32.
      # event_queue_capacity             Events buffered per subscribed session, 16 to 4096. A
      #                                  session that stops reading loses the oldest events and is
      #                                  told how many with events.dropped.
      # wait_max_timeout_millis          Upper bound a wait.until may ask for, 100 to 600000.
      # command_run_enabled              Allows command.run at all. A value of false refuses every
      #                                  game command, whatever the two lists below say.
      # command_allowlist                Comma separated commands a session may run even though no
      #                                  mod released them, without the leading slash. Empty is the
      #                                  default and the safe value: only commands a mod handed to
      #                                  the toolkit can run. Every entry names one command and
      #                                  carries no arguments; an entry with arguments is ignored
      #                                  and announced. Every entry here is yours to answer for and
      #                                  is announced while the client starts.
      # command_blocklist                Comma separated commands the toolkit never runs, not even
      #                                  when a mod released them or command_allowlist names them.
      #                                  Entries carry no arguments, same as command_allowlist.
      #                                  execute, function, schedule and datapack are on the list
      #                                  because each of them runs another command, which no list of
      #                                  command names can look into. Removing an entry is announced
      #                                  while the client starts and is yours to answer for.
      # diagnostics_enabled              Offers diagnostics.get, which reports uptime, queue depths,
      #                                  latency percentiles and drop counters. The answer carries no
      #                                  addresses, player names or file paths.
      # evidence_enabled                 Writes a run bundle with snapshots, screenshots and a
      #                                  summary under
      #                                  config/client_runtime_interface_toolkit/evidence. A value
      #                                  of false switches off the run and recording commands and
      #                                  the evidence endpoint as well.
      # evidence_keep_runs               Run bundles kept on disk, 1 to 500. The oldest bundle is
      #                                  deleted once a new run passes this number.
      # evidence_snapshot_ring_size      Runtime snapshots buffered per run, 10 to 5000. The oldest
      #                                  snapshot is dropped once the ring is full.
      # companion_feed_max_rate_per_second
      #                                  Upper bound a companion feed may ask for, 1 to 20 frames
      #                                  per second. A frame identical to the one before is
      #                                  skipped, so a still scene costs nothing.
      """;

  private ToolkitConfigLoader() {
    super(FILE_NAME, HEADER);
  }

  private static ToolkitConfig applyRuntimeProfile(ToolkitConfig config) {
    RuntimeProfile profile = config.runtimeProfile();
    ToolkitConfig pinned = config;
    for (Map.Entry<ConfigKey, String> pinnedValue : profile.pinnedValues().entrySet()) {
      String configuredValue = config.value(pinnedValue.getKey());
      if (pinnedValue.getValue().equals(configuredValue)) {
        continue;
      }

      log.warn(
          "Profile {} replaces {}={} with {}.",
          profile.wireName(),
          pinnedValue.getKey(),
          configuredValue,
          pinnedValue.getValue());
      pinned = pinned.with(pinnedValue.getKey(), pinnedValue.getValue());
    }

    return pinned;
  }

  private static ToolkitConfig applyControlAccess(ToolkitConfig config) {
    if (config.controlAccess() != ControlAccess.NONE) {
      return config;
    }

    ToolkitConfig readOnly = config;
    if (config.mouseGrabPolicy() != MouseGrabPolicy.VANILLA) {
      log.warn(
          "{}=none leaves the mouse to the player, {} stays at {}.",
          ConfigKey.CONTROL_ACCESS,
          ConfigKey.MOUSE_GRAB_POLICY,
          MouseGrabPolicy.VANILLA.wireName());
      readOnly = readOnly.with(ConfigKey.MOUSE_GRAB_POLICY, MouseGrabPolicy.VANILLA.wireName());
    }
    if (config.controlOverlay() != ControlOverlayMode.OFF) {
      log.warn(
          "{}=none drives nothing, so {} stays at {}.",
          ConfigKey.CONTROL_ACCESS,
          ConfigKey.CONTROL_OVERLAY,
          ControlOverlayMode.OFF.wireName());
      readOnly = readOnly.with(ConfigKey.CONTROL_OVERLAY, ControlOverlayMode.OFF.wireName());
    }

    return readOnly;
  }

  private static ToolkitConfig applyWindowSize(ToolkitConfig config) {
    if (config.hasWindowSize()
        || (config.windowWidth() == ToolkitConfig.WINDOW_SIZE_UNCHANGED
            && config.windowHeight() == ToolkitConfig.WINDOW_SIZE_UNCHANGED)) {
      return config;
    }

    log.warn(
        "{} and {} only resize the window together, the window stays as the client opened it.",
        ConfigKey.WINDOW_WIDTH,
        ConfigKey.WINDOW_HEIGHT);
    return config
        .with(ConfigKey.WINDOW_WIDTH, ToolkitConfig.WINDOW_SIZE_UNCHANGED)
        .with(ConfigKey.WINDOW_HEIGHT, ToolkitConfig.WINDOW_SIZE_UNCHANGED);
  }

  private static void warnAboutIgnoredCommandEntries(ToolkitConfig config, ConfigKey key) {
    List<String> ignored = new ArrayList<>();
    for (String entry : config.value(key).split(",")) {
      String root = GameCommandRequest.normalizeRoot(entry);
      if (!root.isEmpty() && !GameCommandRequest.isRoot(root)) {
        ignored.add(entry.trim());
      }
    }

    if (!ignored.isEmpty()) {
      log.warn(
          "{} ignores {}. An entry names one command and carries no arguments.",
          key,
          String.join(", ", ignored));
    }
  }

  private static void warnAboutCommandLists(ToolkitConfig config) {
    warnAboutIgnoredCommandEntries(config, ConfigKey.COMMAND_ALLOWLIST);
    warnAboutIgnoredCommandEntries(config, ConfigKey.COMMAND_BLOCKLIST);

    List<String> allowlist = config.commandAllowlist();
    if (!allowlist.isEmpty()) {
      log.warn(
          "{}={} releases commands that no mod handed to the toolkit. You changed this list and you"
              + " answer for what these commands do.",
          ConfigKey.COMMAND_ALLOWLIST,
          String.join(", ", allowlist));
    }

    List<String> blocklist = config.commandBlocklist();
    List<String> removed = new ArrayList<>(ToolkitConfig.DEFAULT_COMMAND_BLOCKLIST);
    removed.removeAll(blocklist);
    if (!removed.isEmpty()) {
      log.warn(
          "{} no longer refuses {}. You changed this list and you answer for what a session does"
              + " with these commands.",
          ConfigKey.COMMAND_BLOCKLIST,
          String.join(", ", removed));
    }

    List<String> added = new ArrayList<>(blocklist);
    added.removeAll(ToolkitConfig.DEFAULT_COMMAND_BLOCKLIST);
    if (!added.isEmpty()) {
      log.info("{} also refuses {}.", ConfigKey.COMMAND_BLOCKLIST, String.join(", ", added));
    }
  }

  private static <E extends Enum<E> & WireNamed> void normalizeEnum(
      Properties properties, ConfigKey key, Class<E> type, E fallback) {
    String value = properties.getProperty(key.wireName());
    E normalized = fallback;
    if (value != null) {
      normalized = WireNamed.fromWireName(type, value);
      if (normalized == null) {
        log.warn("Ignoring malformed value for {}: {}", key, value.trim());
        normalized = fallback;
      }
    }

    properties.setProperty(key.wireName(), normalized.wireName());
  }

  private static void normalizeOptionalLimit(
      Properties properties, ConfigKey key, int fallback, int minimum, int maximum) {
    normalizeInt(properties, key, fallback, ToolkitConfig.LIMIT_UNCHANGED, maximum);
    int limit = Integer.parseInt(properties.getProperty(key.wireName()));
    if (limit != ToolkitConfig.LIMIT_UNCHANGED && limit < minimum) {
      log.warn("Ignoring out of range value for {}: {}", key, limit);
      properties.setProperty(key.wireName(), Integer.toString(fallback));
    }
  }

  @Override
  public ToolkitConfig sanitize(ToolkitConfig config) {
    ToolkitConfig sanitized = applyControlAccess(applyRuntimeProfile(config));
    if (sanitized.remoteConnections()) {
      log.warn(
          "remote_connections=true is refused, the runtime interface stays on {}.",
          ToolkitConfig.LOOPBACK_ADDRESS);
      sanitized = sanitized.with(ConfigKey.REMOTE_CONNECTIONS, false);
    }
    if (!sanitized.isLoopbackBindAddress()) {
      log.warn(
          "bind_address={} is not a loopback address and is refused, falling back to {}.",
          sanitized.bindAddress(),
          ToolkitConfig.LOOPBACK_ADDRESS);
      sanitized = sanitized.with(ConfigKey.BIND_ADDRESS, ToolkitConfig.LOOPBACK_ADDRESS);
    }
    if ("localhost".equalsIgnoreCase(sanitized.bindAddress())) {
      sanitized = sanitized.with(ConfigKey.BIND_ADDRESS, ToolkitConfig.LOOPBACK_ADDRESS);
    }
    if (!sanitized.authentication()) {
      log.warn("authentication=false is refused, authentication stays enabled.");
      sanitized = sanitized.with(ConfigKey.AUTHENTICATION, true);
    }
    if (sanitized.allowMultiplayerControl()) {
      log.warn(
          "{}=true, a session may control this client on a multiplayer server. Chat input stays"
              + " denied there.",
          ConfigKey.ALLOW_MULTIPLAYER_CONTROL);
    }
    sanitized = applyWindowSize(sanitized);
    warnAboutCommandLists(sanitized);
    return sanitized;
  }

  @Override
  protected ToolkitConfig defaultConfig() {
    return ToolkitConfig.DEFAULT;
  }

  @Override
  protected ToolkitConfig fromProperties(Properties properties) {
    ToolkitConfig defaults = ToolkitConfig.DEFAULT;
    normalizeEnum(
        properties, ConfigKey.RUNTIME_PROFILE, RuntimeProfile.class, defaults.runtimeProfile());
    normalizeBoolean(properties, ConfigKey.ENABLED, defaults.enabled());
    normalizeString(properties, ConfigKey.BIND_ADDRESS, defaults.bindAddress());
    normalizeInt(properties, ConfigKey.PORT, defaults.port(), MINIMUM_PORT, MAXIMUM_PORT);
    normalizeBoolean(properties, ConfigKey.REMOTE_CONNECTIONS, defaults.remoteConnections());
    normalizeBoolean(properties, ConfigKey.AUTHENTICATION, defaults.authentication());
    normalizeInt(
        properties,
        ConfigKey.RATE_LIMIT_PER_SECOND,
        defaults.rateLimitPerSecond(),
        MINIMUM_RATE_LIMIT,
        Integer.MAX_VALUE);
    normalizeInt(
        properties,
        ConfigKey.RATE_LIMIT_BURST,
        defaults.rateLimitBurst(),
        MINIMUM_RATE_LIMIT,
        Integer.MAX_VALUE);
    normalizeStringList(properties, ConfigKey.ALLOWED_ORIGINS, defaults.allowedOrigins());
    normalizeBoolean(
        properties, ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS, defaults.disablePauseOnLostFocus());
    normalizeInt(
        properties,
        ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND,
        defaults.screenshotRateLimitPerSecond(),
        MINIMUM_RATE_LIMIT,
        ToolkitConfig.MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND);
    normalizeInt(
        properties,
        ConfigKey.SCREENSHOT_MAX_WINDOW_PIXELS,
        defaults.screenshotMaxWindowPixels(),
        MINIMUM_WINDOW_PIXELS,
        Integer.MAX_VALUE);
    normalizeInt(
        properties,
        ConfigKey.MAX_BINARY_FRAME_BYTES,
        defaults.maxBinaryFrameBytes(),
        ToolkitConfig.MAX_TEXT_FRAME_BYTES,
        ToolkitConfig.MAX_BINARY_FRAME_BYTES_CEILING);
    normalizeEnum(
        properties, ConfigKey.CONTROL_ACCESS, ControlAccess.class, defaults.controlAccess());
    normalizeBoolean(
        properties, ConfigKey.ALLOW_MULTIPLAYER_CONTROL, defaults.allowMultiplayerControl());
    normalizeEnum(
        properties,
        ConfigKey.SERVER_COOPERATION,
        ServerCooperation.class,
        defaults.serverCooperation());
    normalizeEnum(
        properties, ConfigKey.MOUSE_GRAB_POLICY, MouseGrabPolicy.class, defaults.mouseGrabPolicy());
    normalizeEnum(
        properties, ConfigKey.CONTROL_OVERLAY, ControlOverlayMode.class, defaults.controlOverlay());
    normalizeInt(
        properties,
        ConfigKey.MASTER_VOLUME_LIMIT_PERCENT,
        defaults.masterVolumeLimitPercent(),
        0,
        ToolkitConfig.MAXIMUM_VOLUME_PERCENT);
    normalizeBoolean(properties, ConfigKey.MUTE_MUSIC, defaults.muteMusic());
    normalizeBoolean(
        properties, ConfigKey.SKIP_FIRST_LAUNCH_HINTS, defaults.skipFirstLaunchHints());
    normalizeOptionalLimit(
        properties,
        ConfigKey.FRAME_RATE_LIMIT,
        defaults.frameRateLimit(),
        MINIMUM_FRAME_RATE_LIMIT,
        MAXIMUM_FRAME_RATE_LIMIT);
    normalizeOptionalLimit(
        properties,
        ConfigKey.RENDER_DISTANCE_LIMIT,
        defaults.renderDistanceLimit(),
        MINIMUM_RENDER_DISTANCE_LIMIT,
        MAXIMUM_RENDER_DISTANCE_LIMIT);
    normalizeBoolean(properties, ConfigKey.REDUCED_GRAPHICS, defaults.reducedGraphics());
    normalizeInt(
        properties,
        ConfigKey.WINDOW_WIDTH,
        defaults.windowWidth(),
        ToolkitConfig.WINDOW_SIZE_UNCHANGED,
        MAXIMUM_WINDOW_EDGE);
    normalizeInt(
        properties,
        ConfigKey.WINDOW_HEIGHT,
        defaults.windowHeight(),
        ToolkitConfig.WINDOW_SIZE_UNCHANGED,
        MAXIMUM_WINDOW_EDGE);
    normalizeInt(
        properties,
        ConfigKey.GUI_SCALE,
        defaults.guiScale(),
        ToolkitConfig.GUI_SCALE_UNCHANGED,
        MAXIMUM_GUI_SCALE);
    normalizeBoolean(properties, ConfigKey.RESET_PROFILE_ON_START, defaults.resetProfileOnStart());
    normalizeInt(
        properties,
        ConfigKey.ACTION_QUEUE_CAPACITY,
        defaults.actionQueueCapacity(),
        MINIMUM_ACTION_QUEUE_CAPACITY,
        MAXIMUM_ACTION_QUEUE_CAPACITY);
    normalizeInt(
        properties,
        ConfigKey.ACTION_DEADLINE_MILLIS,
        defaults.actionDeadlineMillis(),
        MINIMUM_ACTION_DEADLINE_MILLIS,
        MAXIMUM_ACTION_DEADLINE_MILLIS);
    normalizeInt(
        properties,
        ConfigKey.GUI_MAX_WIDGETS,
        defaults.guiMaxWidgets(),
        MINIMUM_GUI_MAX_WIDGETS,
        MAXIMUM_GUI_MAX_WIDGETS);
    normalizeInt(
        properties,
        ConfigKey.GUI_MAX_DEPTH,
        defaults.guiMaxDepth(),
        MINIMUM_GUI_MAX_DEPTH,
        MAXIMUM_GUI_MAX_DEPTH);
    normalizeInt(
        properties,
        ConfigKey.EVENT_QUEUE_CAPACITY,
        defaults.eventQueueCapacity(),
        MINIMUM_EVENT_QUEUE_CAPACITY,
        MAXIMUM_EVENT_QUEUE_CAPACITY);
    normalizeInt(
        properties,
        ConfigKey.WAIT_MAX_TIMEOUT_MILLIS,
        defaults.waitMaxTimeoutMillis(),
        MINIMUM_WAIT_MAX_TIMEOUT_MILLIS,
        MAXIMUM_WAIT_MAX_TIMEOUT_MILLIS);
    normalizeBoolean(properties, ConfigKey.COMMAND_RUN_ENABLED, defaults.commandRunEnabled());
    normalizeStringList(properties, ConfigKey.COMMAND_ALLOWLIST, defaults.commandAllowlist());
    normalizeStringList(properties, ConfigKey.COMMAND_BLOCKLIST, defaults.commandBlocklist());
    normalizeBoolean(properties, ConfigKey.DIAGNOSTICS_ENABLED, defaults.diagnosticsEnabled());
    normalizeBoolean(properties, ConfigKey.EVIDENCE_ENABLED, defaults.evidenceEnabled());
    normalizeInt(
        properties,
        ConfigKey.EVIDENCE_KEEP_RUNS,
        defaults.evidenceKeepRuns(),
        MINIMUM_EVIDENCE_KEEP_RUNS,
        MAXIMUM_EVIDENCE_KEEP_RUNS);
    normalizeInt(
        properties,
        ConfigKey.EVIDENCE_SNAPSHOT_RING_SIZE,
        defaults.evidenceSnapshotRingSize(),
        MINIMUM_EVIDENCE_SNAPSHOT_RING_SIZE,
        MAXIMUM_EVIDENCE_SNAPSHOT_RING_SIZE);
    normalizeInt(
        properties,
        ConfigKey.COMPANION_FEED_MAX_RATE_PER_SECOND,
        defaults.companionFeedMaxRatePerSecond(),
        MINIMUM_COMPANION_FEED_RATE,
        MAXIMUM_COMPANION_FEED_RATE);
    return new ToolkitConfig(properties);
  }

  @Override
  protected Map<String, String> toProperties(ToolkitConfig config) {
    Map<String, String> properties = config.values();
    properties.putAll(config.unknownValues());
    return properties;
  }
}
