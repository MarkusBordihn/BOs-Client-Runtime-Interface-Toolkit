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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingMarkerResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStartResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStopResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ObsRecordingClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String ENABLING_ENVIRONMENT_VARIABLE = "TOOLKIT_OBS_TEST";
  private static final String ENABLED = "1";

  private static final String PARAMETER_PROVIDER = "provider";
  private static final String PARAMETER_LABEL = "label";
  private static final String PARAMETER_NAME = "name";
  private static final String PARAMETER_STATUS = "status";

  private static final String RUN_NAME = "obs recording";
  private static final String MARKER_LABEL = "checkpoint";

  private static RecordingStatus obsProvider() {
    return CLIENT.recording().providers().providers().stream()
        .filter(status -> ObsWebSocketProvider.PROVIDER_ID.equals(status.provider()))
        .findFirst()
        .orElse(null);
  }

  private static RecordingStartResult startRecordingWithObs() {
    assumeObsIsRecordingReady();
    CLIENT.api().run().begin(Parameters.of(PARAMETER_NAME, RUN_NAME));

    return CLIENT
        .recording()
        .start(Parameters.of(PARAMETER_PROVIDER, ObsWebSocketProvider.PROVIDER_ID));
  }

  private static void assumeObsIsRecordingReady() {
    Assumptions.assumeTrue(
        ENABLED.equals(System.getenv(ENABLING_ENVIRONMENT_VARIABLE)),
        "The OBS recording test is not enabled, set "
            + ENABLING_ENVIRONMENT_VARIABLE
            + "="
            + ENABLED
            + " to run it against a running OBS.");

    RecordingStatus status = obsProvider();
    Assumptions.assumeTrue(
        status != null, "The client offers no OBS provider, set obs_websocket_url to enable it.");
    Assumptions.assumeTrue(
        !RecordingState.UNAVAILABLE.wireName().equals(status.state()),
        "OBS WebSocket is not reachable: " + status.detail().orElse(""));
  }

  @AfterEach
  void endEveryRecordingAndRun() {
    if (!ENABLED.equals(System.getenv(ENABLING_ENVIRONMENT_VARIABLE))) {
      return;
    }

    CLIENT.recording().stop();

    try {
      CLIENT.api().run().end(Parameters.of(PARAMETER_STATUS, RunStatus.PASS.name()));
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }

    CLIENT
        .recording()
        .select(Parameters.of(PARAMETER_PROVIDER, ScreenshotOnlyProvider.PROVIDER_ID));
  }

  @Test
  @DisplayName("OBS records the active run and reports itself as the recording provider")
  void obsRecordsTheActiveRun() {
    RecordingStartResult started = startRecordingWithObs();

    Assertions.assertEquals(ObsWebSocketProvider.PROVIDER_ID, started.provider());
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());
    Assertions.assertEquals(Optional.of(started.runId()), started.detail(), started.toString());
    Assertions.assertEquals(
        RecordingState.ACTIVE.wireName(), obsProvider().state(), started.toString());
  }

  @Test
  @DisplayName("A marker reaches OBS while the recording runs")
  void markerReachesObsDuringTheRecording() {
    startRecordingWithObs();

    RecordingMarkerResult marked =
        CLIENT.recording().marker(Parameters.of(PARAMETER_LABEL, MARKER_LABEL));

    Assertions.assertEquals(ObsWebSocketProvider.PROVIDER_ID, marked.provider());
    Assertions.assertEquals(MARKER_LABEL, marked.label());
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), marked.state(), marked.toString());
  }

  @Test
  @DisplayName("Stopping the recording keeps the OBS connection open for the next run")
  void stoppingKeepsTheConnectionOpen() {
    startRecordingWithObs();

    RecordingStopResult stopped = CLIENT.recording().stop();

    Assertions.assertEquals(RecordingState.IDLE.wireName(), stopped.state(), stopped.toString());
    Assertions.assertEquals(
        RecordingState.IDLE.wireName(), obsProvider().state(), stopped.toString());
  }
}
