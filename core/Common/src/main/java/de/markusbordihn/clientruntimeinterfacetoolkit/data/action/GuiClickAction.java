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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import java.util.List;
import java.util.Objects;

public record GuiClickAction(
    WidgetTarget target,
    MouseButton button,
    List<KeyModifier> modifiers,
    int waitTicks,
    String requiredScreen,
    String expectedScreen,
    CursorMotion motion)
    implements GuiAction {

  public static final String COMMAND = "gui.click";
  public static final String NO_EXPECTED_SCREEN = "";

  public GuiClickAction {
    Objects.requireNonNull(target, "target");
    Objects.requireNonNull(button, "button");
    Objects.requireNonNull(requiredScreen, "requiredScreen");
    Objects.requireNonNull(expectedScreen, "expectedScreen");
    Objects.requireNonNull(motion, "motion");
    modifiers = List.copyOf(modifiers);
  }

  public GuiClickAction(
      WidgetTarget target,
      MouseButton button,
      List<KeyModifier> modifiers,
      int waitTicks,
      String requiredScreen,
      String expectedScreen) {
    this(target, button, modifiers, waitTicks, requiredScreen, expectedScreen, CursorMotion.JUMP);
  }

  public boolean expectsScreen() {
    return !this.expectedScreen.isEmpty();
  }

  @Override
  public String command() {
    return COMMAND;
  }

  public int glfwModifiers() {
    return KeyModifier.glfwModifiers(this.modifiers);
  }
}
