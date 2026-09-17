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
import java.util.ArrayList;
import java.util.List;

public final class CommandParams {

  private CommandParams() {}

  public static String requiredText(JsonObject params, String name, int maximumLength) {
    String text = optionalText(params, name, maximumLength);
    if (text == null) {
      throw new IllegalArgumentException("Parameter " + name + " is required.");
    }

    return text;
  }

  public static String optionalText(JsonObject params, String name, int maximumLength) {
    JsonElement value = params.get(name);
    if (value == null || value.isJsonNull()) {
      return null;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a string.");
    }

    String text = value.getAsString().trim();
    if (text.isEmpty()) {
      throw new IllegalArgumentException("Parameter " + name + " must not be empty.");
    }
    if (text.length() > maximumLength) {
      throw new IllegalArgumentException(
          "Parameter " + name + " must be at most " + maximumLength + " characters.");
    }

    return text;
  }

  public static boolean optionalFlag(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (value == null || value.isJsonNull()) {
      return false;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  public static List<String> optionalTexts(
      JsonObject params, String name, int maximumEntries, int maximumLength) {
    JsonElement value = params.get(name);
    if (value == null || value.isJsonNull()) {
      return List.of();
    }
    if (!value.isJsonArray()) {
      throw new IllegalArgumentException("Parameter " + name + " must be an array of strings.");
    }

    JsonArray array = value.getAsJsonArray();
    if (array.size() > maximumEntries) {
      throw new IllegalArgumentException(
          "Parameter " + name + " must hold at most " + maximumEntries + " entries.");
    }

    List<String> texts = new ArrayList<>(array.size());
    for (JsonElement entry : array) {
      if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()) {
        throw new IllegalArgumentException("Parameter " + name + " must be an array of strings.");
      }

      String text = entry.getAsString().trim();
      if (text.isEmpty()) {
        throw new IllegalArgumentException("Parameter " + name + " must not hold an empty entry.");
      }
      if (text.length() > maximumLength) {
        throw new IllegalArgumentException(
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
}
