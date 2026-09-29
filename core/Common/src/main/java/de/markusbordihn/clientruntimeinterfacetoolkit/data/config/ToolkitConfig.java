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
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

public final class ToolkitConfig {

  public static final String LOOPBACK_ADDRESS = "127.0.0.1";

  public static final int MAX_TEXT_FRAME_BYTES = 1024 * 1024;
  public static final int MAX_BINARY_FRAME_BYTES_CEILING = 32 * 1024 * 1024;
  public static final int MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND = 10;
  public static final int WINDOW_SIZE_UNCHANGED = 0;
  public static final int GUI_SCALE_UNCHANGED = -1;
  public static final int GUI_SCALE_AUTOMATIC = 0;
  public static final int MAXIMUM_VOLUME_PERCENT = 100;
  public static final int LIMIT_UNCHANGED = 0;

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
  private static final Map<ConfigKey, String> DEFAULT_VALUES = defaultValues();
  private final Properties properties;

  public ToolkitConfig(Properties properties) {
    this.properties = new Properties();
    this.properties.putAll(properties);
  }

  private static Map<ConfigKey, String> defaultValues() {
    Map<ConfigKey, String> values = new EnumMap<>(ConfigKey.class);
    values.put(ConfigKey.RUNTIME_PROFILE, RuntimeProfile.ATTENDED.wireName());
    values.put(ConfigKey.ENABLED, "true");
    values.put(ConfigKey.BIND_ADDRESS, LOOPBACK_ADDRESS);
    values.put(ConfigKey.PORT, "25599");
    values.put(ConfigKey.REMOTE_CONNECTIONS, "false");
    values.put(ConfigKey.AUTHENTICATION, "true");
    values.put(ConfigKey.RATE_LIMIT_PER_SECOND, "20");
    values.put(ConfigKey.RATE_LIMIT_BURST, "40");
    values.put(ConfigKey.ALLOWED_ORIGINS, "");
    values.put(ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS, "true");
    values.put(ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND, "2");
    values.put(ConfigKey.SCREENSHOT_MAX_WINDOW_PIXELS, "8294400");
    values.put(ConfigKey.MAX_BINARY_FRAME_BYTES, "8388608");
    values.put(ConfigKey.CONTROL_ACCESS, ControlAccess.FULL.wireName());
    values.put(ConfigKey.ALLOW_MULTIPLAYER_CONTROL, "false");
    values.put(ConfigKey.SERVER_COOPERATION, ServerCooperation.ACCEPT.wireName());
    values.put(ConfigKey.MOUSE_GRAB_POLICY, MouseGrabPolicy.ATTENDED.wireName());
    values.put(ConfigKey.CONTROL_OVERLAY, ControlOverlayMode.HINT.wireName());
    values.put(ConfigKey.MASTER_VOLUME_LIMIT_PERCENT, Integer.toString(MAXIMUM_VOLUME_PERCENT));
    values.put(ConfigKey.MUTE_MUSIC, "false");
    values.put(ConfigKey.SKIP_FIRST_LAUNCH_HINTS, "false");
    values.put(ConfigKey.FRAME_RATE_LIMIT, Integer.toString(LIMIT_UNCHANGED));
    values.put(ConfigKey.RENDER_DISTANCE_LIMIT, Integer.toString(LIMIT_UNCHANGED));
    values.put(ConfigKey.REDUCED_GRAPHICS, "false");
    values.put(ConfigKey.WINDOW_WIDTH, Integer.toString(WINDOW_SIZE_UNCHANGED));
    values.put(ConfigKey.WINDOW_HEIGHT, Integer.toString(WINDOW_SIZE_UNCHANGED));
    values.put(ConfigKey.GUI_SCALE, Integer.toString(GUI_SCALE_UNCHANGED));
    values.put(ConfigKey.RESET_PROFILE_ON_START, "false");
    values.put(ConfigKey.ACTION_QUEUE_CAPACITY, "32");
    values.put(ConfigKey.ACTION_DEADLINE_MILLIS, "2000");
    values.put(ConfigKey.GUI_MAX_WIDGETS, "500");
    values.put(ConfigKey.GUI_MAX_DEPTH, "12");
    values.put(ConfigKey.EVENT_QUEUE_CAPACITY, "256");
    values.put(ConfigKey.WAIT_MAX_TIMEOUT_MILLIS, "60000");
    values.put(ConfigKey.COMMAND_RUN_ENABLED, "true");
    values.put(ConfigKey.COMMAND_ALLOWLIST, "");
    values.put(ConfigKey.COMMAND_BLOCKLIST, String.join(",", DEFAULT_COMMAND_BLOCKLIST));
    values.put(ConfigKey.DIAGNOSTICS_ENABLED, "true");
    values.put(ConfigKey.EVIDENCE_ENABLED, "true");
    values.put(ConfigKey.EVIDENCE_KEEP_RUNS, "20");
    values.put(ConfigKey.EVIDENCE_SNAPSHOT_RING_SIZE, "200");
    values.put(ConfigKey.COMPANION_FEED_MAX_RATE_PER_SECOND, "5");
    return Collections.unmodifiableMap(values);
  }

  public RuntimeProfile runtimeProfile() {
    return this.enumValue(ConfigKey.RUNTIME_PROFILE, RuntimeProfile.class);
  }

  public boolean enabled() {
    return Boolean.parseBoolean(this.value(ConfigKey.ENABLED));
  }

  public String bindAddress() {
    return this.value(ConfigKey.BIND_ADDRESS);
  }

  public int port() {
    return this.intValue(ConfigKey.PORT);
  }

  public boolean remoteConnections() {
    return Boolean.parseBoolean(this.value(ConfigKey.REMOTE_CONNECTIONS));
  }

  public boolean authentication() {
    return Boolean.parseBoolean(this.value(ConfigKey.AUTHENTICATION));
  }

  public int rateLimitPerSecond() {
    return this.intValue(ConfigKey.RATE_LIMIT_PER_SECOND);
  }

  public int rateLimitBurst() {
    return this.intValue(ConfigKey.RATE_LIMIT_BURST);
  }

  public List<String> allowedOrigins() {
    String value = this.value(ConfigKey.ALLOWED_ORIGINS);
    if (value.isEmpty()) {
      return List.of();
    }

    return List.of(value.split(","));
  }

  public boolean disablePauseOnLostFocus() {
    return Boolean.parseBoolean(this.value(ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS));
  }

  public int screenshotRateLimitPerSecond() {
    return this.intValue(ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND);
  }

  public int screenshotMaxWindowPixels() {
    return this.intValue(ConfigKey.SCREENSHOT_MAX_WINDOW_PIXELS);
  }

  public int maxBinaryFrameBytes() {
    return this.intValue(ConfigKey.MAX_BINARY_FRAME_BYTES);
  }

  public ControlAccess controlAccess() {
    return this.enumValue(ConfigKey.CONTROL_ACCESS, ControlAccess.class);
  }

  public boolean allowMultiplayerControl() {
    return Boolean.parseBoolean(this.value(ConfigKey.ALLOW_MULTIPLAYER_CONTROL));
  }

  public ServerCooperation serverCooperation() {
    return this.enumValue(ConfigKey.SERVER_COOPERATION, ServerCooperation.class);
  }

  public MouseGrabPolicy mouseGrabPolicy() {
    return this.enumValue(ConfigKey.MOUSE_GRAB_POLICY, MouseGrabPolicy.class);
  }

  public ControlOverlayMode controlOverlay() {
    return this.enumValue(ConfigKey.CONTROL_OVERLAY, ControlOverlayMode.class);
  }

  public int masterVolumeLimitPercent() {
    return this.intValue(ConfigKey.MASTER_VOLUME_LIMIT_PERCENT);
  }

  public boolean muteMusic() {
    return Boolean.parseBoolean(this.value(ConfigKey.MUTE_MUSIC));
  }

  public boolean skipFirstLaunchHints() {
    return Boolean.parseBoolean(this.value(ConfigKey.SKIP_FIRST_LAUNCH_HINTS));
  }

  public int frameRateLimit() {
    return this.intValue(ConfigKey.FRAME_RATE_LIMIT);
  }

  public int renderDistanceLimit() {
    return this.intValue(ConfigKey.RENDER_DISTANCE_LIMIT);
  }

  public boolean reducedGraphics() {
    return Boolean.parseBoolean(this.value(ConfigKey.REDUCED_GRAPHICS));
  }

  public int windowWidth() {
    return this.intValue(ConfigKey.WINDOW_WIDTH);
  }

  public int windowHeight() {
    return this.intValue(ConfigKey.WINDOW_HEIGHT);
  }

  public int guiScale() {
    return this.intValue(ConfigKey.GUI_SCALE);
  }

  public boolean hasWindowSize() {
    return this.windowWidth() > WINDOW_SIZE_UNCHANGED
        && this.windowHeight() > WINDOW_SIZE_UNCHANGED;
  }

  public boolean resetProfileOnStart() {
    return Boolean.parseBoolean(this.value(ConfigKey.RESET_PROFILE_ON_START));
  }

  public int actionQueueCapacity() {
    return this.intValue(ConfigKey.ACTION_QUEUE_CAPACITY);
  }

  public int actionDeadlineMillis() {
    return this.intValue(ConfigKey.ACTION_DEADLINE_MILLIS);
  }

  public int guiMaxWidgets() {
    return this.intValue(ConfigKey.GUI_MAX_WIDGETS);
  }

  public int guiMaxDepth() {
    return this.intValue(ConfigKey.GUI_MAX_DEPTH);
  }

  public int eventQueueCapacity() {
    return this.intValue(ConfigKey.EVENT_QUEUE_CAPACITY);
  }

  public int waitMaxTimeoutMillis() {
    return this.intValue(ConfigKey.WAIT_MAX_TIMEOUT_MILLIS);
  }

  public boolean commandRunEnabled() {
    return Boolean.parseBoolean(this.value(ConfigKey.COMMAND_RUN_ENABLED));
  }

  public List<String> commandAllowlist() {
    return this.commandRoots(ConfigKey.COMMAND_ALLOWLIST);
  }

  public List<String> commandBlocklist() {
    return this.commandRoots(ConfigKey.COMMAND_BLOCKLIST);
  }

  public boolean diagnosticsEnabled() {
    return Boolean.parseBoolean(this.value(ConfigKey.DIAGNOSTICS_ENABLED));
  }

  public boolean evidenceEnabled() {
    return Boolean.parseBoolean(this.value(ConfigKey.EVIDENCE_ENABLED));
  }

  public int evidenceKeepRuns() {
    return this.intValue(ConfigKey.EVIDENCE_KEEP_RUNS);
  }

  public int evidenceSnapshotRingSize() {
    return this.intValue(ConfigKey.EVIDENCE_SNAPSHOT_RING_SIZE);
  }

  public int companionFeedMaxRatePerSecond() {
    return this.intValue(ConfigKey.COMPANION_FEED_MAX_RATE_PER_SECOND);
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

  public ToolkitConfig with(ConfigKey key, String value) {
    Properties updated = new Properties();
    updated.putAll(this.properties);
    updated.setProperty(key.wireName(), value);
    return new ToolkitConfig(updated);
  }

  public ToolkitConfig with(ConfigKey key, boolean value) {
    return this.with(key, Boolean.toString(value));
  }

  public ToolkitConfig with(ConfigKey key, int value) {
    return this.with(key, Integer.toString(value));
  }

  public String value(ConfigKey key) {
    return this.properties.getProperty(key.wireName(), DEFAULT_VALUES.get(key));
  }

  public String property(String key) {
    return this.properties.getProperty(key, "");
  }

  public Map<String, String> values() {
    Map<String, String> values = new LinkedHashMap<>();
    DEFAULT_VALUES.keySet().forEach(key -> values.put(key.wireName(), this.value(key)));
    return values;
  }

  public Map<String, String> unknownValues() {
    Map<String, String> unknown = new TreeMap<>();
    for (String key : this.properties.stringPropertyNames()) {
      if (WireNamed.fromWireName(ConfigKey.class, key) == null) {
        unknown.put(key, this.properties.getProperty(key));
      }
    }

    return unknown;
  }

  private <E extends Enum<E> & WireNamed> E enumValue(ConfigKey key, Class<E> type) {
    E value = WireNamed.fromWireName(type, this.value(key));
    if (value == null) {
      return WireNamed.fromWireName(type, DEFAULT_VALUES.get(key));
    }

    return value;
  }

  private int intValue(ConfigKey key) {
    try {
      return Integer.parseInt(this.value(key).trim());
    } catch (NumberFormatException e) {
      return Integer.parseInt(DEFAULT_VALUES.get(key));
    }
  }

  private List<String> commandRoots(ConfigKey key) {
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
