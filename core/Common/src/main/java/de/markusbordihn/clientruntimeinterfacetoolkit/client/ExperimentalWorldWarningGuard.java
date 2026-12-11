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

import com.mojang.blaze3d.platform.InputConstants;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.lang.ref.WeakReference;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ExperimentalWorldWarningGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final String WARNING_TITLE_KEY = "selectWorld.backupQuestion.experimental";
  private static final String FORGE_CONFIRM_SCREEN_PROCEED_KEY = "gui.proceed";
  private static final String VANILLA_BACKUP_SCREEN_LOAD_WITHOUT_BACKUP_KEY =
      "selectWorld.backupJoinSkipButton";
  private static final Set<String> LOAD_BUTTON_KEYS =
      Set.of(FORGE_CONFIRM_SCREEN_PROCEED_KEY, VANILLA_BACKUP_SCREEN_LOAD_WITHOUT_BACKUP_KEY);

  // Minecraft.runTick catches up several ticks before the pressed button closes the screen.
  private static WeakReference<Screen> confirmedScreen = new WeakReference<>(null);

  private ExperimentalWorldWarningGuard() {}

  public static void apply(boolean confirmWarning, boolean toolkitAttached) {
    if (!confirmWarning || !toolkitAttached) {
      return;
    }

    Screen screen = Minecraft.getInstance().gui.screen();
    if (screen == null
        || screen == confirmedScreen.get()
        || !WARNING_TITLE_KEY.equals(ScreenStateCapture.translationKeyOf(screen.getTitle()))) {
      return;
    }

    for (GuiEventListener child : screen.children()) {
      if (child instanceof Button button
          && button.active
          && LOAD_BUTTON_KEYS.contains(ScreenStateCapture.translationKeyOf(button.getMessage()))) {
        confirmedScreen = new WeakReference<>(screen);
        log.info("Confirmed the experimental settings warning of the world being loaded.");
        button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
        return;
      }
    }
  }
}
