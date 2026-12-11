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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabDecision;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabSignals;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.MouseGrabArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.sdl.SDLMouse;

public final class MouseGrabGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final MouseGrabArbiter arbiter = new MouseGrabArbiter();

  private static boolean suppressing;

  private MouseGrabGuard() {}

  public static void apply(MouseGrabPolicy policy, boolean toolkitDrivesClient) {
    if (!guardIsArmed(policy, toolkitDrivesClient) && !suppressing) {
      arbiter.reset();
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft == null || minecraft.getWindow() == null) {
      return;
    }

    MouseHandler mouseHandler = minecraft.mouseHandler;
    boolean windowFocused = WindowFocus.isFocusedAccordingToOperatingSystem(minecraft);
    boolean mouseButtonPressed =
        (SDLMouse.SDL_GetMouseState(null, null)
                & (SDLMouse.SDL_BUTTON_LMASK | SDLMouse.SDL_BUTTON_MMASK | SDLMouse.SDL_BUTTON_RMASK))
            != 0;
    MouseGrabDecision decision =
        arbiter.decide(
            new MouseGrabSignals(
                policy,
                toolkitDrivesClient,
                windowFocused,
                mouseButtonPressed,
                mouseHandler.isMouseGrabbed()));

    if (!decision.suppressesGrab()) {
      handBackToVanilla(minecraft, windowFocused, mouseButtonPressed);
      return;
    }

    if (!suppressing) {
      suppressing = true;
      log.info("Suppressing mouse grabs while the client runs unattended (policy {}).", policy);
    }

    makeGrabMouseANoOp(minecraft);
    if (decision.releasesGrab()) {
      mouseHandler.releaseMouse();
    }
  }

  public static void keepGrabsSuppressed() {
    if (!suppressing) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft != null) {
      makeGrabMouseANoOp(minecraft);
    }
  }

  public static boolean isSuppressing() {
    return suppressing;
  }

  public static void restore() {
    arbiter.reset();
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft == null || minecraft.getWindow() == null) {
      suppressing = false;
      return;
    }

    handBackToVanilla(minecraft, WindowFocus.isFocusedAccordingToOperatingSystem(minecraft), false);
  }

  private static boolean guardIsArmed(MouseGrabPolicy policy, boolean toolkitDrivesClient) {
    return policy != MouseGrabPolicy.VANILLA && toolkitDrivesClient;
  }

  private static void makeGrabMouseANoOp(Minecraft minecraft) {
    minecraft.getWindow().focused = false;
  }

  private static void handBackToVanilla(
      Minecraft minecraft, boolean windowFocused, boolean mouseButtonPressed) {
    if (!suppressing) {
      return;
    }

    suppressing = false;
    minecraft.getWindow().focused = windowFocused;
    log.info("Handing mouse grabs back to the game.");
    grabMouseForTheSwallowedClick(minecraft, mouseButtonPressed);
  }

  private static void grabMouseForTheSwallowedClick(
      Minecraft minecraft, boolean mouseButtonPressed) {
    if (mouseButtonPressed
        && minecraft.gui.screen() == null
        && !minecraft.mouseHandler.isMouseGrabbed()) {
      minecraft.mouseHandler.grabMouse();
    }
  }
}
