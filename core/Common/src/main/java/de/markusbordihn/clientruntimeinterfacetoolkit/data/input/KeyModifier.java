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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum KeyModifier implements WireNamed {
  SHIFT("shift", 0x0001),
  CONTROL("ctrl", 0x0002, "control"),
  ALT("alt", 0x0004),
  SUPER("super", 0x0008);

  private final String wireName;
  private final int glfwModifierBit;
  private final Set<String> acceptedWireNames;

  KeyModifier(String wireName, int glfwModifierBit, String... alternateWireNames) {
    this.wireName = wireName;
    this.glfwModifierBit = glfwModifierBit;
    Set<String> acceptedNames = new HashSet<>(List.of(alternateWireNames));
    acceptedNames.add(wireName);
    this.acceptedWireNames = Set.copyOf(acceptedNames);
  }

  public static KeyModifier fromWireName(String wireName) {
    if (wireName == null) {
      return null;
    }

    String normalized = wireName.trim().toLowerCase(Locale.ROOT);
    for (KeyModifier candidate : values()) {
      if (candidate.acceptedWireNames.contains(normalized)) {
        return candidate;
      }
    }

    return null;
  }

  public static int glfwModifiers(List<KeyModifier> modifiers) {
    int bits = 0;
    for (KeyModifier modifier : modifiers) {
      bits |= modifier.glfwModifierBit;
    }

    return bits;
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  public int glfwModifierBit() {
    return this.glfwModifierBit;
  }
}
