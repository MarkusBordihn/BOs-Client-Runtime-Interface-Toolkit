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
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CapeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinSnapshot;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ProfileTextureDecoder {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private ProfileTextureDecoder() {}

  public static ProfileSnapshot decode(ProfileSource source) {
    if (source.texturesProperty() == null || source.texturesProperty().isEmpty()) {
      return ProfileSnapshot.withoutTextures(source.name(), source.uuid());
    }

    JsonObject textures = parseTextures(source.texturesProperty());
    if (textures == null) {
      return ProfileSnapshot.withoutTextures(source.name(), source.uuid());
    }

    return new ProfileSnapshot(source.name(), source.uuid(), skin(textures), cape(textures), false);
  }

  private static JsonObject parseTextures(String encodedProperty) {
    try {
      String decoded =
          new String(Base64.getDecoder().decode(encodedProperty), StandardCharsets.UTF_8);
      JsonElement root = JsonParser.parseString(decoded);
      if (!root.isJsonObject()) {
        return null;
      }

      JsonElement textures = root.getAsJsonObject().get("textures");
      return textures != null && textures.isJsonObject() ? textures.getAsJsonObject() : null;
    } catch (IllegalArgumentException | JsonParseException e) {
      log.warn("Unable to decode the textures property of the local profile.", e);
      return null;
    }
  }

  private static SkinSnapshot skin(JsonObject textures) {
    JsonObject skin = childObject(textures, "SKIN");
    if (skin == null) {
      return SkinSnapshot.EMPTY;
    }

    JsonObject metadata = childObject(skin, "metadata");
    String model = metadata == null ? null : string(metadata, "model");
    return new SkinSnapshot(string(skin, "url"), SkinModel.fromMetadataModel(model));
  }

  private static CapeSnapshot cape(JsonObject textures) {
    JsonObject cape = childObject(textures, "CAPE");
    return cape == null ? CapeSnapshot.EMPTY : new CapeSnapshot(string(cape, "url"));
  }

  private static JsonObject childObject(JsonObject parent, String field) {
    JsonElement child = parent.get(field);
    return child != null && child.isJsonObject() ? child.getAsJsonObject() : null;
  }

  private static String string(JsonObject parent, String field) {
    JsonElement value = parent.get(field);
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      return null;
    }

    return value.getAsString();
  }
}
