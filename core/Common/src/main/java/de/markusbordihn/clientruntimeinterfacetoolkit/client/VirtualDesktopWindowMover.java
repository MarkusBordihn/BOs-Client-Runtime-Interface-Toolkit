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
import java.util.Locale;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Holds no JNA reference, so other systems never load the Windows-only WindowsGameWindowMover.
public final class VirtualDesktopWindowMover {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private VirtualDesktopWindowMover() {}

  public static void moveToOtherDesktop() {
    if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
      log.debug("Virtual desktops are only supported on Windows, the game window stays put.");
      return;
    }

    Thread mover =
        new Thread(
            VirtualDesktopWindowMover::moveGameWindow, Constants.MOD_ID + "-virtual-desktop");
    mover.setDaemon(true);
    mover.start();
  }

  private static void moveGameWindow() {
    try {
      WindowsGameWindowMover.moveGameWindowToOtherDesktop();
    } catch (RuntimeException | LinkageError e) {
      log.warn("Unable to move the game window to another virtual desktop, it stays here.", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
