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
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ObsSceneCollectionSwitcher {

  static final String REQUEST_GET_SCENE_COLLECTION_LIST = "GetSceneCollectionList";
  static final String REQUEST_SET_CURRENT_SCENE_COLLECTION = "SetCurrentSceneCollection";
  static final String REQUEST_CREATE_SCENE_COLLECTION = "CreateSceneCollection";
  static final String FIELD_SCENE_COLLECTION_NAME = "sceneCollectionName";
  static final String FIELD_SCENE_COLLECTIONS = "sceneCollections";
  static final String FIELD_CURRENT_SCENE_COLLECTION_NAME = "currentSceneCollectionName";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;
  private final AtomicReference<String> sceneCollectionToRestore = new AtomicReference<>();

  ObsSceneCollectionSwitcher(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
  }

  private static JsonObject sceneCollectionRequest(String sceneCollectionName) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_SCENE_COLLECTION_NAME, sceneCollectionName);

    return request;
  }

  boolean hasSceneCollectionToRestore() {
    return this.sceneCollectionToRestore.get() != null;
  }

  CompletableFuture<Void> switchTo(String sceneCollectionName) {
    return this.sender
        .request(REQUEST_GET_SCENE_COLLECTION_LIST, new JsonObject())
        .thenCompose(
            sceneCollectionList -> this.switchFrom(sceneCollectionList, sceneCollectionName))
        .thenApply(switched -> null);
  }

  CompletableFuture<Void> restore() {
    String previousSceneCollectionName = this.sceneCollectionToRestore.getAndSet(null);
    if (previousSceneCollectionName == null) {
      return CompletableFuture.completedFuture(null);
    }

    return this.sender
        .request(
            REQUEST_SET_CURRENT_SCENE_COLLECTION,
            sceneCollectionRequest(previousSceneCollectionName))
        .handle(
            (response, throwable) -> {
              if (throwable != null) {
                log.warn(
                    "OBS did not switch back to scene collection {}.",
                    previousSceneCollectionName,
                    throwable);
                return null;
              }

              log.info("OBS switched back to scene collection {}.", previousSceneCollectionName);
              return null;
            });
  }

  private CompletableFuture<JsonObject> switchFrom(
      JsonObject sceneCollectionList, String sceneCollectionName) {
    String currentSceneCollectionName =
        ObsProtocolHandler.stringOrEmpty(
            ObsProtocolHandler.objectOrNull(
                sceneCollectionList, ObsProtocolHandler.KEY_RESPONSE_DATA),
            FIELD_CURRENT_SCENE_COLLECTION_NAME);
    if (sceneCollectionName.equals(currentSceneCollectionName)) {
      return CompletableFuture.completedFuture(null);
    }

    if (!currentSceneCollectionName.isEmpty()) {
      this.sceneCollectionToRestore.set(currentSceneCollectionName);
    }
    log.info(
        "OBS switches from scene collection {} to {}.",
        currentSceneCollectionName,
        sceneCollectionName);
    if (ObsProtocolHandler.responseStrings(sceneCollectionList, FIELD_SCENE_COLLECTIONS)
        .contains(sceneCollectionName)) {
      return this.sender.request(
          REQUEST_SET_CURRENT_SCENE_COLLECTION, sceneCollectionRequest(sceneCollectionName));
    }

    return this.sender.request(
        REQUEST_CREATE_SCENE_COLLECTION, sceneCollectionRequest(sceneCollectionName));
  }
}
