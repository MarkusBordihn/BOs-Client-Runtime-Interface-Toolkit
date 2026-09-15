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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import java.util.EnumSet;
import java.util.Set;

public final class EventFamilyParser {

  public static final String PARAM_FAMILIES = "families";

  private EventFamilyParser() {}

  public static Set<EventFamily> parse(JsonObject params) {
    JsonElement value = params.get(PARAM_FAMILIES);
    if (value == null || value.isJsonNull()) {
      return Set.of();
    }
    if (!value.isJsonArray()) {
      throw new IllegalArgumentException(
          "Parameter "
              + PARAM_FAMILIES
              + " must be an array of "
              + WireNamed.wireNames(EventFamily.class)
              + ".");
    }
    Set<EventFamily> families = EnumSet.noneOf(EventFamily.class);
    for (JsonElement entry : value.getAsJsonArray()) {
      families.add(family(entry));
    }

    return families;
  }

  private static EventFamily family(JsonElement entry) {
    if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
      EventFamily family = WireNamed.fromWireName(EventFamily.class, entry.getAsString());
      if (family != null) {
        return family;
      }
    }

    throw new IllegalArgumentException(
        "Parameter "
            + PARAM_FAMILIES
            + " must only contain "
            + WireNamed.wireNames(EventFamily.class)
            + ".");
  }
}
