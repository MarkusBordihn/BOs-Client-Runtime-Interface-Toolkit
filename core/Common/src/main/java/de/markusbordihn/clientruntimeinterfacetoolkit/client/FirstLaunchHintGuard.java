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
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FirstLaunchHintGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static boolean applied;

  private FirstLaunchHintGuard() {}

  public static void apply(boolean skipFirstLaunchHints) {
    Minecraft minecraft = Minecraft.getInstance();
    if (applied || !skipFirstLaunchHints || isStartupResourceLoadRunning(minecraft)) {
      return;
    }

    applied = true;
    Options options = minecraft.options;
    boolean changed = false;
    if (minecraft.screen instanceof AccessibilityOnboardingScreen onboardingScreen) {
      onboardingScreen.onClose();
      changed = true;
    } else if (options.onboardAccessibility) {
      options.onboardAccessibility = false;
      changed = true;
    }
    if (options.tutorialStep != TutorialSteps.NONE) {
      minecraft.getTutorial().setStep(TutorialSteps.NONE);
      changed = true;
    }
    if (!options.joinedFirstServer
        || !options.skipMultiplayerWarning
        || !options.hideBundleTutorial
        || options.realmsNotifications().get()) {
      options.joinedFirstServer = true;
      options.skipMultiplayerWarning = true;
      options.hideBundleTutorial = true;
      options.realmsNotifications().set(false);
      changed = true;
    }
    if (!changed) {
      return;
    }

    options.save();
    log.info("Skipped the first launch hints of this client.");
  }

  private static boolean isStartupResourceLoadRunning(Minecraft minecraft) {
    return minecraft.getOverlay() != null;
  }
}
