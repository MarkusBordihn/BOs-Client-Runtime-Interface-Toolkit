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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JsonValue {

  public static final JsonValue EMPTY = new JsonValue(new JsonObject());

  private final JsonElement element;

  private JsonValue(JsonElement element) {
    this.element = element;
  }

  public static JsonValue parse(String json) {
    try {
      return new JsonValue(JsonParser.parseString(json));
    } catch (JsonSyntaxException e) {
      throw new IllegalArgumentException("Not valid JSON: " + json, e);
    }
  }

  public boolean isObject() {
    return this.element.isJsonObject();
  }

  public boolean isArray() {
    return this.element.isJsonArray();
  }

  public boolean isNull() {
    return this.element.isJsonNull();
  }

  public boolean isNumber() {
    return this.element.isJsonPrimitive() && this.element.getAsJsonPrimitive().isNumber();
  }

  public List<String> names() {
    if (!this.element.isJsonObject()) {
      throw new IllegalStateException("Not an object: " + this.toJson());
    }

    return List.copyOf(this.element.getAsJsonObject().keySet());
  }

  public boolean has(String name) {
    return this.element.isJsonObject() && this.element.getAsJsonObject().has(name);
  }

  public Optional<JsonValue> find(String name) {
    if (!this.has(name)) {
      return Optional.empty();
    }

    JsonElement value = this.element.getAsJsonObject().get(name);
    if (value.isJsonNull()) {
      return Optional.empty();
    }

    return Optional.of(new JsonValue(value));
  }

  public JsonValue get(String name) {
    return this.find(name)
        .orElseThrow(() -> new IllegalStateException("No field " + name + " in " + this.toJson()));
  }

  public String string(String name) {
    return this.get(name).asString();
  }

  public Optional<String> optionalString(String name) {
    return this.find(name).map(JsonValue::asString);
  }

  public long integer(String name) {
    return this.get(name).asLong();
  }

  public double number(String name) {
    return this.get(name).asDouble();
  }

  public boolean flag(String name) {
    return this.get(name).asBoolean();
  }

  public List<JsonValue> list(String name) {
    return this.find(name).map(JsonValue::asList).orElseGet(List::of);
  }

  public String asString() {
    return this.element.getAsString();
  }

  public long asLong() {
    return this.element.getAsLong();
  }

  public int asInteger() {
    return this.element.getAsInt();
  }

  public double asDouble() {
    return this.element.getAsDouble();
  }

  public boolean asBoolean() {
    return this.element.getAsBoolean();
  }

  public List<JsonValue> asList() {
    if (!this.element.isJsonArray()) {
      throw new IllegalStateException("Not an array: " + this.toJson());
    }

    JsonArray array = this.element.getAsJsonArray();
    List<JsonValue> values = new ArrayList<>(array.size());
    for (JsonElement entry : array) {
      values.add(new JsonValue(entry));
    }

    return values;
  }

  public List<String> asStringList() {
    return this.asList().stream().map(JsonValue::asString).toList();
  }

  public String toJson() {
    return this.element.toString();
  }

  @Override
  public String toString() {
    return this.toJson();
  }
}
