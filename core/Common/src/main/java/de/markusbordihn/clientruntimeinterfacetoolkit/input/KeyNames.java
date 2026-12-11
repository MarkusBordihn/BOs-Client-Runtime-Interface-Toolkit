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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class KeyNames {

  public static final int UNKNOWN_KEY_CODE = -1;

  public static final String KEY_ESCAPE = "escape";
  public static final String KEY_ENTER = "enter";
  public static final String KEY_END = "end";
  public static final String KEY_BACKSPACE = "backspace";
  public static final String KEY_HIDE_GUI = "f1";
  public static final String KEY_SCREENSHOT = "f2";
  public static final String KEY_FULLSCREEN = "f11";
  public static final String KEY_DEBUG = "f3";
  public static final String KEY_DEBUG_QUICK_ACTION = "f4";

  private static final Map<String, Integer> KEY_CODES_BY_NAME = buildKeyCodesByName();
  private static final Map<Integer, String> NAMES_BY_KEY_CODE = buildNamesByKeyCode();

  private KeyNames() {}

  public static int keyCodeOf(String name) {
    return KEY_CODES_BY_NAME.getOrDefault(name.toLowerCase(Locale.ROOT), UNKNOWN_KEY_CODE);
  }

  public static String nameOf(int keyCode) {
    return NAMES_BY_KEY_CODE.getOrDefault(keyCode, "");
  }

  public static int keyCodeOf(KeyModifier modifier) {
    return switch (modifier) {
      case SHIFT -> keyCodeOf("left_shift");
      case CONTROL -> keyCodeOf("left_control");
      case ALT -> keyCodeOf("left_alt");
      case SUPER -> keyCodeOf("left_super");
    };
  }

  private static Map<Integer, String> buildNamesByKeyCode() {
    Map<Integer, String> names = new LinkedHashMap<>();
    KEY_CODES_BY_NAME.forEach((name, code) -> names.putIfAbsent(code, name));
    return Map.copyOf(names);
  }

  // Since 26.3 InputConstants.KEY_* are SDL scancodes, which end at KEY_F24.
  private static Map<String, Integer> buildKeyCodesByName() {
    Map<String, Integer> codes = new LinkedHashMap<>();
    for (char letter = 'a'; letter <= 'z'; letter++) {
      codes.put(String.valueOf(letter), 4 + (letter - 'a'));
    }
    for (int digit = 1; digit <= 9; digit++) {
      codes.put(String.valueOf(digit), 29 + digit);
    }
    codes.put("0", 39);
    codes.put("enter", 40);
    codes.put(KEY_ESCAPE, 41);
    codes.put("backspace", 42);
    codes.put("tab", 43);
    codes.put("space", 44);
    codes.put("minus", 45);
    codes.put("equal", 46);
    codes.put("left_bracket", 47);
    codes.put("right_bracket", 48);
    codes.put("backslash", 49);
    codes.put("world_1", 50);
    codes.put("semicolon", 51);
    codes.put("apostrophe", 52);
    codes.put("grave_accent", 53);
    codes.put("comma", 54);
    codes.put("period", 55);
    codes.put("slash", 56);
    codes.put("caps_lock", 57);
    for (int function = 1; function <= 12; function++) {
      codes.put("f" + function, 57 + function);
    }
    codes.put("print_screen", 70);
    codes.put("scroll_lock", 71);
    codes.put("pause", 72);
    codes.put("insert", 73);
    codes.put("home", 74);
    codes.put("page_up", 75);
    codes.put("delete", 76);
    codes.put("end", 77);
    codes.put("page_down", 78);
    codes.put("right", 79);
    codes.put("left", 80);
    codes.put("down", 81);
    codes.put("up", 82);
    codes.put("num_lock", 83);
    codes.put("keypad_divide", 84);
    codes.put("keypad_multiply", 85);
    codes.put("keypad_subtract", 86);
    codes.put("keypad_add", 87);
    codes.put("keypad_enter", 88);
    for (int digit = 1; digit <= 9; digit++) {
      codes.put("keypad_" + digit, 88 + digit);
    }
    codes.put("keypad_0", 98);
    codes.put("keypad_decimal", 99);
    codes.put("world_2", 100);
    codes.put("menu", 101);
    codes.put("keypad_equal", 103);
    for (int function = 13; function <= 24; function++) {
      codes.put("f" + function, 91 + function);
    }
    codes.put("left_control", 224);
    codes.put("left_shift", 225);
    codes.put("left_alt", 226);
    codes.put("left_super", 227);
    codes.put("right_control", 228);
    codes.put("right_shift", 229);
    codes.put("right_alt", 230);
    codes.put("right_super", 231);
    return Map.copyOf(codes);
  }
}
