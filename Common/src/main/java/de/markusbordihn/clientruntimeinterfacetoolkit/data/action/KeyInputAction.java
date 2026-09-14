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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import java.util.List;
import java.util.Objects;

public record KeyInputAction(
    String keyName,
    int keyCode,
    KeySource keySource,
    KeyAction keyAction,
    List<KeyModifier> modifiers,
    int holdTicks)
    implements ClientAction {

  public static final String COMMAND = "input.key";

  public KeyInputAction {
    Objects.requireNonNull(keyName, "keyName");
    Objects.requireNonNull(keySource, "keySource");
    Objects.requireNonNull(keyAction, "keyAction");
    modifiers = List.copyOf(modifiers);
  }

  public KeyInputAction withKeyCode(int keyCode) {
    return new KeyInputAction(
        this.keyName, keyCode, this.keySource, this.keyAction, this.modifiers, this.holdTicks);
  }

  @Override
  public String command() {
    return COMMAND;
  }

  @Override
  public boolean batchable() {
    return this.holdTicks <= 0;
  }

  public int glfwModifiers() {
    int bits = 0;
    for (KeyModifier modifier : this.modifiers) {
      bits |= modifier.glfwModifierBit();
    }

    return bits;
  }
}
