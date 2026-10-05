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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ContractDocumentWriter {

  private static final String INDENT = "  ";
  private static final int MAXIMUM_WIDTH = 100;

  private ContractDocumentWriter() {}

  public static String write(JsonObject document) {
    StringBuilder text = new StringBuilder();
    appendElement(text, document, "", 0);
    text.append('\n');

    return text.toString();
  }

  private static void appendElement(
      StringBuilder text, JsonElement element, String indent, int following) {
    if (element.isJsonObject()) {
      appendObject(text, element.getAsJsonObject(), indent, following);
      return;
    }

    if (element.isJsonArray()) {
      appendArray(text, element.getAsJsonArray(), indent, following);
      return;
    }

    text.append(element);
  }

  private static void appendObject(
      StringBuilder text, JsonObject object, String indent, int following) {
    if (object.size() == 0) {
      text.append("{}");
      return;
    }

    if (holdsOnlyValues(object)) {
      appendFilledObject(text, object, indent, following);
      return;
    }

    String inner = indent + INDENT;
    text.append("{\n");
    int index = 0;
    for (Map.Entry<String, JsonElement> member : object.entrySet()) {
      boolean last = ++index == object.size();
      text.append(inner).append(new JsonPrimitive(member.getKey())).append(": ");
      appendElement(text, member.getValue(), inner, last ? 0 : 1);
      text.append(last ? "\n" : ",\n");
    }
    text.append(indent).append('}');
  }

  private static void appendArray(
      StringBuilder text, JsonArray array, String indent, int following) {
    if (array.size() == 0) {
      text.append("[]");
      return;
    }

    if (holdsOnlyValues(array)) {
      appendFilledValues(text, elements(array), '[', ']', indent, following);
      return;
    }

    String inner = indent + INDENT;
    text.append("[\n");
    for (int index = 0; index < array.size(); index++) {
      boolean last = index + 1 == array.size();
      text.append(inner);
      appendElement(text, array.get(index), inner, last ? 0 : 1);
      text.append(last ? "\n" : ",\n");
    }
    text.append(indent).append(']');
  }

  private static void appendFilledObject(
      StringBuilder text, JsonObject object, String indent, int following) {
    List<String> parts = members(object);
    String singleLine = "{" + String.join(", ", parts) + "}";
    if (column(text) + singleLine.length() + following <= MAXIMUM_WIDTH) {
      text.append(singleLine);
      return;
    }

    String inner = indent + INDENT;
    text.append("{\n").append(inner);
    int index = 0;
    for (Map.Entry<String, JsonElement> member : object.entrySet()) {
      String part = parts.get(index);
      int separator = ++index < parts.size() ? 1 : 0;
      if (column(text) > inner.length()) {
        if (column(text) + 1 + part.length() + separator > MAXIMUM_WIDTH
            && inner.length() + part.length() + separator <= MAXIMUM_WIDTH) {
          text.append('\n').append(inner);
        } else {
          text.append(' ');
        }
      }
      if (column(text) + part.length() + separator <= MAXIMUM_WIDTH) {
        text.append(part);
      } else {
        text.append(new JsonPrimitive(member.getKey())).append(": ");
        appendElement(text, member.getValue(), indent, separator);
      }
      if (separator == 1) {
        text.append(',');
      }
    }
    text.append('\n').append(indent).append('}');
  }

  private static void appendFilledValues(
      StringBuilder text, List<String> parts, char open, char close, String indent, int following) {
    String singleLine = open + String.join(", ", parts) + close;
    if (column(text) + singleLine.length() + following <= MAXIMUM_WIDTH) {
      text.append(singleLine);
      return;
    }

    String inner = indent + INDENT;
    text.append(open).append('\n').append(inner);
    for (int index = 0; index < parts.size(); index++) {
      String part = index + 1 < parts.size() ? parts.get(index) + "," : parts.get(index);
      if (column(text) > inner.length()) {
        if (column(text) + 1 + part.length() > MAXIMUM_WIDTH) {
          text.append('\n').append(inner);
        } else {
          text.append(' ');
        }
      }
      text.append(part);
    }
    text.append('\n').append(indent).append(close);
  }

  private static List<String> members(JsonObject object) {
    List<String> parts = new ArrayList<>();
    for (Map.Entry<String, JsonElement> member : object.entrySet()) {
      parts.add(new JsonPrimitive(member.getKey()) + ": " + onOneLine(member.getValue()));
    }

    return parts;
  }

  private static List<String> elements(JsonArray array) {
    List<String> parts = new ArrayList<>();
    for (JsonElement element : array) {
      parts.add(onOneLine(element));
    }

    return parts;
  }

  private static String onOneLine(JsonElement element) {
    if (element.isJsonObject()) {
      return "{" + String.join(", ", members(element.getAsJsonObject())) + "}";
    }

    if (element.isJsonArray()) {
      return "[" + String.join(", ", elements(element.getAsJsonArray())) + "]";
    }

    return element.toString();
  }

  private static int column(StringBuilder text) {
    return text.length() - (text.lastIndexOf("\n") + 1);
  }

  private static boolean holdsOnlyValues(JsonObject object) {
    for (JsonElement value : object.asMap().values()) {
      if (value.isJsonObject()) {
        return false;
      }

      if (value.isJsonArray() && !holdsOnlyValues(value.getAsJsonArray())) {
        return false;
      }
    }

    return true;
  }

  private static boolean holdsOnlyValues(JsonArray array) {
    for (JsonElement element : array) {
      if (element.isJsonObject() || element.isJsonArray()) {
        return false;
      }
    }

    return true;
  }
}
