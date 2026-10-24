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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class VirtualCursor {

  private final AtomicReference<CursorSnapshot> position = new AtomicReference<>();
  private final AtomicReference<CursorSnapshot> previousTickPosition = new AtomicReference<>();
  private final AtomicReference<CursorSnapshot> pulse = new AtomicReference<>();
  private final AtomicLong tick = new AtomicLong();
  private final AtomicLong pulseTick = new AtomicLong();
  private final AtomicInteger pressedScreenButton =
      new AtomicInteger(InputContext.NO_PRESSED_BUTTON);

  public CursorSnapshot resolve(InputEnvironment environment) {
    CursorSnapshot current = this.position.get();
    if (current == null) {
      return environment.mouseCursor();
    }

    return current;
  }

  public void beginTick() {
    this.previousTickPosition.set(this.position.get());
    this.tick.incrementAndGet();
  }

  public void moveTo(CursorSnapshot cursor) {
    this.position.set(cursor);
  }

  public CursorSnapshot position() {
    return this.position.get();
  }

  public int pressedScreenButton() {
    return this.pressedScreenButton.get();
  }

  // Mirrors MouseHandler.onPress: a press makes its button the dragged one, any release ends it.
  public void trackScreenButton(InputDelivery.ScreenMouseButton screenMouseButton) {
    this.pressedScreenButton.set(
        screenMouseButton.pressed() ? screenMouseButton.button() : InputContext.NO_PRESSED_BUTTON);
    if (screenMouseButton.pressed()) {
      this.pulseAt(
          new CursorSnapshot(
              screenMouseButton.guiX(), screenMouseButton.guiY(), CoordinateSpace.GUI));
    }
  }

  public void pulseAtPosition() {
    CursorSnapshot current = this.position.get();
    if (current != null) {
      this.pulseAt(current);
    }
  }

  public PointerFrame pointerFrame() {
    CursorSnapshot current = this.position.get();
    if (current == null) {
      return PointerFrame.NONE;
    }

    CursorSnapshot previous = this.previousTickPosition.get();
    long pulseAgeTicks = this.tick.get() - this.pulseTick.get();
    CursorSnapshot visiblePulse = null;
    if (pulseAgeTicks < PointerFrame.PULSE_TICKS) {
      visiblePulse = this.pulse.get();
    }

    return new PointerFrame(
        previous == null ? current : previous, current, visiblePulse, (int) pulseAgeTicks);
  }

  public void reset() {
    this.position.set(null);
    this.previousTickPosition.set(null);
    this.pulse.set(null);
    this.pressedScreenButton.set(InputContext.NO_PRESSED_BUTTON);
  }

  private void pulseAt(CursorSnapshot at) {
    this.pulse.set(at);
    this.pulseTick.set(this.tick.get());
  }
}
