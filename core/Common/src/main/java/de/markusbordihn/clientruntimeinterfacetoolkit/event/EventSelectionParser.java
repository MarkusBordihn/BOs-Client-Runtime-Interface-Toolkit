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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.EnumSet;
import java.util.Set;

public final class EventSelectionParser {

  public static final String PARAM_FAMILIES = "families";
  public static final String PARAM_EVENTS = "events";

  private EventSelectionParser() {}

  public static Set<EventName> parse(JsonObject params) {
    Set<EventName> selected = EnumSet.noneOf(EventName.class);
    for (JsonElement entry : array(params, PARAM_FAMILIES, EventFamily.class)) {
      selected.addAll(EventName.of(entry(entry, PARAM_FAMILIES, EventFamily.class)));
    }
    for (JsonElement entry : array(params, PARAM_EVENTS, EventName.class)) {
      selected.add(entry(entry, PARAM_EVENTS, EventName.class));
    }

    return selected;
  }

  private static <E extends Enum<E> & WireNamed> JsonArray array(
      JsonObject params, String parameter, Class<E> type) {
    JsonElement value = params.get(parameter);
    if (value == null || value.isJsonNull()) {
      return new JsonArray();
    }

    if (!value.isJsonArray()) {
      throw new InvalidParameterException(
          "Parameter " + parameter + " must be an array of " + WireNamed.wireNames(type) + ".");
    }

    return value.getAsJsonArray();
  }

  private static <E extends Enum<E> & WireNamed> E entry(
      JsonElement entry, String parameter, Class<E> type) {
    if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
      E value = WireNamed.fromWireName(type, entry.getAsString());
      if (value != null) {
        return value;
      }
    }

    throw new InvalidParameterException(
        "Parameter " + parameter + " must only contain " + WireNamed.wireNames(type) + ".");
  }
}
