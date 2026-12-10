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

package de.markusbordihn.clientruntimeinterfacetoolkit.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecipeViewerStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderProfileField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderSettingRefusalField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RecipeViewerState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfileStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingsStatus;

public final class RenderResponses {

  public static final String PROFILE = "profile";
  public static final String SETTINGS = "settings";
  public static final String UNSUPPORTED = "unsupported";
  public static final String RECIPE_VIEWERS = "recipeViewers";

  private RenderResponses() {}

  public static JsonObject profile(RenderProfileStatus status) {
    JsonObject result = new JsonObject();
    result.add(PROFILE, describe(status));
    return result;
  }

  public static JsonObject chatCleared(boolean sentHistory) {
    JsonObject result = new JsonObject();
    result.addProperty(ChatClearCommandHandler.PARAM_SENT_HISTORY, sentHistory);
    return result;
  }

  public static JsonObject settings(RenderSettingsStatus status) {
    JsonObject described = new JsonObject();
    RenderSettings settings = status.settings();
    for (RenderSettingKey key : RenderSettingKey.values()) {
      described.add(key.wireName(), valueOf(settings.value(key)));
    }
    JsonArray unsupported = new JsonArray();
    for (RenderSettingRefusal refusal : status.unsupported()) {
      JsonObject entry = new JsonObject();
      entry.addProperty(RenderSettingRefusalField.KEY.wireName(), refusal.key().wireName());
      entry.addProperty(RenderSettingRefusalField.REASON.wireName(), refusal.reason());
      unsupported.add(entry);
    }

    JsonArray recipeViewers = new JsonArray();
    for (RecipeViewerState recipeViewer : status.recipeViewers()) {
      JsonObject entry = new JsonObject();
      entry.addProperty(
          RecipeViewerStateField.VIEWER.wireName(), recipeViewer.viewer().wireName());
      entry.addProperty(RecipeViewerStateField.VISIBLE.wireName(), recipeViewer.visible());
      recipeViewers.add(entry);
    }

    JsonObject result = new JsonObject();
    result.add(SETTINGS, described);
    result.add(UNSUPPORTED, unsupported);
    result.add(RECIPE_VIEWERS, recipeViewers);
    return result;
  }

  private static JsonElement valueOf(Object value) {
    if (value instanceof Boolean flag) {
      return new JsonPrimitive(flag);
    }

    if (value instanceof Number number) {
      return new JsonPrimitive(number);
    }

    if (value instanceof WireNamed named) {
      return new JsonPrimitive(named.wireName());
    }

    return JsonNull.INSTANCE;
  }

  private static JsonObject describe(RenderProfileStatus status) {
    RenderProfile profile = status.profile();
    JsonObject described = new JsonObject();
    described.addProperty(RenderProfileField.PRESET.wireName(), profile.preset().wireName());
    described.addProperty(
        RenderProfileField.PARTICLES_MINIMAL.wireName(), profile.particlesMinimal());
    described.addProperty(RenderProfileField.CLOUDS_OFF.wireName(), profile.cloudsOff());
    described.addProperty(RenderProfileField.TOASTS_OFF.wireName(), profile.toastsOff());
    described.addProperty(RenderProfileField.FOG_OFF.wireName(), profile.fogOff());
    described.addProperty(RenderProfileField.DAY_TIME.wireName(), profile.dayTime());
    described.addProperty(RenderProfileField.WEATHER.wireName(), wireNameOf(profile.weather()));
    described.addProperty(RenderProfileField.HUD.wireName(), wireNameOf(profile.hud()));
    described.addProperty(
        RenderProfileField.PERSPECTIVE.wireName(), wireNameOf(profile.perspective()));
    described.addProperty(RenderProfileField.WORLD_APPLIED.wireName(), status.worldApplied());
    described.addProperty(RenderProfileField.DETAIL.wireName(), status.detail());
    return described;
  }

  private static String wireNameOf(WireNamed value) {
    if (value == null) {
      return null;
    }

    return value.wireName();
  }
}
