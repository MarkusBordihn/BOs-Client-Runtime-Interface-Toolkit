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
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ObsGameCaptureFitter {

  static final String REQUEST_GET_CURRENT_PROGRAM_SCENE = "GetCurrentProgramScene";
  static final String REQUEST_GET_SCENE_ITEM_LIST = "GetSceneItemList";
  static final String REQUEST_SET_SCENE_ITEM_TRANSFORM = "SetSceneItemTransform";
  static final String FIELD_CURRENT_PROGRAM_SCENE_NAME = "currentProgramSceneName";
  static final String FIELD_SCENE_NAME = "sceneName";
  static final String FIELD_SCENE_ITEMS = "sceneItems";
  static final String FIELD_SCENE_ITEM_ID = "sceneItemId";
  static final String FIELD_SCENE_ITEM_TRANSFORM = "sceneItemTransform";
  static final String FIELD_INPUT_KIND = "inputKind";
  static final String BOUNDS_SCALE_INNER = "OBS_BOUNDS_SCALE_INNER";
  static final int ALIGNMENT_TOP_LEFT = 5;
  static final int ALIGNMENT_CENTER = 0;
  static final Set<String> GAME_WINDOW_INPUT_KINDS =
      Set.of(
          "game_capture",
          "window_capture",
          "xcomposite_input",
          "pipewire-window-capture-source");

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;

  ObsGameCaptureFitter(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
  }

  static List<Integer> gameWindowSceneItemIds(JsonObject sceneItemList) {
    JsonObject responseData =
        ObsProtocolHandler.objectOrNull(sceneItemList, ObsProtocolHandler.KEY_RESPONSE_DATA);
    if (responseData == null
        || !responseData.has(FIELD_SCENE_ITEMS)
        || !responseData.get(FIELD_SCENE_ITEMS).isJsonArray()) {
      return List.of();
    }

    return responseData.getAsJsonArray(FIELD_SCENE_ITEMS).asList().stream()
        .filter(JsonElement::isJsonObject)
        .map(JsonElement::getAsJsonObject)
        .filter(
            sceneItem ->
                GAME_WINDOW_INPUT_KINDS.contains(
                    ObsProtocolHandler.stringOrEmpty(sceneItem, FIELD_INPUT_KIND)))
        .map(sceneItem -> ObsProtocolHandler.numberOrZero(sceneItem, FIELD_SCENE_ITEM_ID).intValue())
        .toList();
  }

  static JsonObject fillingTransform(int canvasWidth, int canvasHeight) {
    JsonObject transform = new JsonObject();
    transform.addProperty("positionX", 0);
    transform.addProperty("positionY", 0);
    transform.addProperty("rotation", 0);
    transform.addProperty("alignment", ALIGNMENT_TOP_LEFT);
    transform.addProperty("boundsType", BOUNDS_SCALE_INNER);
    transform.addProperty("boundsAlignment", ALIGNMENT_CENTER);
    transform.addProperty("boundsWidth", canvasWidth);
    transform.addProperty("boundsHeight", canvasHeight);

    return transform;
  }

  private static String programSceneName(JsonObject currentProgramScene) {
    String sceneName =
        ObsProtocolHandler.responseString(currentProgramScene, FIELD_CURRENT_PROGRAM_SCENE_NAME);

    return sceneName == null ? "" : sceneName;
  }

  CompletableFuture<Void> fitToCanvas(int canvasWidth, int canvasHeight) {
    return this.sender
        .request(REQUEST_GET_CURRENT_PROGRAM_SCENE, new JsonObject())
        .thenApply(ObsGameCaptureFitter::programSceneName)
        .thenCompose(sceneName -> this.fitSceneToCanvas(sceneName, canvasWidth, canvasHeight))
        .handle(
            (fitted, throwable) -> {
              if (throwable != null) {
                log.warn(
                    "OBS did not fit the game capture to the {}x{} canvas.",
                    canvasWidth,
                    canvasHeight,
                    throwable);
              }

              return null;
            });
  }

  private CompletableFuture<Void> fitSceneToCanvas(
      String sceneName, int canvasWidth, int canvasHeight) {
    if (sceneName.isEmpty()) {
      return CompletableFuture.completedFuture(null);
    }

    JsonObject sceneItemListRequest = new JsonObject();
    sceneItemListRequest.addProperty(FIELD_SCENE_NAME, sceneName);

    return this.sender
        .request(REQUEST_GET_SCENE_ITEM_LIST, sceneItemListRequest)
        .thenCompose(
            sceneItemList -> {
              List<Integer> sceneItemIds = gameWindowSceneItemIds(sceneItemList);
              if (sceneItemIds.isEmpty()) {
                log.warn(
                    "OBS scene {} holds no Game Capture or Window Capture to fit to the canvas.",
                    sceneName);
              }

              CompletableFuture<Void> fitted = CompletableFuture.completedFuture(null);
              for (int sceneItemId : sceneItemIds) {
                fitted =
                    fitted.thenCompose(
                        previousFitted ->
                            this.fitSceneItem(sceneName, sceneItemId, canvasWidth, canvasHeight));
              }

              return fitted;
            });
  }

  private CompletableFuture<Void> fitSceneItem(
      String sceneName, int sceneItemId, int canvasWidth, int canvasHeight) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_SCENE_NAME, sceneName);
    request.addProperty(FIELD_SCENE_ITEM_ID, sceneItemId);
    request.add(FIELD_SCENE_ITEM_TRANSFORM, fillingTransform(canvasWidth, canvasHeight));

    return this.sender
        .request(REQUEST_SET_SCENE_ITEM_TRANSFORM, request)
        .thenApply(
            response -> {
              log.info(
                  "OBS fitted scene item {} of scene {} to the {}x{} canvas.",
                  sceneItemId,
                  sceneName,
                  canvasWidth,
                  canvasHeight);

              return null;
            });
  }
}
