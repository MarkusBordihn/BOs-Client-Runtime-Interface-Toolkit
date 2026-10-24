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

  static final ObsProfileParameter RECORDING_PATH =
      new ObsProfileParameter("SimpleOutput", "FilePath");
  static final ObsProfileParameter RECORDING_ENCODER =
      new ObsProfileParameter("SimpleOutput", "RecEncoder");
  static final ObsProfileParameter AUDIO_SAMPLE_RATE =
      new ObsProfileParameter("Audio", "SampleRate");
  static final ObsProfileParameter AUDIO_CHANNEL_SETUP =
      new ObsProfileParameter("Audio", "ChannelSetup");
  static final ObsProfileParameter OUTPUT_MODE = new ObsProfileParameter("Output", "Mode");
  static final ObsProfileParameter RECORDING_QUALITY =
      new ObsProfileParameter("SimpleOutput", "RecQuality");
  static final ObsProfileParameter RECORDING_FORMAT =
      new ObsProfileParameter("SimpleOutput", "RecFormat2");
  static final ObsProfileParameter NVENC_PRESET =
      new ObsProfileParameter("SimpleOutput", "NVENCPreset2");
  static final ObsProfileParameter TOOLKIT_PROFILE_VERSION =
      new ObsProfileParameter("MinecraftToolkit", "ProfileVersion");
  static final List<ObsProfileParameter> COPIED_PARAMETERS =
      List.of(RECORDING_PATH, RECORDING_ENCODER);
  static final List<ObsProfileParameter> MANAGED_PARAMETERS =
      List.of(
          OUTPUT_MODE,
          RECORDING_QUALITY,
          NVENC_PRESET,
          RECORDING_FORMAT,
          RECORDING_PATH,
          RECORDING_ENCODER,
          AUDIO_SAMPLE_RATE,
          AUDIO_CHANNEL_SETUP,
          TOOLKIT_PROFILE_VERSION);
  static final String CURRENT_TOOLKIT_PROFILE_VERSION = "2";
  static final String SIMPLE_OUTPUT_MODE = "Simple";
  static final String HIGH_QUALITY_MEDIUM_FILE_SIZE = "Small";
  static final String INDISTINGUISHABLE_QUALITY = "HQ";
  static final String RECORDING_NVENC_PRESET = "p6";
  static final String TEST_NVENC_PRESET = "p5";
  static final String RECORDING_SAMPLE_RATE = "48000";
  static final String RECORDING_CHANNEL_SETUP = "Stereo";
  static final Map<String, String> HEVC_ENCODER_OF_H264_ENCODER =
      Map.of("nvenc", "nvenc_hevc", "amd", "amd_hevc", "apple_h264", "apple_hevc");

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;
  private final AtomicReference<String> profileToRestore = new AtomicReference<>();

  ObsProfileSwitcher(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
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

  static Map<ObsProfileParameter, String> changedParameters(
      RecordingPreset preset,
      Map<ObsProfileParameter, String> takenOverValues,
      Map<ObsProfileParameter, String> profileValues,
      String obsVersion) {
    Map<ObsProfileParameter, String> wantedValues = new LinkedHashMap<>(takenOverValues);
    if (!CURRENT_TOOLKIT_PROFILE_VERSION.equals(profileValues.get(TOOLKIT_PROFILE_VERSION))) {
      boolean testPreset = preset == RecordingPreset.TEST;
      wantedValues.put(OUTPUT_MODE, SIMPLE_OUTPUT_MODE);
      wantedValues.put(
          RECORDING_QUALITY, testPreset ? HIGH_QUALITY_MEDIUM_FILE_SIZE : INDISTINGUISHABLE_QUALITY);
      wantedValues.put(NVENC_PRESET, testPreset ? TEST_NVENC_PRESET : RECORDING_NVENC_PRESET);
      wantedValues.put(RECORDING_FORMAT, supportsHybridMp4(obsVersion) ? "hybrid_mp4" : "mkv");
      wantedValues.put(AUDIO_SAMPLE_RATE, RECORDING_SAMPLE_RATE);
      wantedValues.put(AUDIO_CHANNEL_SETUP, RECORDING_CHANNEL_SETUP);
      String encoder =
          wantedValues.getOrDefault(RECORDING_ENCODER, profileValues.get(RECORDING_ENCODER));
      if (encoder != null) {
        wantedValues.put(
            RECORDING_ENCODER, HEVC_ENCODER_OF_H264_ENCODER.getOrDefault(encoder, encoder));
      }
      wantedValues.put(TOOLKIT_PROFILE_VERSION, CURRENT_TOOLKIT_PROFILE_VERSION);
    }
    wantedValues
        .entrySet()
        .removeIf(wanted -> wanted.getValue().equals(profileValues.get(wanted.getKey())));

    return wantedValues;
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
    return this.sender
        .request(REQUEST_GET_PROFILE_LIST, new JsonObject())
        .thenCompose(profileList -> this.switchFrom(profileList, preset))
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
                return null;
              }

              log.info("OBS switched back to profile {}.", previousProfileName);
              return null;
            });
  }

  private CompletableFuture<?> switchFrom(JsonObject profileList, RecordingPreset preset) {
    String profileName = profileName(preset);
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
    boolean profileExists = profileNames(responseData).contains(profileName);

    CompletableFuture<Map<ObsProfileParameter, String>> takenOverValuesFuture =
        profileExists
            ? CompletableFuture.completedFuture(Map.of())
            : this.parameterValues(COPIED_PARAMETERS);

    return takenOverValuesFuture
        .thenCompose(
            takenOverValues ->
                this.switchOrCreate(profileName, profileExists)
                    .thenCompose(
                        switched ->
                            this.updateProfile(
                                preset, profileName, currentProfileName, takenOverValues)));
  }

  private CompletableFuture<JsonObject> switchOrCreate(String profileName, boolean profileExists) {
    if (profileExists) {
      return this.setCurrentProfile(profileName);
    }

    JsonObject createRequest = new JsonObject();
    createRequest.addProperty(FIELD_PROFILE_NAME, profileName);

    return this.sender
        .request(REQUEST_CREATE_PROFILE, createRequest)
        .thenApply(
            created -> {
              log.info("OBS created profile {}.", profileName);

              return created;
            });
  }

  private CompletableFuture<?> updateProfile(
      RecordingPreset preset,
      String profileName,
      String previousProfileName,
      Map<ObsProfileParameter, String> takenOverValues) {
    return this.parameterValues(MANAGED_PARAMETERS)
        .thenCombine(
            this.sender.request(REQUEST_GET_VERSION, new JsonObject()),
            (profileValues, versionResponse) ->
                changedParameters(
                    preset,
                    takenOverValues,
                    profileValues,
                    ObsProtocolHandler.responseString(versionResponse, FIELD_OBS_VERSION)))
        .thenCompose(
            changedValues -> {
              if (changedValues.isEmpty()) {
                return CompletableFuture.completedFuture(null);
              }

              log.info(
                  "OBS updates {} of profile {}.",
                  changedValues.keySet().stream().map(ObsProfileParameter::name).toList(),
                  profileName);
              return this.setParameters(changedValues)
                  .thenCompose(
                      parametersSet ->
                          this.reloadToApplyOutputSettings(profileName, previousProfileName));
            });
  }

  private CompletableFuture<JsonObject> reloadToApplyOutputSettings(
      String profileName, String otherProfileName) {
    return this.setCurrentProfile(otherProfileName)
        .thenCompose(switchedAway -> this.setCurrentProfile(profileName));
  }

  private CompletableFuture<Map<ObsProfileParameter, String>> parameterValues(
      List<ObsProfileParameter> parameters) {
    CompletableFuture<Map<ObsProfileParameter, String>> parameterValues =
        CompletableFuture.completedFuture(new LinkedHashMap<>());
    for (ObsProfileParameter parameter : parameters) {
      parameterValues =
          parameterValues.thenCompose(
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

    return parameterValues;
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
