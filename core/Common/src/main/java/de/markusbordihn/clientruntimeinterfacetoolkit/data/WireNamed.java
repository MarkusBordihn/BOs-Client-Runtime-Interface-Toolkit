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

package de.markusbordihn.clientruntimeinterfacetoolkit.data;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public interface WireNamed {

  static <E extends Enum<E> & WireNamed> E fromWireName(Class<E> type, String wireName) {
    if (wireName == null) {
      return null;
    }

    String normalized = wireName.trim();
    for (E constant : type.getEnumConstants()) {
      if (constant.wireName().equalsIgnoreCase(normalized)) {
        return constant;
      }
    }

    return null;
  }

  static String camelCaseOf(String constantName) {
    StringBuilder wireName = new StringBuilder(constantName.length());
    boolean startOfWord = false;
    for (int i = 0; i < constantName.length(); i++) {
      char character = constantName.charAt(i);
      if (character == '_') {
        startOfWord = true;
      } else if (startOfWord) {
        wireName.append(character);
        startOfWord = false;
      } else {
        wireName.append(Character.toLowerCase(character));
      }
    }

    return wireName.toString();
  }

  static <E extends Enum<E> & WireNamed> String wireNames(Class<E> type) {
    return Arrays.stream(type.getEnumConstants())
        .map(WireNamed::wireName)
        .collect(Collectors.joining(", "));
  }

  String name();

  default String wireName() {
    return this.name().toLowerCase(Locale.ROOT);
  }
}
