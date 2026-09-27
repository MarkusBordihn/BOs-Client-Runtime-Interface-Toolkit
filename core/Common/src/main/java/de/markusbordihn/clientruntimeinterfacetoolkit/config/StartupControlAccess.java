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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class StartupControlAccess {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static ControlAccess startupValue;

  private StartupControlAccess() {}

  public static synchronized ToolkitConfig pin(ToolkitConfig config) {
    if (startupValue == null) {
      startupValue = config.controlAccess();
      log.info(
          "{}={} was read at client start and stays in effect until this client is restarted.",
          ConfigKey.CONTROL_ACCESS,
          startupValue.wireName());
      return config;
    }

    if (startupValue == config.controlAccess()) {
      return config;
    }

    log.warn(
        "{}={} is ignored, this client started with {} and only a restart changes it.",
        ConfigKey.CONTROL_ACCESS,
        config.controlAccess().wireName(),
        startupValue.wireName());
    return ToolkitConfigLoader.INSTANCE.sanitize(
        config.with(ConfigKey.CONTROL_ACCESS, startupValue.wireName()));
  }

  static synchronized void forget() {
    startupValue = null;
  }
}
