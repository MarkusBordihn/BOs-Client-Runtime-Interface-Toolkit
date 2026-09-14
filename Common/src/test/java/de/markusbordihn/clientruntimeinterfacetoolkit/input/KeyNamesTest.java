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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KeyNamesTest {

  @Test
  @DisplayName("Resolves letters, digits and the space bar to their GLFW codes")
  void resolvesPrintableKeys() {
    Assertions.assertEquals(65, KeyNames.glfwCodeOf("a"));
    Assertions.assertEquals(90, KeyNames.glfwCodeOf("z"));
    Assertions.assertEquals(48, KeyNames.glfwCodeOf("0"));
    Assertions.assertEquals(57, KeyNames.glfwCodeOf("9"));
    Assertions.assertEquals(32, KeyNames.glfwCodeOf("space"));
  }

  @Test
  @DisplayName("Resolves the named control and function keys")
  void resolvesNamedKeys() {
    Assertions.assertEquals(256, KeyNames.glfwCodeOf(KeyNames.KEY_ESCAPE));
    Assertions.assertEquals(257, KeyNames.glfwCodeOf("enter"));
    Assertions.assertEquals(258, KeyNames.glfwCodeOf("tab"));
    Assertions.assertEquals(290, KeyNames.glfwCodeOf("f1"));
    Assertions.assertEquals(292, KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG));
    Assertions.assertEquals(293, KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION));
    Assertions.assertEquals(300, KeyNames.glfwCodeOf(KeyNames.KEY_FULLSCREEN));
  }

  @Test
  @DisplayName("Accepts key names in any letter case")
  void acceptsAnyLetterCase() {
    Assertions.assertEquals(KeyNames.glfwCodeOf("escape"), KeyNames.glfwCodeOf("ESCAPE"));
    Assertions.assertEquals(KeyNames.glfwCodeOf("a"), KeyNames.glfwCodeOf("A"));
    Assertions.assertEquals(KeyNames.glfwCodeOf("left_shift"), KeyNames.glfwCodeOf("Left_Shift"));
  }

  @Test
  @DisplayName("Reports an unknown key name instead of guessing a code")
  void reportsUnknownKeyName() {
    Assertions.assertEquals(KeyNames.UNKNOWN_GLFW_KEY_CODE, KeyNames.glfwCodeOf("nonexistent"));
    Assertions.assertEquals(KeyNames.UNKNOWN_GLFW_KEY_CODE, KeyNames.glfwCodeOf(""));
  }

  @Test
  @DisplayName("Maps modifiers to their left hand key codes")
  void mapsModifiersToLeftHandKeys() {
    Assertions.assertEquals(340, KeyNames.glfwCodeOf(KeyModifier.SHIFT));
    Assertions.assertEquals(341, KeyNames.glfwCodeOf(KeyModifier.CONTROL));
    Assertions.assertEquals(342, KeyNames.glfwCodeOf(KeyModifier.ALT));
    Assertions.assertEquals(343, KeyNames.glfwCodeOf(KeyModifier.SUPER));
  }
}
