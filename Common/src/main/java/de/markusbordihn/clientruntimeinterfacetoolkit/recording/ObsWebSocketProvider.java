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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.obs.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.obs.ObsEndpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.obs.ObsConnection;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.obs.ObsPasswordFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.obs.ObsRequestSender;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsWebSocketProvider implements RecordingProvider {

  public static final String PROVIDER_ID = "obs";

  static final String REQUEST_START_RECORD = "StartRecord";
  static final String REQUEST_STOP_RECORD = "StopRecord";
  static final String REQUEST_SET_SCENE = "SetCurrentProgramScene";
  static final String REQUEST_SET_INPUT_SETTINGS = "SetInputSettings";
  static final String FIELD_SCENE_NAME = "sceneName";
  static final String FIELD_INPUT_NAME = "inputName";
  static final String FIELD_INPUT_SETTINGS = "inputSettings";
  static final String FIELD_OVERLAY = "overlay";
  static final String FIELD_TEXT = "text";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String NOT_CONNECTED =
      "OBS is not connected, start OBS with its WebSocket server enabled.";

  private final ObsRequestSender sender;
  private final String sceneName;
  private final String markerTextSource;
  private final AtomicInteger markerCounter = new AtomicInteger();

  private volatile RunDescriptor descriptor;

  public ObsWebSocketProvider(ObsRequestSender sender, String sceneName, String markerTextSource) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.sceneName = sceneName == null ? "" : sceneName;
    this.markerTextSource = markerTextSource == null ? "" : markerTextSource;
  }

  public static ObsWebSocketProvider createIfConfigured(ToolkitConfig config) {
    ObsEndpoint endpoint = ObsEndpoint.parse(config.obsWebSocketUrl());
    if (endpoint == null) {
      return null;
    }

    ObsConnection connection =
        new ObsConnection(
            endpoint,
            ObsPasswordFile.read(
                ConfigLoader.configDirectory(), config.obsWebSocketPasswordFile()));
    connection.start();

    return new ObsWebSocketProvider(connection, config.obsScene(), config.obsMarkerTextSource());
  }

  @Override
  public String id() {
    return PROVIDER_ID;
  }

  @Override
  public RecordingStatus status() {
    ObsConnectionState connectionState = this.sender.state();
    if (connectionState != ObsConnectionState.READY) {
      return RecordingStatus.unavailable(PROVIDER_ID, this.unavailableDetail(connectionState));
    }

    RunDescriptor active = this.descriptor;
    if (active == null) {
      return RecordingStatus.idle(PROVIDER_ID);
    }

    return new RecordingStatus(
        PROVIDER_ID, RecordingState.ACTIVE, this.markerCounter.get(), active.runId());
  }

  @Override
  public RecordingStatus start(RunDescriptor runDescriptor) {
    RecordingStatus status = this.status();
    if (status.state() == RecordingState.UNAVAILABLE) {
      return status;
    }
    this.markerCounter.set(0);
    this.descriptor = runDescriptor;
    if (!this.sceneName.isEmpty()) {
      JsonObject scene = new JsonObject();
      scene.addProperty(FIELD_SCENE_NAME, this.sceneName);
      this.send(REQUEST_SET_SCENE, scene);
    }
    this.send(REQUEST_START_RECORD, new JsonObject());

    return this.status();
  }

  @Override
  public RecordingStatus marker(String label) {
    if (this.descriptor == null || this.markerTextSource.isEmpty()) {
      return this.status();
    }
    this.markerCounter.incrementAndGet();

    JsonObject text = new JsonObject();
    text.addProperty(FIELD_TEXT, label == null ? "" : label);
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_INPUT_NAME, this.markerTextSource);
    request.add(FIELD_INPUT_SETTINGS, text);
    request.addProperty(FIELD_OVERLAY, true);
    this.send(REQUEST_SET_INPUT_SETTINGS, request);

    return this.status();
  }

  @Override
  public RecordingStatus stop() {
    if (this.descriptor == null) {
      return this.status();
    }
    this.descriptor = null;
    this.send(REQUEST_STOP_RECORD, new JsonObject());

    return this.status();
  }

  @Override
  public void close() {
    this.descriptor = null;
    this.sender.close();
  }

  private String unavailableDetail(ObsConnectionState connectionState) {
    String detail = this.sender.detail();
    if (detail != null && !detail.isEmpty()) {
      return detail;
    }

    if (connectionState == ObsConnectionState.DISCONNECTED) {
      return NOT_CONNECTED;
    }

    return "OBS is " + connectionState.wireName() + ".";
  }

  private void send(String requestType, JsonObject requestData) {
    try {
      this.sender
          .request(requestType, requestData)
          .exceptionally(
              throwable -> {
                log.warn("OBS did not answer {}.", requestType, throwable);

                return null;
              });
    } catch (RuntimeException e) {
      log.warn("OBS could not be reached for {}.", requestType, e);
    }
  }
}
