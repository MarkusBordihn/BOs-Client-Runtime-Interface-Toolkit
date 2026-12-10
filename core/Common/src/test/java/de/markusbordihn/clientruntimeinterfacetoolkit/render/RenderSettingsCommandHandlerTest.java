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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RenderSettingsCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final long NOON = 6000L;

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RecordingRenderSettingsController controller =
      new RecordingRenderSettingsController();
  private final RenderSettingsService renderSettingsService =
      new RenderSettingsService(this.clientTaskExecutor, this.controller);
  private final RenderSettingsSetCommandHandler setHandler =
      new RenderSettingsSetCommandHandler(this.renderSettingsService);
  private final RenderSettingsResetCommandHandler resetHandler =
      new RenderSettingsResetCommandHandler(this.renderSettingsService);

  private static JsonObject settingsOf(JsonObject result) {
    return result.getAsJsonObject(RenderResponses.SETTINGS);
  }

  private JsonObject await(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return CommandFixtures.resultOf(
        deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS));
  }

  private JsonObject set(String json) throws Exception {
    return this.await(CommandFixtures.handled(this.setHandler, params(json)));
  }

  private JsonObject reset(String json) throws Exception {
    return this.await(CommandFixtures.handled(this.resetHandler, params(json)));
  }

  @Test
  @DisplayName("Set and reset need the render profile capability")
  void commandsNeedTheRenderProfileCapability() {
    Assertions.assertEquals(
        ToolkitCapability.RENDER_PROFILE.capability(), this.setHandler.capability());
    Assertions.assertEquals(
        ToolkitCapability.RENDER_PROFILE.capability(), this.resetHandler.capability());
  }

  @Test
  @DisplayName("Set passes only the named settings and answers with every key")
  void setPassesOnlyNamedSettings() throws Exception {
    JsonObject settings = settingsOf(this.set("{\"hud\": false, \"particles\": \"minimal\"}"));

    Assertions.assertEquals(
        RenderSettings.EMPTY.withHud(false).withParticles(ParticleLevel.MINIMAL),
        this.controller.applied.get(0));
    Assertions.assertFalse(settings.get("hud").getAsBoolean());
    Assertions.assertEquals(
        ParticleLevel.MINIMAL.wireName(), settings.get("particles").getAsString());
    Assertions.assertTrue(settings.get("gui").isJsonNull());
    Assertions.assertEquals(RenderSettingKey.values().length, settings.size());
  }

  @Test
  @DisplayName("Set passes name tags and autosave indicator")
  void setPassesNameTagsAndAutosaveIndicator() throws Exception {
    JsonObject settings =
        settingsOf(this.set("{\"nameTags\": false, \"autosaveIndicator\": false}"));

    Assertions.assertEquals(
        RenderSettings.EMPTY.withNameTags(false).withAutosaveIndicator(false),
        this.controller.applied.get(0));
    Assertions.assertFalse(settings.get("nameTags").getAsBoolean());
    Assertions.assertFalse(settings.get("autosaveIndicator").getAsBoolean());
  }

  @Test
  @DisplayName("Set passes the action bar")
  void setPassesActionBar() throws Exception {
    JsonObject settings = settingsOf(this.set("{\"actionBar\": false}"));

    Assertions.assertEquals(
        RenderSettings.EMPTY.withActionBar(false), this.controller.applied.get(0));
    Assertions.assertFalse(settings.get("actionBar").getAsBoolean());
  }

  @Test
  @DisplayName("Set passes the recipe viewer, which the vanilla profile keeps")
  void setPassesRecipeViewer() throws Exception {
    JsonObject result = this.set("{\"recipeViewer\": false}");

    Assertions.assertEquals(
        RenderSettings.EMPTY.withRecipeViewer(false), this.controller.applied.get(0));
    Assertions.assertFalse(settingsOf(result).get("recipeViewer").getAsBoolean());
    Assertions.assertTrue(result.getAsJsonArray("recipeViewers").isEmpty());
  }

  @Test
  @DisplayName("Set passes brightness, distances, sound volume, system cursor and GUI scale")
  void setPassesClientOptions() throws Exception {
    JsonObject settings =
        settingsOf(
            this.set(
                "{\"brightness\": 0, \"renderDistance\": 2, \"simulationDistance\": 32,"
                    + " \"soundVolume\": 100, \"systemCursor\": false, \"guiScale\": 8}"));

    Assertions.assertEquals(
        RenderSettings.EMPTY
            .withBrightness(0)
            .withRenderDistance(2)
            .withSimulationDistance(32)
            .withSoundVolume(100)
            .withSystemCursor(false)
            .withGuiScale(8),
        this.controller.applied.get(0));
    Assertions.assertEquals(0, settings.get("brightness").getAsInt());
    Assertions.assertEquals(2, settings.get("renderDistance").getAsInt());
    Assertions.assertEquals(32, settings.get("simulationDistance").getAsInt());
    Assertions.assertEquals(100, settings.get("soundVolume").getAsInt());
    Assertions.assertFalse(settings.get("systemCursor").getAsBoolean());
    Assertions.assertEquals(8, settings.get("guiScale").getAsInt());
  }

  @Test
  @DisplayName("A second set keeps the settings of the first one")
  void secondSetKeepsFirstSettings() throws Exception {
    this.set("{\"chat\": false}");
    this.set("{\"clouds\": \"fast\"}");
    JsonObject settings = settingsOf(this.await(this.renderSettingsService.get()));

    Assertions.assertFalse(settings.get("chat").getAsBoolean());
    Assertions.assertEquals(CloudMode.FAST.wireName(), settings.get("clouds").getAsString());
  }

  @Test
  @DisplayName("Set refuses an empty call, unknown names, wrong or out of range values and fov")
  void setRefusesInvalidParameters() {
    for (String json :
        List.of(
            "{}",
            "{\"fov\": 70}",
            "{\"hud\": \"no\"}",
            "{\"clouds\": \"thick\"}",
            "{\"dayTime\": 24000}",
            "{\"brightness\": 101}",
            "{\"soundVolume\": -1}",
            "{\"renderDistance\": 1}",
            "{\"renderDistance\": 33}",
            "{\"simulationDistance\": 4}",
            "{\"systemCursor\": \"hidden\"}",
            "{\"guiScale\": -1}",
            "{\"guiScale\": 9}")) {
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS,
          errorCodeOf(CommandFixtures.handled(this.setHandler, params(json))),
          json);
    }
    Assertions.assertTrue(this.controller.applied.isEmpty());
  }

  @Test
  @DisplayName("On a server time and weather are reported unsupported while the rest applies")
  void serverReportsWorldSettingsUnsupported() throws Exception {
    this.controller.remoteServer = true;
    JsonObject result = this.set("{\"dayTime\": " + NOON + ", \"hud\": false}");
    JsonObject refusal =
        result.getAsJsonArray(RenderResponses.UNSUPPORTED).get(0).getAsJsonObject();

    Assertions.assertEquals(1, result.getAsJsonArray(RenderResponses.UNSUPPORTED).size());
    Assertions.assertEquals(RenderSettingKey.DAY_TIME.wireName(), refusal.get("key").getAsString());
    Assertions.assertEquals(
        RecordingRenderSettingsController.REMOTE_SERVER_REASON,
        refusal.get("reason").getAsString());
    Assertions.assertTrue(settingsOf(result).get("dayTime").isJsonNull());
    Assertions.assertFalse(settingsOf(result).get("hud").getAsBoolean());
  }

  @Test
  @DisplayName("Reset with keys puts back only the named settings")
  void resetWithKeysPutsBackNamedSettings() throws Exception {
    this.set("{\"hud\": false, \"fog\": false}");
    JsonObject settings = settingsOf(this.reset("{\"keys\": [\"fog\"]}"));

    Assertions.assertEquals(EnumSet.of(RenderSettingKey.FOG), this.controller.resets.get(0));
    Assertions.assertFalse(settings.get("hud").getAsBoolean());
    Assertions.assertTrue(settings.get("fog").isJsonNull());
  }

  @Test
  @DisplayName("Reset without keys puts back every setting and releases the session")
  void resetWithoutKeysPutsBackEverySetting() throws Exception {
    this.set("{\"hud\": false}");
    JsonArray unsupported = this.reset("{}").getAsJsonArray(RenderResponses.UNSUPPORTED);
    this.renderSettingsService.sessionClosed(CommandFixtures.context().session().id());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertTrue(unsupported.isEmpty());
    Assertions.assertEquals(1, this.controller.resets.size());
    Assertions.assertEquals(EnumSet.allOf(RenderSettingKey.class), this.controller.resets.get(0));
  }

  @Test
  @DisplayName("Reset refuses an empty key list and an unknown key")
  void resetRefusesInvalidKeys() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.resetHandler, params("{\"keys\": []}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.resetHandler, params("{\"keys\": [\"fov\"]}"))));
    Assertions.assertTrue(this.controller.resets.isEmpty());
  }

  @Test
  @DisplayName("The end of the owning session puts every setting back")
  void endOfOwningSessionPutsSettingsBack() throws Exception {
    this.set("{\"crosshair\": false}");

    this.renderSettingsService.sessionClosed("s2");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertTrue(this.controller.resets.isEmpty());

    this.renderSettingsService.sessionClosed(CommandFixtures.context().session().id());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(RenderSettings.EMPTY, this.controller.status().settings());
  }

  @Test
  @DisplayName("The end of the owning session puts the GUI scale back as well")
  void endOfOwningSessionPutsGuiScaleBack() throws Exception {
    this.set("{\"crosshair\": false, \"guiScale\": 2}");

    this.renderSettingsService.sessionClosed(CommandFixtures.context().session().id());
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(RenderSettings.EMPTY, this.controller.status().settings());
  }

  @Test
  @DisplayName("A client without a controller answers with an unavailable capability")
  void clientWithoutControllerAnswersUnavailable() {
    RenderSettingsService withoutController =
        new RenderSettingsService(this.clientTaskExecutor, null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(
            CommandFixtures.handled(
                new RenderSettingsSetCommandHandler(withoutController),
                params("{\"hud\": false}"))));
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, errorCodeOf(withoutController.get()));
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, errorCodeOf(withoutController.clearChat(false)));
  }

  @Test
  @DisplayName("Chat clear keeps the sent history unless asked and leaves the settings alone")
  void chatClearKeepsSentHistoryUnlessAsked() throws Exception {
    ChatClearCommandHandler chatClearHandler =
        new ChatClearCommandHandler(this.renderSettingsService);

    JsonObject kept = this.await(CommandFixtures.handled(chatClearHandler, params("{}")));
    JsonObject cleared =
        this.await(
            CommandFixtures.handled(chatClearHandler, params("{\"sentHistory\": true}")));

    Assertions.assertFalse(kept.get(ChatClearCommandHandler.PARAM_SENT_HISTORY).getAsBoolean());
    Assertions.assertTrue(
        cleared.get(ChatClearCommandHandler.PARAM_SENT_HISTORY).getAsBoolean());
    Assertions.assertEquals(List.of(false, true), this.controller.chatClears);
    Assertions.assertTrue(this.controller.applied.isEmpty());
    Assertions.assertEquals(
        ToolkitCapability.RENDER_PROFILE.capability(), chatClearHandler.capability());
  }
}
