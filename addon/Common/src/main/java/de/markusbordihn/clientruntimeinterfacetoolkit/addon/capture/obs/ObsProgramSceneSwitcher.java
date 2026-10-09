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

final class ObsProgramSceneSwitcher {

  static final String REQUEST_GET_CURRENT_PROGRAM_SCENE = "GetCurrentProgramScene";
  static final String REQUEST_SET_CURRENT_PROGRAM_SCENE = "SetCurrentProgramScene";
  static final String FIELD_SCENE_NAME = "sceneName";
  static final String FIELD_CURRENT_PROGRAM_SCENE_NAME = "currentProgramSceneName";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsRequestSender sender;
  private final AtomicReference<String> sceneToRestore = new AtomicReference<>();

  ObsProgramSceneSwitcher(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
  }

  static JsonObject sceneRequest(String sceneName) {
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_SCENE_NAME, sceneName);

    return request;
  }

  boolean hasSceneToRestore() {
    return this.sceneToRestore.get() != null;
  }

  CompletableFuture<Void> switchTo(String sceneName) {
    return this.sender
        .request(REQUEST_GET_CURRENT_PROGRAM_SCENE, new JsonObject())
        .thenCompose(
            currentProgramScene -> {
              String currentSceneName =
                  ObsProtocolHandler.responseString(
                      currentProgramScene, FIELD_CURRENT_PROGRAM_SCENE_NAME);
              if (sceneName.equals(currentSceneName)) {
                return CompletableFuture.completedFuture(null);
              }

              if (currentSceneName != null) {
                this.sceneToRestore.set(currentSceneName);
              }
              return this.sender.request(
                  REQUEST_SET_CURRENT_PROGRAM_SCENE, sceneRequest(sceneName));
            })
        .thenApply(switched -> null);
  }

  CompletableFuture<Void> restore() {
    String previousSceneName = this.sceneToRestore.getAndSet(null);
    if (previousSceneName == null) {
      return CompletableFuture.completedFuture(null);
    }

    return this.sender
        .request(REQUEST_SET_CURRENT_PROGRAM_SCENE, sceneRequest(previousSceneName))
        .handle(
            (response, throwable) -> {
              if (throwable != null) {
                log.warn("OBS did not switch back to scene {}.", previousSceneName, throwable);
              }

              return null;
            });
  }
}
