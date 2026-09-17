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
import java.util.Map;

public final class ContractDocumentWriter {

  private static final String INDENT = "  ";

  private ContractDocumentWriter() {}

  public static String write(JsonObject document) {
    StringBuilder text = new StringBuilder();
    appendElement(text, document, "");
    text.append('\n');

    return text.toString();
  }

  private static void appendElement(StringBuilder text, JsonElement element, String indent) {
    if (element.isJsonObject()) {
      appendObject(text, element.getAsJsonObject(), indent);
      return;
    }

    if (element.isJsonArray()) {
      appendArray(text, element.getAsJsonArray(), indent);
      return;
    }

    text.append(element);
  }

  private static void appendObject(StringBuilder text, JsonObject object, String indent) {
    if (object.size() == 0) {
      text.append("{}");
      return;
    }

    if (holdsOnlyValues(object)) {
      appendObjectOnOneLine(text, object);
      return;
    }

    String inner = indent + INDENT;
    text.append("{\n");
    boolean first = true;
    for (Map.Entry<String, JsonElement> member : object.entrySet()) {
      if (!first) {
        text.append(",\n");
      }
      first = false;
      text.append(inner).append(new JsonPrimitive(member.getKey())).append(": ");
      appendElement(text, member.getValue(), inner);
    }
    text.append('\n').append(indent).append('}');
  }

  private static void appendArray(StringBuilder text, JsonArray array, String indent) {
    if (array.size() == 0) {
      text.append("[]");
      return;
    }

    if (holdsOnlyValues(array)) {
      appendArrayOnOneLine(text, array);
      return;
    }

    String inner = indent + INDENT;
    text.append("[\n");
    boolean first = true;
    for (JsonElement element : array) {
      if (!first) {
        text.append(",\n");
      }
      first = false;
      text.append(inner);
      appendElement(text, element, inner);
    }
    text.append('\n').append(indent).append(']');
  }

  private static void appendObjectOnOneLine(StringBuilder text, JsonObject object) {
    text.append('{');
    boolean first = true;
    for (Map.Entry<String, JsonElement> member : object.entrySet()) {
      if (!first) {
        text.append(", ");
      }
      first = false;
      text.append(new JsonPrimitive(member.getKey())).append(": ");
      if (member.getValue().isJsonArray()) {
        appendArrayOnOneLine(text, member.getValue().getAsJsonArray());
      } else {
        text.append(member.getValue());
      }
    }
    text.append('}');
  }

  private static void appendArrayOnOneLine(StringBuilder text, JsonArray array) {
    text.append('[');
    boolean first = true;
    for (JsonElement element : array) {
      if (!first) {
        text.append(", ");
      }
      first = false;
      text.append(element);
    }
    text.append(']');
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
