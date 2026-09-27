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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsEndpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsSettingsReader {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private ObsSettingsReader() {}

  public static ObsSettings read(ToolkitConfig config) {
    String url = value(config, ObsConfigKey.OBS_WEBSOCKET_URL);
    if (url.isEmpty()) {
      return null;
    }

    ObsEndpoint endpoint = ObsEndpoint.parse(url);
    if (endpoint == null) {
      log.warn(
          "{}={} is not a ws://host:port address and is refused, OBS stays unavailable.",
          ObsConfigKey.OBS_WEBSOCKET_URL,
          url);
      return null;
    }

    if (!endpoint.isLoopback()) {
      log.warn(
          "{}={} is not a loopback address and is refused, OBS stays unavailable.",
          ObsConfigKey.OBS_WEBSOCKET_URL,
          url);
      return null;
    }

    String passwordFile = value(config, ObsConfigKey.OBS_WEBSOCKET_PASSWORD_FILE);
    if (!passwordFile.isEmpty() && !ObsPasswordFile.isFileNameWithinDirectory(passwordFile)) {
      log.warn(
          "{}={} leaves the configuration directory and is refused, OBS stays unavailable.",
          ObsConfigKey.OBS_WEBSOCKET_PASSWORD_FILE,
          passwordFile);
      return null;
    }

    return new ObsSettings(
        endpoint,
        passwordFile,
        value(config, ObsConfigKey.OBS_SCENE),
        value(config, ObsConfigKey.OBS_MARKER_TEXT_SOURCE),
        requestTimeoutMillis(config));
  }

  static int requestTimeoutMillis(ToolkitConfig config) {
    String value = value(config, ObsConfigKey.OBS_REQUEST_TIMEOUT_MS);
    if (value.isEmpty()) {
      return ObsSettings.DEFAULT_REQUEST_TIMEOUT_MILLIS;
    }

    try {
      int requestTimeoutMillis = Integer.parseInt(value);
      if (requestTimeoutMillis >= ObsSettings.MINIMUM_REQUEST_TIMEOUT_MILLIS
          && requestTimeoutMillis <= ObsSettings.MAXIMUM_REQUEST_TIMEOUT_MILLIS) {
        return requestTimeoutMillis;
      }
    } catch (NumberFormatException e) {
      log.debug("{}={} is not a whole number.", ObsConfigKey.OBS_REQUEST_TIMEOUT_MS, value);
    }

    log.warn(
        "{}={} is not a whole number from {} to {}, {} is used.",
        ObsConfigKey.OBS_REQUEST_TIMEOUT_MS,
        value,
        ObsSettings.MINIMUM_REQUEST_TIMEOUT_MILLIS,
        ObsSettings.MAXIMUM_REQUEST_TIMEOUT_MILLIS,
        ObsSettings.DEFAULT_REQUEST_TIMEOUT_MILLIS);
    return ObsSettings.DEFAULT_REQUEST_TIMEOUT_MILLIS;
  }

  private static String value(ToolkitConfig config, ObsConfigKey key) {
    return config.property(key.wireName()).trim();
  }
}
