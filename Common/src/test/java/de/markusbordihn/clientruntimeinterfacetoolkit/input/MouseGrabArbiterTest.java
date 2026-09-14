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

package de.markusbordihn.clientruntimeinterfacetoolkit.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabDecision;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabSignals;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MouseGrabArbiterTest {

  private static final boolean TOOLKIT_DRIVES_CLIENT = true;
  private static final boolean TOOLKIT_IDLE = false;
  private static final boolean WINDOW_FOCUSED = true;
  private static final boolean WINDOW_UNFOCUSED = false;
  private static final boolean MOUSE_BUTTON_PRESSED = true;
  private static final boolean NO_MOUSE_BUTTON_PRESSED = false;
  private static final boolean MOUSE_GRABBED = true;
  private static final boolean MOUSE_FREE = false;

  private final MouseGrabArbiter arbiter = new MouseGrabArbiter();

  @Test
  @DisplayName("An idle toolkit leaves the grab to the game")
  void idleToolkitFollowsWindowFocus() {
    Assertions.assertEquals(
        MouseGrabDecision.FOLLOW_WINDOW_FOCUS,
        this.decide(
            MouseGrabPolicy.ATTENDED,
            TOOLKIT_IDLE,
            WINDOW_FOCUSED,
            NO_MOUSE_BUTTON_PRESSED,
            MOUSE_FREE));
  }

  @Test
  @DisplayName("The vanilla policy never interferes")
  void vanillaPolicyFollowsWindowFocus() {
    Assertions.assertEquals(
        MouseGrabDecision.FOLLOW_WINDOW_FOCUS,
        this.decide(
            MouseGrabPolicy.VANILLA,
            TOOLKIT_DRIVES_CLIENT,
            WINDOW_UNFOCUSED,
            NO_MOUSE_BUTTON_PRESSED,
            MOUSE_FREE));
  }

  @Test
  @DisplayName("User interaction not detected: a focused window without input keeps the grab off")
  void focusedWindowWithoutInteractionSuppressesGrab() {
    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("User interaction detected: a pressed mouse button hands the grab back")
  void pressedMouseButtonHandsGrabBack() {
    Assertions.assertEquals(
        MouseGrabDecision.FOLLOW_WINDOW_FOCUS,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("User interaction detected: an existing grab counts as a user at the window")
  void existingGrabHandsGrabBack() {
    Assertions.assertEquals(
        MouseGrabDecision.FOLLOW_WINDOW_FOCUS,
        this.attended(
            TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_GRABBED));
  }

  @Test
  @DisplayName("A released mouse button keeps the user in control")
  void takeOverSurvivesTheReleasedButton() {
    this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, MOUSE_BUTTON_PRESSED, MOUSE_FREE);

    Assertions.assertEquals(
        MouseGrabDecision.FOLLOW_WINDOW_FOCUS,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("An unfocused window with a grabbed mouse releases the grab")
  void unfocusedWindowWithGrabbedMouseReleasesGrab() {
    Assertions.assertEquals(
        MouseGrabDecision.RELEASE_AND_SUPPRESS_GRAB,
        this.attended(
            TOOLKIT_DRIVES_CLIENT, WINDOW_UNFOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_GRABBED));
  }

  @Test
  @DisplayName("An unfocused window with a free mouse only suppresses the grab")
  void unfocusedWindowWithFreeMouseSuppressesGrab() {
    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.attended(
            TOOLKIT_DRIVES_CLIENT, WINDOW_UNFOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("Losing the window focus arms the suppression again")
  void lostFocusArmsSuppressionAgain() {
    this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, MOUSE_BUTTON_PRESSED, MOUSE_FREE);
    this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_UNFOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE);

    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("The never policy ignores a pressed mouse button")
  void neverPolicyIgnoresInteraction() {
    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.decide(
            MouseGrabPolicy.NEVER,
            TOOLKIT_DRIVES_CLIENT,
            WINDOW_FOCUSED,
            MOUSE_BUTTON_PRESSED,
            MOUSE_FREE));
  }

  @Test
  @DisplayName("The never policy releases a grab that is already active")
  void neverPolicyReleasesAnActiveGrab() {
    Assertions.assertEquals(
        MouseGrabDecision.RELEASE_AND_SUPPRESS_GRAB,
        this.decide(
            MouseGrabPolicy.NEVER,
            TOOLKIT_DRIVES_CLIENT,
            WINDOW_FOCUSED,
            NO_MOUSE_BUTTON_PRESSED,
            MOUSE_GRABBED));
  }

  @Test
  @DisplayName("An idle toolkit forgets the take over")
  void idleToolkitForgetsTheTakeOver() {
    this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, MOUSE_BUTTON_PRESSED, MOUSE_FREE);
    this.attended(TOOLKIT_IDLE, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE);

    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  @Test
  @DisplayName("Resetting arms the suppression again")
  void resetArmsSuppressionAgain() {
    this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, MOUSE_BUTTON_PRESSED, MOUSE_FREE);
    this.arbiter.reset();

    Assertions.assertEquals(
        MouseGrabDecision.SUPPRESS_GRAB,
        this.attended(TOOLKIT_DRIVES_CLIENT, WINDOW_FOCUSED, NO_MOUSE_BUTTON_PRESSED, MOUSE_FREE));
  }

  private MouseGrabDecision attended(
      boolean toolkitDrivesClient,
      boolean windowFocused,
      boolean mouseButtonPressed,
      boolean mouseGrabbed) {
    return this.decide(
        MouseGrabPolicy.ATTENDED,
        toolkitDrivesClient,
        windowFocused,
        mouseButtonPressed,
        mouseGrabbed);
  }

  private MouseGrabDecision decide(
      MouseGrabPolicy policy,
      boolean toolkitDrivesClient,
      boolean windowFocused,
      boolean mouseButtonPressed,
      boolean mouseGrabbed) {
    return this.arbiter.decide(
        new MouseGrabSignals(
            policy, toolkitDrivesClient, windowFocused, mouseButtonPressed, mouseGrabbed));
  }
}
