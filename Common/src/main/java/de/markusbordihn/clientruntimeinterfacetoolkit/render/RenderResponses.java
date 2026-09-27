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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderProfileField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfileStatus;

public final class RenderResponses {

  public static final String PROFILE = "profile";

  private RenderResponses() {}

  public static JsonObject profile(RenderProfileStatus status) {
    JsonObject result = new JsonObject();
    result.add(PROFILE, describe(status));
    return result;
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
