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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import java.util.Map;
import java.util.Properties;

public final class ToolkitConfigLoader extends ConfigLoader<ToolkitConfig> {

  public static final String FILE_NAME = "toolkit.properties";

  public static final ToolkitConfigLoader INSTANCE = new ToolkitConfigLoader();

  private static final int MINIMUM_PORT = 1;
  private static final int MAXIMUM_PORT = 65535;
  private static final int MINIMUM_RATE_LIMIT = 1;
  private static final int MINIMUM_WINDOW_PIXELS = 1280 * 720;

  private static final String HEADER =
      """
      # Client Runtime Interface Toolkit
      #
      # enabled                          Starts the local runtime interface on client start.
      # bind_address                     Listen address. Only loopback addresses are accepted.
      # port                             Listen port of the WebSocket and HTTP status endpoint.
      # remote_connections               Reserved. A value of true is refused and logged.
      # authentication                   Reserved. A value of false is refused and logged.
      # rate_limit_per_second            Sustained request budget per authenticated session.
      # rate_limit_burst                 Maximum burst above the sustained budget.
      # allowed_origins                  Comma separated browser origins allowed to upgrade.
      #                                  Empty blocks all.
      # disable_pause_on_lost_focus      Keeps the game running while a session is attached, so a
      #                                  screenshot of an unfocused window still renders.
      # screenshot_rate_limit_per_second Screenshot budget per client, at most 10.
      # screenshot_max_window_pixels     Refuses space=window captures above this many pixels.
      # max_binary_frame_bytes           Upper bound for an encoded image frame, at most 32 MiB.
      """;

  private ToolkitConfigLoader() {
    super(FILE_NAME, HEADER);
  }

  @Override
  public ToolkitConfig sanitize(ToolkitConfig config) {
    ToolkitConfig sanitized = config;
    if (sanitized.remoteConnections()) {
      log.warn(
          "remote_connections=true is refused, the runtime interface stays on {}.",
          ToolkitConfig.LOOPBACK_ADDRESS);
      sanitized = sanitized.with(ToolkitConfig.KEY_REMOTE_CONNECTIONS, false);
    }
    if (!sanitized.isLoopbackBindAddress()) {
      log.warn(
          "bind_address={} is not a loopback address and is refused, falling back to {}.",
          sanitized.bindAddress(),
          ToolkitConfig.LOOPBACK_ADDRESS);
      sanitized = sanitized.with(ToolkitConfig.KEY_BIND_ADDRESS, ToolkitConfig.LOOPBACK_ADDRESS);
    }
    if (!sanitized.authentication()) {
      log.warn("authentication=false is refused, authentication stays enabled.");
      sanitized = sanitized.with(ToolkitConfig.KEY_AUTHENTICATION, true);
    }
    return sanitized;
  }

  @Override
  protected ToolkitConfig defaultConfig() {
    return ToolkitConfig.DEFAULT;
  }

  @Override
  protected ToolkitConfig fromProperties(Properties properties) {
    ToolkitConfig defaults = ToolkitConfig.DEFAULT;
    normalizeBoolean(properties, ToolkitConfig.KEY_ENABLED, defaults.enabled());
    normalizeString(properties, ToolkitConfig.KEY_BIND_ADDRESS, defaults.bindAddress());
    normalizeInt(properties, ToolkitConfig.KEY_PORT, defaults.port(), MINIMUM_PORT, MAXIMUM_PORT);
    normalizeBoolean(
        properties, ToolkitConfig.KEY_REMOTE_CONNECTIONS, defaults.remoteConnections());
    normalizeBoolean(properties, ToolkitConfig.KEY_AUTHENTICATION, defaults.authentication());
    normalizeInt(
        properties,
        ToolkitConfig.KEY_RATE_LIMIT_PER_SECOND,
        defaults.rateLimitPerSecond(),
        MINIMUM_RATE_LIMIT,
        Integer.MAX_VALUE);
    normalizeInt(
        properties,
        ToolkitConfig.KEY_RATE_LIMIT_BURST,
        defaults.rateLimitBurst(),
        MINIMUM_RATE_LIMIT,
        Integer.MAX_VALUE);
    normalizeStringList(properties, ToolkitConfig.KEY_ALLOWED_ORIGINS, defaults.allowedOrigins());
    normalizeBoolean(
        properties,
        ToolkitConfig.KEY_DISABLE_PAUSE_ON_LOST_FOCUS,
        defaults.disablePauseOnLostFocus());
    normalizeInt(
        properties,
        ToolkitConfig.KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND,
        defaults.screenshotRateLimitPerSecond(),
        MINIMUM_RATE_LIMIT,
        ToolkitConfig.MAX_SCREENSHOT_RATE_LIMIT_PER_SECOND);
    normalizeInt(
        properties,
        ToolkitConfig.KEY_SCREENSHOT_MAX_WINDOW_PIXELS,
        defaults.screenshotMaxWindowPixels(),
        MINIMUM_WINDOW_PIXELS,
        Integer.MAX_VALUE);
    normalizeInt(
        properties,
        ToolkitConfig.KEY_MAX_BINARY_FRAME_BYTES,
        defaults.maxBinaryFrameBytes(),
        ToolkitConfig.MAX_TEXT_FRAME_BYTES,
        ToolkitConfig.MAX_BINARY_FRAME_BYTES_CEILING);
    return new ToolkitConfig(properties);
  }

  @Override
  protected Map<String, String> toProperties(ToolkitConfig config) {
    return config.values();
  }
}
