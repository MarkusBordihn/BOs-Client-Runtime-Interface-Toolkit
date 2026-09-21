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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import java.util.EnumSet;
import java.util.Set;

public final class StateSectionParser {

  public static final String PARAM_INCLUDE = "include";

  private StateSectionParser() {}

  public static Set<StateSection> parse(JsonObject params) {
    JsonElement value = params.get(PARAM_INCLUDE);
    if (value == null || !value.isJsonArray() || value.getAsJsonArray().isEmpty()) {
      throw new InvalidParameterException(
          "Parameter "
              + PARAM_INCLUDE
              + " must be an array with at least one of "
              + WireNamed.wireNames(StateSection.class)
              + ".");
    }

    Set<StateSection> sections = EnumSet.noneOf(StateSection.class);
    for (JsonElement entry : value.getAsJsonArray()) {
      sections.add(section(entry));
    }

    return sections;
  }

  public static Set<StateSection> parseOptional(JsonObject params) {
    JsonElement value = params.get(PARAM_INCLUDE);
    if (value == null || value.isJsonNull()) {
      return Set.of();
    }

    return parse(params);
  }

  private static StateSection section(JsonElement entry) {
    if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
      StateSection section = WireNamed.fromWireName(StateSection.class, entry.getAsString());
      if (section != null) {
        return section;
      }
    }

    throw new InvalidParameterException(
        "Parameter "
            + PARAM_INCLUDE
            + " must only contain "
            + WireNamed.wireNames(StateSection.class)
            + ".");
  }
}
