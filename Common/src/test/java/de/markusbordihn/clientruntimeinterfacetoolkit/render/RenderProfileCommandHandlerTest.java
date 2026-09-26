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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.HudVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfileStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RenderProfileCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final long NOON = 6000L;

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RecordingController controller = new RecordingController();
  private final RenderProfileService renderProfileService =
      new RenderProfileService(this.clientTaskExecutor, this.controller);
  private final RenderProfileCommandHandler handler =
      new RenderProfileCommandHandler(this.renderProfileService);

  private static JsonObject params(String name, String value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  private static ApiErrorCode errorCodeOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private JsonObject awaitProfile(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return CommandFixtures.resultOf(deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS))
        .getAsJsonObject(RenderResponses.PROFILE);
  }

  private CommandResult handle(JsonObject params) {
    return CommandFixtures.handled(this.handler, params);
  }

  @Test
  @DisplayName("The command needs the render profile capability")
  void commandNeedsTheRenderProfileCapability() {
    Assertions.assertEquals(
        ToolkitCapability.RENDER_PROFILE.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Without a preset the deterministic profile is applied")
  void withoutPresetTheDeterministicProfileIsApplied() throws Exception {
    JsonObject profile = this.awaitProfile(this.handle(new JsonObject()));

    Assertions.assertEquals(RenderProfile.DETERMINISTIC, this.controller.applied.get(0));
    Assertions.assertEquals(
        RenderProfilePreset.DETERMINISTIC.wireName(), profile.get("preset").getAsString());
    Assertions.assertTrue(profile.get("particlesMinimal").getAsBoolean());
    Assertions.assertTrue(profile.get("cloudsOff").getAsBoolean());
    Assertions.assertTrue(profile.get("toastsOff").getAsBoolean());
    Assertions.assertTrue(profile.get("fogOff").getAsBoolean());
    Assertions.assertEquals(WeatherKind.CLEAR.wireName(), profile.get("weather").getAsString());
    Assertions.assertTrue(profile.get("dayTime").isJsonNull());
    Assertions.assertTrue(profile.get("worldApplied").getAsBoolean());
  }

  @Test
  @DisplayName("A day time and a weather reach the controller and the answer")
  void dayTimeAndWeatherReachTheControllerAndTheAnswer() throws Exception {
    JsonObject params =
        params(RenderProfileCommandHandler.PARAM_WEATHER, WeatherKind.RAIN.wireName());
    params.addProperty(RenderProfileCommandHandler.PARAM_DAY_TIME, NOON);
    JsonObject profile = this.awaitProfile(this.handle(params));

    Assertions.assertEquals(
        RenderProfile.DETERMINISTIC.withDayTime(NOON).withWeather(WeatherKind.RAIN),
        this.controller.applied.get(0));
    Assertions.assertEquals(NOON, profile.get("dayTime").getAsLong());
    Assertions.assertEquals(WeatherKind.RAIN.wireName(), profile.get("weather").getAsString());
  }

  @Test
  @DisplayName("A HUD and a perspective reach the controller and the answer")
  void hudAndPerspectiveReachTheControllerAndTheAnswer() throws Exception {
    JsonObject params =
        params(RenderProfileCommandHandler.PARAM_HUD, HudVisibility.HIDDEN.wireName());
    params.addProperty(
        RenderProfileCommandHandler.PARAM_PERSPECTIVE, CameraPerspective.BACK.wireName());
    JsonObject profile = this.awaitProfile(this.handle(params));

    Assertions.assertEquals(
        RenderProfile.DETERMINISTIC
            .withHud(HudVisibility.HIDDEN)
            .withPerspective(CameraPerspective.BACK),
        this.controller.applied.get(0));
    Assertions.assertEquals(HudVisibility.HIDDEN.wireName(), profile.get("hud").getAsString());
    Assertions.assertEquals(
        CameraPerspective.BACK.wireName(), profile.get("perspective").getAsString());
  }

  @Test
  @DisplayName("Without a HUD and a perspective both stay as they are")
  void withoutHudAndPerspectiveBothStayAsTheyAre() throws Exception {
    JsonObject profile = this.awaitProfile(this.handle(new JsonObject()));

    Assertions.assertNull(this.controller.applied.get(0).hud());
    Assertions.assertNull(this.controller.applied.get(0).perspective());
    Assertions.assertTrue(profile.get("hud").isJsonNull());
    Assertions.assertTrue(profile.get("perspective").isJsonNull());
  }

  @Test
  @DisplayName("The vanilla preset takes neither a HUD nor a perspective")
  void vanillaPresetTakesNoHudOrPerspective() {
    JsonObject withHud =
        params(RenderProfileCommandHandler.PARAM_PRESET, RenderProfilePreset.VANILLA.wireName());
    withHud.addProperty(RenderProfileCommandHandler.PARAM_HUD, HudVisibility.SHOWN.wireName());
    JsonObject withPerspective =
        params(RenderProfileCommandHandler.PARAM_PRESET, RenderProfilePreset.VANILLA.wireName());
    withPerspective.addProperty(
        RenderProfileCommandHandler.PARAM_PERSPECTIVE, CameraPerspective.FIRST.wireName());

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(this.handle(withHud)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, errorCodeOf(this.handle(withPerspective)));
    Assertions.assertTrue(this.controller.applied.isEmpty());
  }

  @Test
  @DisplayName("An unknown HUD and an unknown perspective are refused")
  void unknownHudAndPerspectiveAreRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handle(params(RenderProfileCommandHandler.PARAM_HUD, "off"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handle(params(RenderProfileCommandHandler.PARAM_PERSPECTIVE, "top"))));
  }

  @Test
  @DisplayName("The vanilla preset puts every value back")
  void vanillaPresetPutsEveryValueBack() throws Exception {
    JsonObject profile =
        this.awaitProfile(
            this.handle(
                params(
                    RenderProfileCommandHandler.PARAM_PRESET,
                    RenderProfilePreset.VANILLA.wireName())));

    Assertions.assertEquals(RenderProfile.VANILLA, this.controller.applied.get(0));
    Assertions.assertEquals(
        RenderProfilePreset.VANILLA.wireName(), profile.get("preset").getAsString());
    Assertions.assertFalse(profile.get("particlesMinimal").getAsBoolean());
  }

  @Test
  @DisplayName("The vanilla preset takes neither a day time nor a weather")
  void vanillaPresetTakesNoDayTimeOrWeather() {
    JsonObject params =
        params(RenderProfileCommandHandler.PARAM_PRESET, RenderProfilePreset.VANILLA.wireName());
    params.addProperty(RenderProfileCommandHandler.PARAM_DAY_TIME, NOON);

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(this.handle(params)));
    Assertions.assertTrue(this.controller.applied.isEmpty());
  }

  @Test
  @DisplayName("An unknown preset, an unknown weather and a day time out of range are refused")
  void unknownValuesAreRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handle(params(RenderProfileCommandHandler.PARAM_PRESET, "cinematic"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handle(params(RenderProfileCommandHandler.PARAM_WEATHER, "snow"))));

    JsonObject outOfRange = new JsonObject();
    outOfRange.addProperty(
        RenderProfileCommandHandler.PARAM_DAY_TIME, RenderProfile.MAXIMUM_DAY_TIME + 1L);

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(this.handle(outOfRange)));
    Assertions.assertTrue(this.controller.applied.isEmpty());
  }

  @Test
  @DisplayName("A day time that is not a number is refused")
  void dayTimeThatIsNotANumberIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handle(params(RenderProfileCommandHandler.PARAM_DAY_TIME, "noon"))));
  }

  @Test
  @DisplayName("The end of the owning session puts the profile back")
  void endOfOwningSessionPutsTheProfileBack() throws Exception {
    this.awaitProfile(this.handle(new JsonObject()));

    this.renderProfileService.sessionClosed("s2");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(0, this.controller.restored);

    this.renderProfileService.sessionClosed(CommandFixtures.context().session().id());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(1, this.controller.restored);
  }

  @Test
  @DisplayName("A client without a controller answers with an unavailable capability")
  void clientWithoutControllerAnswersUnavailable() {
    RenderProfileCommandHandler withoutController =
        new RenderProfileCommandHandler(new RenderProfileService(this.clientTaskExecutor, null));

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(CommandFixtures.handled(withoutController, new JsonObject())));
  }

  private static final class RecordingController implements RenderProfileController {

    private final List<RenderProfile> applied = new ArrayList<>();
    private int restored;

    @Override
    public RenderProfileStatus apply(RenderProfile profile) {
      this.applied.add(profile);
      return new RenderProfileStatus(profile, true, null);
    }

    @Override
    public RenderProfileStatus restore() {
      this.restored++;
      return RenderProfileStatus.vanilla(true);
    }
  }
}
