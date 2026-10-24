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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorGlide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.EasingCurves;
import java.util.function.Consumer;

public final class CursorGlideTracker {

  private final VirtualCursor virtualCursor;
  private GlideInProgress current;

  public CursorGlideTracker(VirtualCursor virtualCursor) {
    this.virtualCursor = virtualCursor;
  }

  public void schedule(
      String sessionId, CursorSnapshot from, CursorGlide glide, Consumer<InputDelivery> deliver) {
    this.current = new GlideInProgress(sessionId, from, glide);
    this.advance(deliver);
  }

  public void advance(Consumer<InputDelivery> deliver) {
    GlideInProgress glide = this.current;
    if (glide == null) {
      return;
    }

    this.deliverStep(glide, glide.deliveredSteps + 1, deliver);
  }

  // A later cursor action starts from where this glide was headed, as it would after a jump.
  public void finish(Consumer<InputDelivery> deliver) {
    GlideInProgress glide = this.current;
    if (glide == null) {
      return;
    }

    this.deliverStep(glide, glide.ticks(), deliver);
  }

  public void cancelSession(String sessionId) {
    if (this.current != null && this.current.sessionId.equals(sessionId)) {
      this.current = null;
    }
  }

  public void cancelAll() {
    this.current = null;
  }

  private void deliverStep(GlideInProgress glide, int step, Consumer<InputDelivery> deliver) {
    glide.deliveredSteps = step;
    boolean arrived = step >= glide.ticks();
    CursorSnapshot position = arrived ? glide.glide.to() : glide.positionAt(step);
    deliver.accept(new InputDelivery.ScreenMouseMove(position.x(), position.y()));
    int pressedButton = this.virtualCursor.pressedScreenButton();
    if (pressedButton != InputContext.NO_PRESSED_BUTTON) {
      deliver.accept(
          new InputDelivery.ScreenMouseDrag(
              position.x(),
              position.y(),
              pressedButton,
              position.x() - glide.lastPosition.x(),
              position.y() - glide.lastPosition.y()));
    }
    glide.lastPosition = position;
    this.virtualCursor.moveTo(position);
    if (arrived) {
      this.current = null;
      glide.glide.arrivalDeliveries().forEach(deliver);
    }
  }

  private static final class GlideInProgress {

    private final String sessionId;
    private final CursorSnapshot from;
    private final CursorGlide glide;
    private CursorSnapshot lastPosition;
    private int deliveredSteps;

    private GlideInProgress(String sessionId, CursorSnapshot from, CursorGlide glide) {
      this.sessionId = sessionId;
      this.from = from;
      this.glide = glide;
      this.lastPosition = from;
    }

    private int ticks() {
      return this.glide.motion().durationTicks();
    }

    private CursorSnapshot positionAt(int step) {
      double progress =
          EasingCurves.eased(this.glide.motion().easing(), (double) step / this.ticks());
      CursorSnapshot to = this.glide.to();
      return new CursorSnapshot(
          this.from.x() + (to.x() - this.from.x()) * progress,
          this.from.y() + (to.y() - this.from.y()) * progress,
          CoordinateSpace.GUI);
    }
  }
}
