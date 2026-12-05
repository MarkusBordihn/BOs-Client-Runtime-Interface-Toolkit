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
import com.google.gson.JsonPrimitive;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Parameters {

  public static final Parameters EMPTY = new Parameters(Map.of());

  private final Map<String, JsonElement> values;

  private Parameters(Map<String, JsonElement> values) {
    this.values = values;
  }

  public static Parameters of() {
    return EMPTY;
  }

  public static Parameters of(String name, String value) {
    return EMPTY.with(name, value);
  }

  public Parameters with(String name, String value) {
    return this.withElement(name, value == null ? null : new JsonPrimitive(value));
  }

  public Parameters with(String name, boolean value) {
    return this.withElement(name, new JsonPrimitive(value));
  }

  public Parameters with(String name, long value) {
    return this.withElement(name, new JsonPrimitive(value));
  }

  public Parameters with(String name, double value) {
    return this.withElement(name, new JsonPrimitive(value));
  }

  public Parameters with(String name, Parameters value) {
    return this.withElement(name, value == null ? null : value.asObject());
  }

  public Parameters withObjects(String name, List<Parameters> entries) {
    JsonArray array = new JsonArray();
    entries.forEach(entry -> array.add(entry.asObject()));

    return this.withElement(name, array);
  }

  public Parameters withStrings(String name, List<String> entries) {
    JsonArray array = new JsonArray();
    entries.forEach(array::add);

    return this.withElement(name, array);
  }

  public Parameters withAll(Parameters other) {
    Map<String, JsonElement> extended = new LinkedHashMap<>(this.values);
    extended.putAll(other.values);

    return new Parameters(extended);
  }

  public Parameters only(Collection<String> names) {
    Map<String, JsonElement> kept = new LinkedHashMap<>(this.values);
    kept.keySet().retainAll(names);

    return new Parameters(kept);
  }

  public boolean isEmpty() {
    return this.values.isEmpty();
  }

  public boolean has(String name) {
    return this.values.containsKey(name);
  }

  public Set<String> names() {
    return Set.copyOf(this.values.keySet());
  }

  public String toJson() {
    return this.asObject().toString();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Parameters parameters && this.values.equals(parameters.values);
  }

  @Override
  public int hashCode() {
    return this.values.hashCode();
  }

  @Override
  public String toString() {
    return this.toJson();
  }

  private Parameters withElement(String name, JsonElement value) {
    Objects.requireNonNull(name, "name");
    if (value == null) {
      return this;
    }

    Map<String, JsonElement> extended = new LinkedHashMap<>(this.values);
    extended.put(name, value);

    return new Parameters(extended);
  }

  private JsonObject asObject() {
    JsonObject object = new JsonObject();
    this.values.forEach(object::add);

    return object;
  }
}
