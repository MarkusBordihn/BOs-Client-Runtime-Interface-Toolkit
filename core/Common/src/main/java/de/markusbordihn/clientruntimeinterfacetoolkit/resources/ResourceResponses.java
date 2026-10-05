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

package de.markusbordihn.clientruntimeinterfacetoolkit.resources;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ResourcePackField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackListing;

public final class ResourceResponses {

  public static final String PACKS = "packs";
  public static final String SELECTED = "selected";

  private ResourceResponses() {}

  public static JsonObject listing(ResourcePackListing listing) {
    JsonArray packs = new JsonArray();
    for (ResourcePackDescriptor pack : listing.packs()) {
      packs.add(describe(pack));
    }
    JsonArray selected = new JsonArray();
    listing.selectedLowestFirst().forEach(selected::add);

    JsonObject result = new JsonObject();
    result.add(PACKS, packs);
    result.add(SELECTED, selected);
    return result;
  }

  private static JsonObject describe(ResourcePackDescriptor pack) {
    JsonObject described = new JsonObject();
    described.addProperty(ResourcePackField.ID.wireName(), pack.id());
    described.addProperty(ResourcePackField.TITLE.wireName(), pack.title());
    described.addProperty(ResourcePackField.SOURCE.wireName(), pack.source().wireName());
    described.addProperty(ResourcePackField.REQUIRED.wireName(), pack.required());
    described.addProperty(ResourcePackField.FIXED_POSITION.wireName(), pack.fixedPosition());
    described.addProperty(ResourcePackField.COMPATIBLE.wireName(), pack.compatible());
    return described;
  }
}
