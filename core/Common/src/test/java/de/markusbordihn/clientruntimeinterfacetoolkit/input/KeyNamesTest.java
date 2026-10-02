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
  @DisplayName("Resolves letters, digits and the space bar to their SDL scancodes")
  void resolvesPrintableKeys() {
    Assertions.assertEquals(4, KeyNames.keyCodeOf("a"));
    Assertions.assertEquals(29, KeyNames.keyCodeOf("z"));
    Assertions.assertEquals(39, KeyNames.keyCodeOf("0"));
    Assertions.assertEquals(38, KeyNames.keyCodeOf("9"));
    Assertions.assertEquals(44, KeyNames.keyCodeOf("space"));
  }

  @Test
  @DisplayName("Resolves the named control and function keys")
  void resolvesNamedKeys() {
    Assertions.assertEquals(41, KeyNames.keyCodeOf(KeyNames.KEY_ESCAPE));
    Assertions.assertEquals(40, KeyNames.keyCodeOf("enter"));
    Assertions.assertEquals(43, KeyNames.keyCodeOf("tab"));
    Assertions.assertEquals(58, KeyNames.keyCodeOf("f1"));
    Assertions.assertEquals(60, KeyNames.keyCodeOf(KeyNames.KEY_DEBUG));
    Assertions.assertEquals(61, KeyNames.keyCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION));
    Assertions.assertEquals(68, KeyNames.keyCodeOf(KeyNames.KEY_FULLSCREEN));
  }

  @Test
  @DisplayName("Accepts key names in any letter case")
  void acceptsAnyLetterCase() {
    Assertions.assertEquals(KeyNames.keyCodeOf("escape"), KeyNames.keyCodeOf("ESCAPE"));
    Assertions.assertEquals(KeyNames.keyCodeOf("a"), KeyNames.keyCodeOf("A"));
    Assertions.assertEquals(KeyNames.keyCodeOf("left_shift"), KeyNames.keyCodeOf("Left_Shift"));
  }

  @Test
  @DisplayName("Reports an unknown key name instead of guessing a code")
  void reportsUnknownKeyName() {
    Assertions.assertEquals(KeyNames.UNKNOWN_KEY_CODE, KeyNames.keyCodeOf("nonexistent"));
    Assertions.assertEquals(KeyNames.UNKNOWN_KEY_CODE, KeyNames.keyCodeOf(""));
  }

  @Test
  @DisplayName("Maps modifiers to their left hand key codes")
  void mapsModifiersToLeftHandKeys() {
    Assertions.assertEquals(225, KeyNames.keyCodeOf(KeyModifier.SHIFT));
    Assertions.assertEquals(224, KeyNames.keyCodeOf(KeyModifier.CONTROL));
    Assertions.assertEquals(226, KeyNames.keyCodeOf(KeyModifier.ALT));
    Assertions.assertEquals(227, KeyNames.keyCodeOf(KeyModifier.SUPER));
  }
}
