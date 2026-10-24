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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FocusPauseGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static Boolean playerPreference;

  private FocusPauseGuard() {}

  public static void apply(boolean suppressPause) {
    if (suppressPause) {
      suppress();
      return;
    }

    restore();
  }

  public static void restore() {
    if (playerPreference == null) {
      return;
    }

    Options options = Minecraft.getInstance().options;
    options.pauseOnLostFocus = playerPreference;
    log.info("Restored pauseOnLostFocus to {}.", playerPreference);
    playerPreference = null;
    overwriteSuppressedValueInOptionsFile(options);
  }

  static boolean holdsOptions() {
    return playerPreference != null;
  }

  private static void overwriteSuppressedValueInOptionsFile(Options options) {
    OptionsFileSaver.saveWhenNoOverrideHeld(options, true);
  }

  private static void suppress() {
    if (playerPreference != null) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    playerPreference = minecraft.options.pauseOnLostFocus;
    minecraft.options.pauseOnLostFocus = false;
    log.info("Disabled pauseOnLostFocus while a runtime interface session is connected.");
  }
}
