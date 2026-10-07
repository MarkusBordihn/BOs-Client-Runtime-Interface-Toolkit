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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOutputState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsRecordStateChange;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public final class FakeObsRequestSender implements ObsRequestSender {

  private final List<String> requestTypes = new ArrayList<>();
  private final List<JsonObject> requests = new ArrayList<>();
  private final Map<String, CompletableFuture<JsonObject>> responses = new HashMap<>();

  private ObsConnectionState state = ObsConnectionState.DISCONNECTED;
  private String detail = "";
  private boolean confirmStart;
  private boolean closed;
  private Consumer<ObsRecordStateChange> listener = change -> {};

  public static JsonObject response(String key, String value) {
    JsonObject responseData = new JsonObject();
    responseData.addProperty(key, value);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  public static JsonObject sceneItemList(String... inputKinds) {
    JsonArray sceneItems = new JsonArray();
    for (int i = 0; i < inputKinds.length; i++) {
      JsonObject sceneItem = new JsonObject();
      sceneItem.addProperty("sceneItemId", i + 1);
      sceneItem.addProperty("inputKind", inputKinds[i]);
      sceneItems.add(sceneItem);
    }
    JsonObject responseData = new JsonObject();
    responseData.add("sceneItems", sceneItems);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  public static JsonObject statsResponse(long renderSkippedFrames, long outputSkippedFrames) {
    JsonObject responseData = new JsonObject();
    responseData.addProperty("activeFps", 60.0);
    responseData.addProperty("averageFrameRenderTime", 1.5);
    responseData.addProperty("renderSkippedFrames", renderSkippedFrames);
    responseData.addProperty("renderTotalFrames", 1000);
    responseData.addProperty("outputSkippedFrames", outputSkippedFrames);
    responseData.addProperty("outputTotalFrames", 900);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  public FakeObsRequestSender ready() {
    this.state = ObsConnectionState.READY;
    return this;
  }

  public FakeObsRequestSender confirmingStart() {
    this.confirmStart = true;
    return this;
  }

  public void state(ObsConnectionState state, String detail) {
    this.state = state;
    this.detail = detail;
  }

  public void respond(String requestType, JsonObject response) {
    this.responses.put(requestType, CompletableFuture.completedFuture(response));
  }

  public void respond(String requestType, CompletableFuture<JsonObject> response) {
    this.responses.put(requestType, response);
  }

  public void fail(String requestType, String message) {
    this.responses.put(
        requestType, CompletableFuture.failedFuture(new IllegalStateException(message)));
  }

  public List<String> requestTypes() {
    return this.requestTypes;
  }

  public JsonObject request(int index) {
    return this.requests.get(index);
  }

  public boolean closed() {
    return this.closed;
  }

  public void emit(ObsOutputState outputState) {
    this.listener.accept(new ObsRecordStateChange(outputState, null));
  }

  @Override
  public ObsConnectionState state() {
    return this.state;
  }

  @Override
  public String detail() {
    return this.detail;
  }

  @Override
  public CompletableFuture<JsonObject> request(String requestType, JsonObject requestData) {
    this.requestTypes.add(requestType);
    this.requests.add(requestData);
    if (this.confirmStart && requestType.equals("StartRecord")) {
      this.emit(ObsOutputState.STARTED);
    }

    return this.responses.getOrDefault(
        requestType, CompletableFuture.completedFuture(new JsonObject()));
  }

  @Override
  public void onRecordStateChanged(Consumer<ObsRecordStateChange> listener) {
    this.listener = listener;
  }

  @Override
  public void close() {
    this.closed = true;
  }
}
