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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ObsToolkitScene {

  static final String NAME = "Minecraft Toolkit";
  static final String GAME_CAPTURE_INPUT_NAME = NAME + " Game Capture";
  static final String MARKER_INPUT_NAME = NAME + " Marker";
  static final String GAME_CAPTURE_INPUT_KIND = "game_capture";
  static final List<String> TEXT_INPUT_KIND_PREFIXES = List.of("text_gdiplus", "text_ft2_source");
  static final String GAME_WINDOW_TITLE = "Minecraft";
  static final String GAME_WINDOW_CLASS = "SDL_app";
  static final String DEFAULT_GAME_EXECUTABLE = "javaw.exe";
  static final int WINDOW_PRIORITY_EXECUTABLE = 2;
  // OBS's default hook rate needs about seven seconds for Minecraft, longer than a short test.
  static final int HOOK_RATE_FASTEST = 3;
  static final String REQUEST_GET_SCENE_LIST = "GetSceneList";
  static final String REQUEST_CREATE_SCENE = "CreateScene";
  static final String REQUEST_GET_INPUT_LIST = "GetInputList";
  static final String REQUEST_GET_INPUT_KIND_LIST = "GetInputKindList";
  static final String REQUEST_CREATE_INPUT = "CreateInput";
  static final String REQUEST_SET_INPUT_SETTINGS = "SetInputSettings";
  static final String REQUEST_SET_INPUT_MUTE = "SetInputMute";
  static final String FIELD_SCENES = "scenes";
  static final String FIELD_SCENE_NAME = "sceneName";
  static final String FIELD_INPUTS = "inputs";
  static final String FIELD_INPUT_NAME = "inputName";
  static final String FIELD_INPUT_KIND = "inputKind";
  static final String FIELD_INPUT_KINDS = "inputKinds";
  static final String FIELD_INPUT_SETTINGS = "inputSettings";
  static final String FIELD_OVERLAY = "overlay";
  static final String FIELD_INPUT_MUTED = "inputMuted";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;
  private final ObsGameCaptureFitter gameCaptureFitter;
  private final String gameExecutable;

  ObsToolkitScene(ObsRequestSender sender, String gameExecutable) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.gameCaptureFitter = new ObsGameCaptureFitter(sender);
    this.gameExecutable = Objects.requireNonNull(gameExecutable, "gameExecutable");
  }

  static String currentGameExecutable() {
    return ProcessHandle.current()
        .info()
        .command()
        .map(command -> Path.of(command).getFileName())
        .map(Path::toString)
        .orElse(DEFAULT_GAME_EXECUTABLE);
  }

  static String windowSetting(String title, String windowClass, String executable) {
    return encodeWindowPart(title)
        + ":"
        + encodeWindowPart(windowClass)
        + ":"
        + encodeWindowPart(executable);
  }

  static JsonObject gameCaptureSettings(String executable) {
    JsonObject settings = new JsonObject();
    settings.addProperty("capture_mode", "window");
    settings.addProperty(
        "window", windowSetting(GAME_WINDOW_TITLE, GAME_WINDOW_CLASS, executable));
    settings.addProperty("priority", WINDOW_PRIORITY_EXECUTABLE);
    settings.addProperty("hook_rate", HOOK_RATE_FASTEST);
    settings.addProperty("capture_audio", true);

    return settings;
  }

  static Optional<String> textInputKind(List<String> inputKinds) {
    for (String prefix : TEXT_INPUT_KIND_PREFIXES) {
      Optional<String> newestVersion =
          inputKinds.stream()
              .filter(inputKind -> inputKind.startsWith(prefix))
              .max(
                  Comparator.comparingInt(String::length)
                      .thenComparing(Comparator.naturalOrder()));
      if (newestVersion.isPresent()) {
        return newestVersion;
      }
    }

    return Optional.empty();
  }

  private static String encodeWindowPart(String part) {
    return part.replace("#", "#22").replace(":", "#3A");
  }

  private static JsonObject createInputRequest(
      String inputName, String inputKind, JsonObject inputSettings) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_SCENE_NAME, NAME);
    request.addProperty(FIELD_INPUT_NAME, inputName);
    request.addProperty(FIELD_INPUT_KIND, inputKind);
    request.add(FIELD_INPUT_SETTINGS, inputSettings);

    return request;
  }

  CompletableFuture<Void> prepare() {
    return this.sender
        .request(REQUEST_GET_SCENE_LIST, new JsonObject())
        .thenCompose(this::createSceneIfMissing)
        .thenCompose(sceneReady -> this.sender.request(REQUEST_GET_INPUT_LIST, new JsonObject()))
        .thenCompose(
            inputList ->
                this.sender
                    .request(REQUEST_GET_INPUT_KIND_LIST, new JsonObject())
                    .thenCompose(
                        inputKindList ->
                            this.prepareInputs(
                                ObsProtocolHandler.responseObjectStrings(
                                    inputList, FIELD_INPUTS, FIELD_INPUT_NAME),
                                ObsProtocolHandler.responseStrings(
                                    inputKindList, FIELD_INPUT_KINDS))));
  }

  CompletableFuture<Void> show(int canvasWidth, int canvasHeight) {
    return this.sender
        .request(
            ObsProgramSceneSwitcher.REQUEST_SET_CURRENT_PROGRAM_SCENE,
            ObsProgramSceneSwitcher.sceneRequest(NAME))
        .thenCompose(
            sceneShown -> this.gameCaptureFitter.fitToCanvas(NAME, canvasWidth, canvasHeight));
  }

  private CompletableFuture<?> createSceneIfMissing(JsonObject sceneList) {
    if (ObsProtocolHandler.responseObjectStrings(sceneList, FIELD_SCENES, FIELD_SCENE_NAME)
        .contains(NAME)) {
      return CompletableFuture.completedFuture(null);
    }

    log.info("OBS creates scene {}.", NAME);
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_SCENE_NAME, NAME);

    return this.sender.request(REQUEST_CREATE_SCENE, request);
  }

  private CompletableFuture<Void> prepareInputs(List<String> inputNames, List<String> inputKinds) {
    return this.prepareGameCapture(inputNames, inputKinds)
        .thenCompose(gameCaptureReady -> this.createMarkerIfMissing(inputNames, inputKinds))
        .thenApply(inputsReady -> null);
  }

  private CompletableFuture<?> prepareGameCapture(
      List<String> inputNames, List<String> inputKinds) {
    JsonObject settings = gameCaptureSettings(this.gameExecutable);
    if (inputNames.contains(GAME_CAPTURE_INPUT_NAME)) {
      JsonObject request = new JsonObject();
      request.addProperty(FIELD_INPUT_NAME, GAME_CAPTURE_INPUT_NAME);
      request.add(FIELD_INPUT_SETTINGS, settings);
      request.addProperty(FIELD_OVERLAY, true);
      JsonObject unmuteRequest = new JsonObject();
      unmuteRequest.addProperty(FIELD_INPUT_NAME, GAME_CAPTURE_INPUT_NAME);
      unmuteRequest.addProperty(FIELD_INPUT_MUTED, false);

      return this.sender
          .request(REQUEST_SET_INPUT_SETTINGS, request)
          .thenCompose(
              settingsApplied -> this.sender.request(REQUEST_SET_INPUT_MUTE, unmuteRequest));
    }

    if (!inputKinds.contains(GAME_CAPTURE_INPUT_KIND)) {
      log.warn(
          "OBS offers no Game Capture, add a capture of the game window to scene {} yourself.",
          NAME);
      return CompletableFuture.completedFuture(null);
    }

    log.info("OBS creates input {} for {}.", GAME_CAPTURE_INPUT_NAME, this.gameExecutable);
    return this.sender.request(
        REQUEST_CREATE_INPUT,
        createInputRequest(GAME_CAPTURE_INPUT_NAME, GAME_CAPTURE_INPUT_KIND, settings));
  }

  private CompletableFuture<?> createMarkerIfMissing(
      List<String> inputNames, List<String> inputKinds) {
    if (inputNames.contains(MARKER_INPUT_NAME)) {
      return CompletableFuture.completedFuture(null);
    }

    Optional<String> textInputKind = textInputKind(inputKinds);
    if (textInputKind.isEmpty()) {
      log.warn("OBS offers no text source, markers stay invisible in scene {}.", NAME);
      return CompletableFuture.completedFuture(null);
    }

    log.info("OBS creates input {}.", MARKER_INPUT_NAME);
    JsonObject text = new JsonObject();
    text.addProperty(ObsWebSocketProvider.FIELD_TEXT, "");

    return this.sender.request(
        REQUEST_CREATE_INPUT, createInputRequest(MARKER_INPUT_NAME, textInputKind.get(), text));
  }
}
