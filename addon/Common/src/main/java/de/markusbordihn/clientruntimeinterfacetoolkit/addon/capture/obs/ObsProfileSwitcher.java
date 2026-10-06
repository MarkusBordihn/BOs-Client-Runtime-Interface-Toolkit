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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsProfileParameter;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ObsProfileSwitcher {

  static final String PROFILE_NAME_PREFIX = "Minecraft Toolkit";
  static final String REQUEST_GET_PROFILE_LIST = "GetProfileList";
  static final String REQUEST_CREATE_PROFILE = "CreateProfile";
  static final String REQUEST_SET_CURRENT_PROFILE = "SetCurrentProfile";
  static final String REQUEST_GET_PROFILE_PARAMETER = "GetProfileParameter";
  static final String REQUEST_SET_PROFILE_PARAMETER = "SetProfileParameter";
  static final String REQUEST_SET_VIDEO_SETTINGS = "SetVideoSettings";
  static final String REQUEST_GET_VIDEO_SETTINGS = "GetVideoSettings";
  static final String REQUEST_GET_VERSION = "GetVersion";
  static final String FIELD_PROFILE_NAME = "profileName";
  static final String FIELD_PROFILES = "profiles";
  static final String FIELD_CURRENT_PROFILE_NAME = "currentProfileName";
  static final String FIELD_PARAMETER_CATEGORY = "parameterCategory";
  static final String FIELD_PARAMETER_NAME = "parameterName";
  static final String FIELD_PARAMETER_VALUE = "parameterValue";
  static final String FIELD_OBS_VERSION = "obsVersion";
  static final String FIELD_BASE_WIDTH = "baseWidth";
  static final String FIELD_BASE_HEIGHT = "baseHeight";

  static final List<ObsProfileParameter> COPIED_PARAMETERS =
      List.of(
          new ObsProfileParameter("SimpleOutput", "FilePath"),
          new ObsProfileParameter("SimpleOutput", "RecEncoder"),
          new ObsProfileParameter("Audio", "SampleRate"),
          new ObsProfileParameter("Audio", "ChannelSetup"));
  static final ObsProfileParameter OUTPUT_MODE = new ObsProfileParameter("Output", "Mode");
  static final ObsProfileParameter RECORDING_QUALITY =
      new ObsProfileParameter("SimpleOutput", "RecQuality");
  static final ObsProfileParameter RECORDING_FORMAT =
      new ObsProfileParameter("SimpleOutput", "RecFormat2");

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;
  private final ObsGameCaptureFitter gameCaptureFitter;
  private final AtomicReference<String> profileToRestore = new AtomicReference<>();

  ObsProfileSwitcher(ObsRequestSender sender, ObsGameCaptureFitter gameCaptureFitter) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.gameCaptureFitter = Objects.requireNonNull(gameCaptureFitter, "gameCaptureFitter");
  }

  static String profileName(RecordingPreset preset) {
    String label = preset == RecordingPreset.TEST ? "Test Runner" : preset.wireName();

    return "%s %s (%dx%d)".formatted(PROFILE_NAME_PREFIX, label, preset.width(), preset.height());
  }

  static boolean supportsHybridMp4(String obsVersion) {
    if (obsVersion == null) {
      return false;
    }

    String[] versionParts = obsVersion.split("\\.");
    try {
      int major = Integer.parseInt(versionParts[0]);
      int minor = versionParts.length > 1 ? Integer.parseInt(versionParts[1]) : 0;

      return major > 30 || (major == 30 && minor >= 2);
    } catch (NumberFormatException e) {
      return false;
    }
  }

  private static List<String> profileNames(JsonObject responseData) {
    if (responseData == null
        || !responseData.has(FIELD_PROFILES)
        || !responseData.get(FIELD_PROFILES).isJsonArray()) {
      return List.of();
    }

    return responseData.getAsJsonArray(FIELD_PROFILES).asList().stream()
        .filter(JsonElement::isJsonPrimitive)
        .map(JsonElement::getAsString)
        .toList();
  }

  private static JsonObject videoSettings(RecordingPreset preset) {
    JsonObject videoSettings = new JsonObject();
    videoSettings.addProperty("fpsNumerator", preset.recordedFrameRate());
    videoSettings.addProperty("fpsDenominator", 1);
    videoSettings.addProperty(FIELD_BASE_WIDTH, preset.width());
    videoSettings.addProperty(FIELD_BASE_HEIGHT, preset.height());
    videoSettings.addProperty("outputWidth", preset.width());
    videoSettings.addProperty("outputHeight", preset.height());

    return videoSettings;
  }

  boolean hasProfileToRestore() {
    return this.profileToRestore.get() != null;
  }

  CompletableFuture<Void> switchTo(RecordingPreset preset) {
    String profileName = profileName(preset);

    return this.sender
        .request(REQUEST_GET_PROFILE_LIST, new JsonObject())
        .thenCompose(profileList -> this.switchFrom(profileList, profileName, preset))
        .thenCompose(
            switched -> this.sender.request(REQUEST_SET_VIDEO_SETTINGS, videoSettings(preset)))
        .thenApply(videoSettings -> null);
  }

  CompletableFuture<Void> restore() {
    String previousProfileName = this.profileToRestore.getAndSet(null);
    if (previousProfileName == null) {
      return CompletableFuture.completedFuture(null);
    }

    return this.setCurrentProfile(previousProfileName)
        .handle(
            (response, throwable) -> {
              if (throwable != null) {
                log.warn("OBS did not switch back to profile {}.", previousProfileName, throwable);
                return false;
              }

              log.info("OBS switched back to profile {}.", previousProfileName);
              return true;
            })
        .thenCompose(
            switchedBack -> {
              if (!switchedBack) {
                return CompletableFuture.completedFuture(null);
              }

              return this.fitGameCaptureToCurrentCanvas();
            });
  }

  private CompletableFuture<Void> fitGameCaptureToCurrentCanvas() {
    return this.sender
        .request(REQUEST_GET_VIDEO_SETTINGS, new JsonObject())
        .handle(
            (videoSettings, throwable) -> {
              if (throwable != null) {
                log.warn("OBS did not report the canvas size of the restored profile.", throwable);
                return null;
              }

              return ObsProtocolHandler.objectOrNull(
                  videoSettings, ObsProtocolHandler.KEY_RESPONSE_DATA);
            })
        .thenCompose(
            videoSettings -> {
              int canvasWidth =
                  ObsProtocolHandler.numberOrZero(videoSettings, FIELD_BASE_WIDTH).intValue();
              int canvasHeight =
                  ObsProtocolHandler.numberOrZero(videoSettings, FIELD_BASE_HEIGHT).intValue();
              if (canvasWidth <= 0 || canvasHeight <= 0) {
                return CompletableFuture.completedFuture(null);
              }

              return this.gameCaptureFitter.fitToCanvas(canvasWidth, canvasHeight);
            });
  }

  private CompletableFuture<?> switchFrom(
      JsonObject profileList, String profileName, RecordingPreset preset) {
    JsonObject responseData =
        ObsProtocolHandler.objectOrNull(profileList, ObsProtocolHandler.KEY_RESPONSE_DATA);
    String currentProfileName =
        ObsProtocolHandler.stringOrEmpty(responseData, FIELD_CURRENT_PROFILE_NAME);
    if (profileName.equals(currentProfileName)) {
      return CompletableFuture.completedFuture(null);
    }

    if (!currentProfileName.isEmpty()) {
      this.profileToRestore.set(currentProfileName);
    }
    log.info("OBS switches from profile {} to {}.", currentProfileName, profileName);
    if (profileNames(responseData).contains(profileName)) {
      return this.setCurrentProfile(profileName);
    }

    return this.createProfile(profileName, currentProfileName, preset);
  }

  private CompletableFuture<?> createProfile(
      String profileName, String currentProfileName, RecordingPreset preset) {
    CompletableFuture<Map<ObsProfileParameter, String>> parameters =
        CompletableFuture.completedFuture(new LinkedHashMap<>());
    for (ObsProfileParameter parameter : COPIED_PARAMETERS) {
      parameters =
          parameters.thenCompose(
              values ->
                  this.parameterValue(parameter)
                      .thenApply(
                          value -> {
                            if (value != null) {
                              values.put(parameter, value);
                            }

                            return values;
                          }));
    }

    JsonObject createRequest = new JsonObject();
    createRequest.addProperty(FIELD_PROFILE_NAME, profileName);

    return parameters
        .thenCombine(
            this.sender.request(REQUEST_GET_VERSION, new JsonObject()),
            (values, versionResponse) -> {
              values.put(OUTPUT_MODE, "Simple");
              values.put(RECORDING_QUALITY, preset == RecordingPreset.TEST ? "Small" : "HQ");
              values.put(
                  RECORDING_FORMAT,
                  supportsHybridMp4(
                          ObsProtocolHandler.responseString(versionResponse, FIELD_OBS_VERSION))
                      ? "hybrid_mp4"
                      : "mkv");

              return values;
            })
        .thenCompose(
            values ->
                this.sender
                    .request(REQUEST_CREATE_PROFILE, createRequest)
                    .thenCompose(created -> this.setParameters(values)))
        .thenCompose(
            parametersSet -> this.reloadToApplyOutputSettings(profileName, currentProfileName))
        .thenApply(
            reloaded -> {
              log.info("OBS created profile {} from profile {}.", profileName, currentProfileName);

              return null;
            });
  }

  private CompletableFuture<JsonObject> reloadToApplyOutputSettings(
      String profileName, String otherProfileName) {
    return this.setCurrentProfile(otherProfileName)
        .thenCompose(switchedAway -> this.setCurrentProfile(profileName));
  }

  private CompletableFuture<String> parameterValue(ObsProfileParameter parameter) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_PARAMETER_CATEGORY, parameter.category());
    request.addProperty(FIELD_PARAMETER_NAME, parameter.name());

    return this.sender
        .request(REQUEST_GET_PROFILE_PARAMETER, request)
        .handle(
            (response, throwable) -> {
              if (throwable != null) {
                log.debug("OBS did not report profile parameter {}.", parameter, throwable);
                return null;
              }

              return ObsProtocolHandler.responseString(response, FIELD_PARAMETER_VALUE);
            });
  }

  private CompletableFuture<Void> setParameters(Map<ObsProfileParameter, String> values) {
    CompletableFuture<Void> parametersSet = CompletableFuture.completedFuture(null);
    for (Map.Entry<ObsProfileParameter, String> value : values.entrySet()) {
      JsonObject request = new JsonObject();
      request.addProperty(FIELD_PARAMETER_CATEGORY, value.getKey().category());
      request.addProperty(FIELD_PARAMETER_NAME, value.getKey().name());
      request.addProperty(FIELD_PARAMETER_VALUE, value.getValue());
      parametersSet =
          parametersSet.thenCompose(
              previousSet ->
                  this.sender
                      .request(REQUEST_SET_PROFILE_PARAMETER, request)
                      .thenApply(response -> null));
    }

    return parametersSet;
  }

  private CompletableFuture<JsonObject> setCurrentProfile(String profileName) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_PROFILE_NAME, profileName);

    return this.sender.request(REQUEST_SET_CURRENT_PROFILE, request);
  }
}
