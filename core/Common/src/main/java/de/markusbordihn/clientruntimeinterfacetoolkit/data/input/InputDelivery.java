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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.input;

public sealed interface InputDelivery {

  sealed interface ScreenPointer extends InputDelivery {
    double guiX();

    double guiY();
  }

  record ScreenKey(int keyCode, int scanCode, int glfwModifiers, boolean pressed)
      implements InputDelivery {}

  record ScreenCharacter(int codePoint, int glfwModifiers) implements InputDelivery {}

  record ScreenMouseMove(double guiX, double guiY) implements ScreenPointer {}

  record ScreenMouseButton(double guiX, double guiY, int button, boolean pressed)
      implements ScreenPointer {}

  record ScreenMouseDrag(double guiX, double guiY, int button, double dragX, double dragY)
      implements ScreenPointer {}

  record ScreenMouseScroll(double guiX, double guiY, double delta) implements ScreenPointer {}

  record ContainerSlotClick(int slotIndex, int button, boolean quickMove)
      implements InputDelivery {}

  record BoundKey(int keyCode, boolean pressed) implements InputDelivery {}

  record BoundKeyClick(int keyCode) implements InputDelivery {}

  record BoundMouseButton(int button, boolean pressed) implements InputDelivery {}

  record BoundMouseButtonClick(int button) implements InputDelivery {}

  record PlayerControlState(PlayerControl control, boolean pressed) implements InputDelivery {}

  record ReleaseAllBindings() implements InputDelivery {}

  record TurnPlayer(double yawTurnUnits, double pitchTurnUnits) implements InputDelivery {}

  record SwapHotbarPaint(double delta) implements InputDelivery {}

  record SelectHotbarSlot(int slot) implements InputDelivery {}

  record PauseGame() implements InputDelivery {}
}
