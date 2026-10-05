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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ObsRecordingClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final String OBS_REACHABLE = "reachable";
  private static final String PARAMETER_PROVIDER = "provider";
  private static final String PARAMETER_NAME = "name";
  private static final String PARAMETER_STATUS = "status";
  private static final String PARAMETER_LABEL = "label";
  private static final String RUN_NAME = "obs recording";
  private static final String MARKER_LABEL = "obs marker";
  private static final long CONNECT_TIMEOUT_MILLIS = 20_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;

  private static boolean isObsReachable() {
    return OBS_REACHABLE.equals(System.getProperty(CaptureProvidersClientTest.OBS_PROPERTY));
  }

  @BeforeEach
  void waitForObs() throws InterruptedException {
    Assumptions.assumeTrue(isObsReachable(), "Only clientObsTest runs against a real OBS.");

    RecordingStatus status = this.obsStatus();
    long deadline = System.currentTimeMillis() + CONNECT_TIMEOUT_MILLIS;
    while (RecordingState.UNAVAILABLE.wireName().equals(status.state())
        && System.currentTimeMillis() < deadline) {
      Thread.sleep(POLL_INTERVAL_MILLIS);
      status = this.obsStatus();
    }

    Assertions.assertEquals(RecordingState.IDLE.wireName(), status.state(), status.toString());
  }

  @AfterEach
  void stopTheRecordingAndEndTheRun() {
    if (!isObsReachable()) {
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
  @DisplayName("OBS confirms the start, takes a marker and reports its file on the stop")
  void obsRecordsARun() {
    CLIENT.api().run().begin(Parameters.of(PARAMETER_NAME, RUN_NAME));

    RecordingStartResult started =
        CLIENT
            .recording()
            .start(Parameters.of(PARAMETER_PROVIDER, ObsWebSocketProvider.PROVIDER_ID));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());

    RecordingMarkerResult marked =
        CLIENT.recording().marker(Parameters.of(PARAMETER_LABEL, MARKER_LABEL));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), marked.state(), marked.toString());
    Assertions.assertTrue(marked.timecode().isPresent(), marked.toString());

    RecordingStopResult stopped = CLIENT.recording().stop();
    Assertions.assertEquals(RecordingState.IDLE.wireName(), stopped.state(), stopped.toString());
    Assertions.assertTrue(
        stopped.outputPath().isPresent(), "OBS reported no file for the stopped recording.");
  }

  private RecordingStatus obsStatus() {
    return CaptureProvidersClientTest.statusOf(CLIENT, ObsWebSocketProvider.PROVIDER_ID)
        .orElseThrow();
  }
}
