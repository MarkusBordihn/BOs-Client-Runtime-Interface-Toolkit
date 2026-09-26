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

  public static final int UNKNOWN_GLFW_KEY_CODE = -1;

  public static final String KEY_ESCAPE = "escape";
  public static final String KEY_ENTER = "enter";
  public static final String KEY_END = "end";
  public static final String KEY_BACKSPACE = "backspace";
  public static final String KEY_HIDE_GUI = "f1";
  public static final String KEY_SCREENSHOT = "f2";
  public static final String KEY_FULLSCREEN = "f11";
  public static final String KEY_DEBUG = "f3";
  public static final String KEY_DEBUG_QUICK_ACTION = "f4";

  private static final Map<String, Integer> GLFW_CODES_BY_NAME = buildGlfwCodesByName();
  private static final Map<Integer, String> GLFW_NAMES_BY_CODE = buildGlfwNamesByCode();

  private KeyNames() {}

  public static int glfwCodeOf(String name) {
    return GLFW_CODES_BY_NAME.getOrDefault(name.toLowerCase(Locale.ROOT), UNKNOWN_GLFW_KEY_CODE);
  }

  public static String nameOf(int glfwCode) {
    return GLFW_NAMES_BY_CODE.getOrDefault(glfwCode, "");
  }

  public static int glfwCodeOf(KeyModifier modifier) {
    return switch (modifier) {
      case SHIFT -> glfwCodeOf("left_shift");
      case CONTROL -> glfwCodeOf("left_control");
      case ALT -> glfwCodeOf("left_alt");
      case SUPER -> glfwCodeOf("left_super");
    };
  }

  private static Map<Integer, String> buildGlfwNamesByCode() {
    Map<Integer, String> names = new LinkedHashMap<>();
    GLFW_CODES_BY_NAME.forEach((name, code) -> names.putIfAbsent(code, name));
    return Map.copyOf(names);
  }

  private static Map<String, Integer> buildGlfwCodesByName() {
    Map<String, Integer> codes = new LinkedHashMap<>();
    codes.put("space", 32);
    codes.put("apostrophe", 39);
    codes.put("comma", 44);
    codes.put("minus", 45);
    codes.put("period", 46);
    codes.put("slash", 47);
    for (int digit = 0; digit <= 9; digit++) {
      codes.put(String.valueOf(digit), 48 + digit);
    }
    codes.put("semicolon", 59);
    codes.put("equal", 61);
    for (char letter = 'a'; letter <= 'z'; letter++) {
      codes.put(String.valueOf(letter), 65 + (letter - 'a'));
    }
    codes.put("left_bracket", 91);
    codes.put("backslash", 92);
    codes.put("right_bracket", 93);
    codes.put("grave_accent", 96);
    codes.put("world_1", 161);
    codes.put("world_2", 162);
    codes.put(KEY_ESCAPE, 256);
    codes.put("enter", 257);
    codes.put("tab", 258);
    codes.put("backspace", 259);
    codes.put("insert", 260);
    codes.put("delete", 261);
    codes.put("right", 262);
    codes.put("left", 263);
    codes.put("down", 264);
    codes.put("up", 265);
    codes.put("page_up", 266);
    codes.put("page_down", 267);
    codes.put("home", 268);
    codes.put("end", 269);
    codes.put("caps_lock", 280);
    codes.put("scroll_lock", 281);
    codes.put("num_lock", 282);
    codes.put("print_screen", 283);
    codes.put("pause", 284);
    for (int function = 1; function <= 25; function++) {
      codes.put("f" + function, 289 + function);
    }
    for (int digit = 0; digit <= 9; digit++) {
      codes.put("keypad_" + digit, 320 + digit);
    }
    codes.put("keypad_decimal", 330);
    codes.put("keypad_divide", 331);
    codes.put("keypad_multiply", 332);
    codes.put("keypad_subtract", 333);
    codes.put("keypad_add", 334);
    codes.put("keypad_enter", 335);
    codes.put("keypad_equal", 336);
    codes.put("left_shift", 340);
    codes.put("left_control", 341);
    codes.put("left_alt", 342);
    codes.put("left_super", 343);
    codes.put("right_shift", 344);
    codes.put("right_control", 345);
    codes.put("right_alt", 346);
    codes.put("right_super", 347);
    codes.put("menu", 348);
    return Map.copyOf(codes);
  }
}
