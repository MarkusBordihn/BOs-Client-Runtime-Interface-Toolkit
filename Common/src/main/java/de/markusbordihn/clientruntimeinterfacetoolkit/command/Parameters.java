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

package de.markusbordihn.clientruntimeinterfacetoolkit.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.ArrayList;
import java.util.List;

public final class Parameters {

  private Parameters() {}

  public static boolean isAbsent(JsonObject params, String name) {
    JsonElement value = params.get(name);
    return value == null || value.isJsonNull();
  }

  public static String requiredString(JsonObject params, String name) {
    requirePresent(params, name);

    return string(params, name);
  }

  public static String optionalString(JsonObject params, String name, String fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return string(params, name);
  }

  public static String requiredText(JsonObject params, String name, int maximumLength) {
    String text = optionalText(params, name, maximumLength);
    if (text == null) {
      throw new InvalidParameterException("Parameter " + name + " is required.");
    }

    return text;
  }

  public static String optionalText(JsonObject params, String name, int maximumLength) {
    if (isAbsent(params, name)) {
      return null;
    }

    String text = string(params, name).trim();
    if (text.isEmpty()) {
      throw new InvalidParameterException("Parameter " + name + " must not be empty.");
    }
    if (text.length() > maximumLength) {
      throw new InvalidParameterException(
          "Parameter " + name + " must be at most " + maximumLength + " characters.");
    }

    return text;
  }

  public static boolean optionalFlag(JsonObject params, String name, boolean fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new InvalidParameterException("Parameter " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  public static double requiredNumber(JsonObject params, String name) {
    requirePresent(params, name);

    return number(params, name);
  }

  public static double optionalNumber(JsonObject params, String name, double fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return number(params, name);
  }

  public static Double boxedNumber(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return number(params, name);
  }

  public static long requiredWholeNumber(JsonObject params, String name) {
    requirePresent(params, name);

    return wholeNumber(params, name);
  }

  public static long optionalWholeNumber(JsonObject params, String name, long fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return requiredWholeNumber(params, name);
  }

  public static Long boxedWholeNumber(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return requiredWholeNumber(params, name);
  }

  public static int requiredBoundedInt(JsonObject params, String name, int minimum, int maximum) {
    requirePresent(params, name);

    return boundedInt(params, name, minimum, maximum);
  }

  public static int optionalBoundedInt(
      JsonObject params, String name, int fallback, int minimum, int maximum) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return boundedInt(params, name, minimum, maximum);
  }

  public static int optionalIntAtLeast(JsonObject params, String name, int fallback, int minimum) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return intAtLeast(params, name, minimum);
  }

  public static Integer boxedIntAtLeast(JsonObject params, String name, int minimum) {
    if (isAbsent(params, name)) {
      return null;
    }

    return intAtLeast(params, name, minimum);
  }

  public static <E extends Enum<E> & WireNamed> E optionalEnum(
      JsonObject params, String name, E fallback) {
    if (isAbsent(params, name)) {
      return fallback;
    }

    return namedEnum(params, name, fallback.getDeclaringClass());
  }

  public static <E extends Enum<E> & WireNamed> E boxedEnum(
      JsonObject params, String name, Class<E> enumType) {
    if (isAbsent(params, name)) {
      return null;
    }

    return namedEnum(params, name, enumType);
  }

  public static <E extends Enum<E> & WireNamed> E requiredEnum(
      JsonObject params, String name, Class<E> enumType) {
    requirePresent(params, name);

    return namedEnum(params, name, enumType);
  }

  public static JsonObject optionalObject(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    JsonElement value = params.get(name);
    if (!value.isJsonObject()) {
      throw new InvalidParameterException("Parameter " + name + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  public static List<String> optionalTexts(
      JsonObject params, String name, int maximumEntries, int maximumLength) {
    if (isAbsent(params, name)) {
      return List.of();
    }

    JsonElement value = params.get(name);
    if (!value.isJsonArray()) {
      throw new InvalidParameterException("Parameter " + name + " must be an array of strings.");
    }

    JsonArray array = value.getAsJsonArray();
    if (array.size() > maximumEntries) {
      throw new InvalidParameterException(
          "Parameter " + name + " must hold at most " + maximumEntries + " entries.");
    }

    List<String> texts = new ArrayList<>(array.size());
    for (JsonElement entry : array) {
      if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()) {
        throw new InvalidParameterException("Parameter " + name + " must be an array of strings.");
      }

      String text = entry.getAsString().trim();
      if (text.isEmpty()) {
        throw new InvalidParameterException("Parameter " + name + " must not hold an empty entry.");
      }
      if (text.length() > maximumLength) {
        throw new InvalidParameterException(
            "Parameter "
                + name
                + " must hold entries of at most "
                + maximumLength
                + " characters.");
      }
      texts.add(text);
    }

    return List.copyOf(texts);
  }

  private static void requirePresent(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      throw new InvalidParameterException("Parameter " + name + " is required.");
    }
  }

  private static String string(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new InvalidParameterException("Parameter " + name + " must be a string.");
    }

    return value.getAsString();
  }

  private static double number(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new InvalidParameterException("Parameter " + name + " must be a number.");
    }

    double number = value.getAsDouble();
    if (!Double.isFinite(number)) {
      throw new InvalidParameterException("Parameter " + name + " must be a finite number.");
    }

    return number;
  }

  private static long wholeNumber(JsonObject params, String name) {
    double number = number(params, name);
    long whole = (long) number;
    if (whole != number) {
      throw new InvalidParameterException("Parameter " + name + " must be a whole number.");
    }

    return whole;
  }

  private static int intAtLeast(JsonObject params, String name, int minimum) {
    long number = wholeNumber(params, name);
    if (number < minimum) {
      throw new InvalidParameterException(
          "Parameter " + name + " must be at least " + minimum + " but was " + number + ".");
    }
    if (number > Integer.MAX_VALUE) {
      throw new InvalidParameterException(
          "Parameter "
              + name
              + " must be at most "
              + Integer.MAX_VALUE
              + " but was "
              + number
              + ".");
    }

    return (int) number;
  }

  private static int boundedInt(JsonObject params, String name, int minimum, int maximum) {
    long number = wholeNumber(params, name);
    if (number < minimum || number > maximum) {
      throw new InvalidParameterException(
          "Parameter "
              + name
              + " must be between "
              + minimum
              + " and "
              + maximum
              + " but was "
              + number
              + ".");
    }

    return (int) number;
  }

  private static <E extends Enum<E> & WireNamed> E namedEnum(
      JsonObject params, String name, Class<E> enumType) {
    String wireName = string(params, name);
    E value = WireNamed.fromWireName(enumType, wireName);
    if (value == null) {
      throw new InvalidParameterException(
          "Parameter "
              + name
              + " must be one of "
              + WireNamed.wireNames(enumType)
              + " but was "
              + wireName
              + ".");
    }

    return value;
  }
}
