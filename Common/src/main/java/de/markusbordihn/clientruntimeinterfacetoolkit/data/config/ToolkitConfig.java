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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class ToolkitConfig {

  public static final String LOOPBACK_ADDRESS = "127.0.0.1";

  public static final int MAX_TEXT_FRAME_BYTES = 1024 * 1024;
  public static final int MAX_BINARY_FRAME_BYTES_CEILING = 32 * 1024 * 1024;
  public static final int MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND = 10;

  public static final String KEY_RUNTIME_PROFILE = "runtime_profile";
  public static final String KEY_ENABLED = "enabled";
  public static final String KEY_BIND_ADDRESS = "bind_address";
  public static final String KEY_PORT = "port";
  public static final String KEY_REMOTE_CONNECTIONS = "remote_connections";
  public static final String KEY_AUTHENTICATION = "authentication";
  public static final String KEY_RATE_LIMIT_PER_SECOND = "rate_limit_per_second";
  public static final String KEY_RATE_LIMIT_BURST = "rate_limit_burst";
  public static final String KEY_ALLOWED_ORIGINS = "allowed_origins";
  public static final String KEY_DISABLE_PAUSE_ON_LOST_FOCUS = "disable_pause_on_lost_focus";
  public static final String KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND =
      "screenshot_rate_limit_per_second";
  public static final String KEY_SCREENSHOT_MAX_WINDOW_PIXELS = "screenshot_max_window_pixels";
  public static final String KEY_MAX_BINARY_FRAME_BYTES = "max_binary_frame_bytes";
  public static final String KEY_CONTROL_ACCESS = "control_access";
  public static final String KEY_ALLOW_MULTIPLAYER_CONTROL = "allow_multiplayer_control";
  public static final String KEY_MOUSE_GRAB_POLICY = "mouse_grab_policy";
  public static final String KEY_CONTROL_OVERLAY = "control_overlay";
  public static final String KEY_ACTION_QUEUE_CAPACITY = "action_queue_capacity";
  public static final String KEY_ACTION_DEADLINE_MILLIS = "action_deadline_millis";
  public static final String KEY_GUI_MAX_WIDGETS = "gui_max_widgets";
  public static final String KEY_GUI_MAX_DEPTH = "gui_max_depth";
  public static final String KEY_EVENT_QUEUE_CAPACITY = "event_queue_capacity";
  public static final String KEY_WAIT_MAX_TIMEOUT_MILLIS = "wait_max_timeout_millis";
  public static final String KEY_COMMAND_RUN_ENABLED = "command_run_enabled";
  public static final String KEY_COMMAND_ALLOWLIST = "command_allowlist";
  public static final String KEY_COMMAND_BLOCKLIST = "command_blocklist";
  public static final String KEY_DIAGNOSTICS_ENABLED = "diagnostics_enabled";
  public static final String KEY_EVIDENCE_ENABLED = "evidence_enabled";
  public static final String KEY_EVIDENCE_KEEP_RUNS = "evidence_keep_runs";
  public static final String KEY_EVIDENCE_SNAPSHOT_RING_SIZE = "evidence_snapshot_ring_size";

  public static final List<String> DEFAULT_COMMAND_BLOCKLIST =
      List.of(
          "ban",
          "ban-ip",
          "banlist",
          "datapack",
          "deop",
          "execute",
          "function",
          "kick",
          "op",
          "pardon",
          "pardon-ip",
          "restart",
          "schedule",
          "setidletimeout",
          "stop",
          "whitelist");

  public static final ToolkitConfig DEFAULT = new ToolkitConfig(new Properties());
  private static final Map<String, String> DEFAULT_VALUES = defaultValues();
  private final Properties properties;

  public ToolkitConfig(Properties properties) {
    this.properties = new Properties();
    this.properties.putAll(properties);
  }

  private static Map<String, String> defaultValues() {
    Map<String, String> values = new LinkedHashMap<>();
    values.put(KEY_RUNTIME_PROFILE, RuntimeProfile.ATTENDED.wireName());
    values.put(KEY_ENABLED, "true");
    values.put(KEY_BIND_ADDRESS, LOOPBACK_ADDRESS);
    values.put(KEY_PORT, "25599");
    values.put(KEY_REMOTE_CONNECTIONS, "false");
    values.put(KEY_AUTHENTICATION, "true");
    values.put(KEY_RATE_LIMIT_PER_SECOND, "20");
    values.put(KEY_RATE_LIMIT_BURST, "40");
    values.put(KEY_ALLOWED_ORIGINS, "");
    values.put(KEY_DISABLE_PAUSE_ON_LOST_FOCUS, "true");
    values.put(KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND, "2");
    values.put(KEY_SCREENSHOT_MAX_WINDOW_PIXELS, "8294400");
    values.put(KEY_MAX_BINARY_FRAME_BYTES, "8388608");
    values.put(KEY_CONTROL_ACCESS, ControlAccess.FULL.wireName());
    values.put(KEY_ALLOW_MULTIPLAYER_CONTROL, "false");
    values.put(KEY_MOUSE_GRAB_POLICY, MouseGrabPolicy.ATTENDED.wireName());
    values.put(KEY_CONTROL_OVERLAY, ControlOverlayMode.HINT.wireName());
    values.put(KEY_ACTION_QUEUE_CAPACITY, "32");
    values.put(KEY_ACTION_DEADLINE_MILLIS, "2000");
    values.put(KEY_GUI_MAX_WIDGETS, "500");
    values.put(KEY_GUI_MAX_DEPTH, "12");
    values.put(KEY_EVENT_QUEUE_CAPACITY, "256");
    values.put(KEY_WAIT_MAX_TIMEOUT_MILLIS, "60000");
    values.put(KEY_COMMAND_RUN_ENABLED, "true");
    values.put(KEY_COMMAND_ALLOWLIST, "");
    values.put(KEY_COMMAND_BLOCKLIST, String.join(",", DEFAULT_COMMAND_BLOCKLIST));
    values.put(KEY_DIAGNOSTICS_ENABLED, "true");
    values.put(KEY_EVIDENCE_ENABLED, "true");
    values.put(KEY_EVIDENCE_KEEP_RUNS, "20");
    values.put(KEY_EVIDENCE_SNAPSHOT_RING_SIZE, "200");
    return Collections.unmodifiableMap(values);
  }

  public RuntimeProfile runtimeProfile() {
    return this.enumValue(KEY_RUNTIME_PROFILE, RuntimeProfile.class);
  }

  public boolean enabled() {
    return Boolean.parseBoolean(this.value(KEY_ENABLED));
  }

  public String bindAddress() {
    return this.value(KEY_BIND_ADDRESS);
  }

  public int port() {
    return this.intValue(KEY_PORT);
  }

  public boolean remoteConnections() {
    return Boolean.parseBoolean(this.value(KEY_REMOTE_CONNECTIONS));
  }

  public boolean authentication() {
    return Boolean.parseBoolean(this.value(KEY_AUTHENTICATION));
  }

  public int rateLimitPerSecond() {
    return this.intValue(KEY_RATE_LIMIT_PER_SECOND);
  }

  public int rateLimitBurst() {
    return this.intValue(KEY_RATE_LIMIT_BURST);
  }

  public List<String> allowedOrigins() {
    String value = this.value(KEY_ALLOWED_ORIGINS);
    if (value.isEmpty()) {
      return List.of();
    }

    return List.of(value.split(","));
  }

  public boolean disablePauseOnLostFocus() {
    return Boolean.parseBoolean(this.value(KEY_DISABLE_PAUSE_ON_LOST_FOCUS));
  }

  public int screenshotRateLimitPerSecond() {
    return this.intValue(KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND);
  }

  public int screenshotMaxWindowPixels() {
    return this.intValue(KEY_SCREENSHOT_MAX_WINDOW_PIXELS);
  }

  public int maxBinaryFrameBytes() {
    return this.intValue(KEY_MAX_BINARY_FRAME_BYTES);
  }

  public ControlAccess controlAccess() {
    return this.enumValue(KEY_CONTROL_ACCESS, ControlAccess.class);
  }

  public boolean allowMultiplayerControl() {
    return Boolean.parseBoolean(this.value(KEY_ALLOW_MULTIPLAYER_CONTROL));
  }

  public MouseGrabPolicy mouseGrabPolicy() {
    return this.enumValue(KEY_MOUSE_GRAB_POLICY, MouseGrabPolicy.class);
  }

  public ControlOverlayMode controlOverlay() {
    return this.enumValue(KEY_CONTROL_OVERLAY, ControlOverlayMode.class);
  }

  public int actionQueueCapacity() {
    return this.intValue(KEY_ACTION_QUEUE_CAPACITY);
  }

  public int actionDeadlineMillis() {
    return this.intValue(KEY_ACTION_DEADLINE_MILLIS);
  }

  public int guiMaxWidgets() {
    return this.intValue(KEY_GUI_MAX_WIDGETS);
  }

  public int guiMaxDepth() {
    return this.intValue(KEY_GUI_MAX_DEPTH);
  }

  public int eventQueueCapacity() {
    return this.intValue(KEY_EVENT_QUEUE_CAPACITY);
  }

  public int waitMaxTimeoutMillis() {
    return this.intValue(KEY_WAIT_MAX_TIMEOUT_MILLIS);
  }

  public boolean commandRunEnabled() {
    return Boolean.parseBoolean(this.value(KEY_COMMAND_RUN_ENABLED));
  }

  public List<String> commandAllowlist() {
    return this.commandRoots(KEY_COMMAND_ALLOWLIST);
  }

  public List<String> commandBlocklist() {
    return this.commandRoots(KEY_COMMAND_BLOCKLIST);
  }

  public boolean diagnosticsEnabled() {
    return Boolean.parseBoolean(this.value(KEY_DIAGNOSTICS_ENABLED));
  }

  public boolean evidenceEnabled() {
    return Boolean.parseBoolean(this.value(KEY_EVIDENCE_ENABLED));
  }

  public int evidenceKeepRuns() {
    return this.intValue(KEY_EVIDENCE_KEEP_RUNS);
  }

  public int evidenceSnapshotRingSize() {
    return this.intValue(KEY_EVIDENCE_SNAPSHOT_RING_SIZE);
  }

  public boolean isLoopbackBindAddress() {
    String bindAddress = this.bindAddress();
    return LOOPBACK_ADDRESS.equals(bindAddress)
        || "::1".equals(bindAddress)
        || "localhost".equalsIgnoreCase(bindAddress);
  }

  public boolean originAllowed(String origin) {
    return this.allowedOrigins().contains(origin);
  }

  public ToolkitConfig with(String key, String value) {
    Properties updated = new Properties();
    updated.putAll(this.properties);
    updated.setProperty(key, value);
    return new ToolkitConfig(updated);
  }

  public ToolkitConfig with(String key, boolean value) {
    return this.with(key, Boolean.toString(value));
  }

  public Map<String, String> values() {
    Map<String, String> values = new LinkedHashMap<>();
    DEFAULT_VALUES.keySet().forEach(key -> values.put(key, this.value(key)));
    return values;
  }

  private String value(String key) {
    return this.properties.getProperty(key, DEFAULT_VALUES.get(key));
  }

  private <E extends Enum<E> & WireNamed> E enumValue(String key, Class<E> type) {
    E value = WireNamed.fromWireName(type, this.value(key));
    if (value == null) {
      return WireNamed.fromWireName(type, DEFAULT_VALUES.get(key));
    }

    return value;
  }

  private int intValue(String key) {
    try {
      return Integer.parseInt(this.value(key).trim());
    } catch (NumberFormatException e) {
      return Integer.parseInt(DEFAULT_VALUES.get(key));
    }
  }

  private List<String> commandRoots(String key) {
    String value = this.value(key);
    if (value.isBlank()) {
      return List.of();
    }

    List<String> roots = new ArrayList<>();
    for (String entry : value.split(",")) {
      String root = GameCommandRequest.normalizeRoot(entry);
      if (GameCommandRequest.isRoot(root) && !roots.contains(root)) {
        roots.add(root);
      }
    }

    return List.copyOf(roots);
  }

  @Override
  public boolean equals(Object object) {
    return object instanceof ToolkitConfig config && this.values().equals(config.values());
  }

  @Override
  public int hashCode() {
    return this.values().hashCode();
  }

  @Override
  public String toString() {
    return "ToolkitConfig" + this.values();
  }
}
