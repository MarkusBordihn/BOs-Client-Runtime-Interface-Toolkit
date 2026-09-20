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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.obs.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.obs.ObsRequestSender;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsWebSocketProviderTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);

  private final FakeSender sender = new FakeSender();

  @Test
  @DisplayName("A disconnected OBS is listed as unavailable with its own detail")
  void disconnectedObsIsUnavailable() {
    this.sender.state = ObsConnectionState.REFUSED;
    this.sender.detail = "OBS rejected the password: bad auth";
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "Scene", "Marker");

    RecordingStatus status = provider.start(DESCRIPTOR);

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertEquals(this.sender.detail, status.detail());
    Assertions.assertEquals(List.of(), this.sender.requestTypes);
  }

  @Test
  @DisplayName("Starting switches the scene before it starts the recording")
  void startingSwitchesTheSceneFirst() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "Scene", "Marker");

    RecordingStatus status = provider.start(DESCRIPTOR);

    Assertions.assertEquals(RecordingState.ACTIVE, status.state());
    Assertions.assertEquals(DESCRIPTOR.runId(), status.detail());
    Assertions.assertEquals(
        List.of("SetCurrentProgramScene", "StartRecord"), this.sender.requestTypes);
    Assertions.assertEquals("Scene", this.sender.requests.get(0).get("sceneName").getAsString());
  }

  @Test
  @DisplayName("Without a scene name only the recording is started")
  void withoutASceneOnlyTheRecordingStarts() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");

    provider.start(DESCRIPTOR);

    Assertions.assertEquals(List.of("StartRecord"), this.sender.requestTypes);
  }

  @Test
  @DisplayName("A marker writes the label into the configured text source")
  void markerWritesTheLabelIntoTheTextSource() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");
    provider.start(DESCRIPTOR);

    RecordingStatus status = provider.marker("before the click");

    Assertions.assertEquals(1, status.markers());
    Assertions.assertEquals(List.of("StartRecord", "SetInputSettings"), this.sender.requestTypes);

    JsonObject request = this.sender.requests.get(1);
    Assertions.assertEquals("Marker", request.get("inputName").getAsString());
    Assertions.assertEquals(
        "before the click", request.getAsJsonObject("inputSettings").get("text").getAsString());
  }

  @Test
  @DisplayName("A marker without a started run reaches nothing")
  void markerWithoutAStartedRunReachesNothing() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");

    Assertions.assertEquals(RecordingState.IDLE, provider.marker("first").state());
    Assertions.assertEquals(List.of(), this.sender.requestTypes);
  }

  @Test
  @DisplayName("Stopping stops the recording once")
  void stoppingStopsTheRecordingOnce() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");
    provider.start(DESCRIPTOR);

    Assertions.assertEquals(RecordingState.IDLE, provider.stop().state());
    Assertions.assertEquals(RecordingState.IDLE, provider.stop().state());
    Assertions.assertEquals(List.of("StartRecord", "StopRecord"), this.sender.requestTypes);
  }

  @Test
  @DisplayName("A refused request is logged and never leaves the provider")
  void refusedRequestNeverLeavesTheProvider() {
    this.sender.state = ObsConnectionState.READY;
    this.sender.failRequests = true;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");

    Assertions.assertEquals(RecordingState.ACTIVE, provider.start(DESCRIPTOR).state());
    Assertions.assertEquals(RecordingState.ACTIVE, provider.marker("first").state());
    Assertions.assertEquals(RecordingState.IDLE, provider.stop().state());
  }

  @Test
  @DisplayName("A sender that throws is caught so the registry keeps the provider")
  void throwingSenderIsCaught() {
    this.sender.state = ObsConnectionState.READY;
    this.sender.throwOnRequest = true;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");

    Assertions.assertEquals(RecordingState.ACTIVE, provider.start(DESCRIPTOR).state());
  }

  @Test
  @DisplayName("Closing the provider closes the connection")
  void closingTheProviderClosesTheConnection() {
    this.sender.state = ObsConnectionState.READY;
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker");
    provider.start(DESCRIPTOR);

    provider.close();

    Assertions.assertTrue(this.sender.closed);
  }

  private static final class FakeSender implements ObsRequestSender {

    private final List<String> requestTypes = new ArrayList<>();
    private final List<JsonObject> requests = new ArrayList<>();

    private ObsConnectionState state = ObsConnectionState.DISCONNECTED;
    private String detail = "";
    private boolean failRequests;
    private boolean throwOnRequest;
    private boolean closed;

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
      if (this.throwOnRequest) {
        throw new IllegalStateException("The OBS socket is gone.");
      }
      this.requestTypes.add(requestType);
      this.requests.add(requestData);
      if (this.failRequests) {
        return CompletableFuture.failedFuture(new IllegalStateException("OBS refused."));
      }

      return CompletableFuture.completedFuture(new JsonObject());
    }

    @Override
    public void close() {
      this.closed = true;
    }
  }
}
