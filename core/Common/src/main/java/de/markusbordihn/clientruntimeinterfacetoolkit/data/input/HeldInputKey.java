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

import java.util.Objects;

public record HeldInputKey(Kind kind, int code) {

  public HeldInputKey {
    Objects.requireNonNull(kind, "kind");
  }

  public static HeldInputKey boundKey(int keyCode) {
    return new HeldInputKey(Kind.BOUND_KEY, keyCode);
  }

  public static HeldInputKey screenKey(int keyCode) {
    return new HeldInputKey(Kind.SCREEN_KEY, keyCode);
  }

  public static HeldInputKey mouseButton(MouseButton button) {
    return new HeldInputKey(Kind.MOUSE_BUTTON, button.code());
  }

  public static HeldInputKey playerControl(PlayerControl control) {
    return new HeldInputKey(Kind.PLAYER_CONTROL, control.ordinal());
  }

  public enum Kind {
    BOUND_KEY,
    SCREEN_KEY,
    MOUSE_BUTTON,
    PLAYER_CONTROL
  }
}
