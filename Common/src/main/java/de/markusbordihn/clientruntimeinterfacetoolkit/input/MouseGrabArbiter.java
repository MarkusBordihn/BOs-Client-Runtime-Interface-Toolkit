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

public final class MouseGrabArbiter {

  private boolean userTookOverMouse;

  private static boolean userInteractsWithWindow(MouseGrabSignals signals) {
    return signals.hardwareMouseButtonPressed() || signals.mouseGrabbed();
  }

  public MouseGrabDecision decide(MouseGrabSignals signals) {
    if (signals.policy() == MouseGrabPolicy.VANILLA || !signals.toolkitDrivesClient()) {
      this.userTookOverMouse = false;
      return MouseGrabDecision.FOLLOW_WINDOW_FOCUS;
    }

    if (!signals.windowFocused()) {
      this.userTookOverMouse = false;
    } else if (signals.policy() == MouseGrabPolicy.ATTENDED && userInteractsWithWindow(signals)) {
      this.userTookOverMouse = true;
    }

    if (this.userTookOverMouse) {
      return MouseGrabDecision.FOLLOW_WINDOW_FOCUS;
    }

    if (signals.mouseGrabbed()) {
      return MouseGrabDecision.RELEASE_AND_SUPPRESS_GRAB;
    }

    return MouseGrabDecision.SUPPRESS_GRAB;
  }

  public void reset() {
    this.userTookOverMouse = false;
  }
}
