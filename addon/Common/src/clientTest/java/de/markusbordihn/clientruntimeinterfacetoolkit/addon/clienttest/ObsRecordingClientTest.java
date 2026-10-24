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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineCancelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RecordingApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingMarkerResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStartResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStopResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ObsRecordingClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(CaptureProvidersClientTest::sharedConfiguration);

  private static final String OBS_REACHABLE = "reachable";
  private static final String PARAMETER_PROVIDER = "provider";
  private static final String PARAMETER_LABEL = "label";
  private static final String MARKER_LABEL = "obs marker";
  private static final long CONNECT_TIMEOUT_MILLIS = 20_000L;
  private static final long FILE_FINALIZE_TIMEOUT_MILLIS = 5_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RECORDING_DURATION_MILLIS = 3_000L;
  private static final long MINIMUM_RECORDING_BYTES = 32 * 1024L;
  private static final long TIMELINE_PATH_TICKS = 60;
  private static final String PARAMETER_PRESET = "preset";
  private static final int FULL_VOLUME_PERCENT = 100;
  private static final long SOUND_INTERVAL_MILLIS = 800L;
  private static final String PASSING_SOUND = "minecraft:block.note_block.pling master @s";
  private static final List<String> SOUND_POSITIONS_LEFT_TO_RIGHT =
      List.of("^6 ^ ^1", "^3 ^ ^1", "^ ^ ^1", "^-3 ^ ^1", "^-6 ^ ^1");

  private static boolean isObsReachable() {
    return OBS_REACHABLE.equals(System.getProperty(CaptureProvidersClientTest.OBS_PROPERTY));
  }

  private static long finalizedSizeOf(Path recording) throws IOException, InterruptedException {
    long deadline = System.currentTimeMillis() + FILE_FINALIZE_TIMEOUT_MILLIS;
    long size = Files.size(recording);
    while (size < MINIMUM_RECORDING_BYTES && System.currentTimeMillis() < deadline) {
      Thread.sleep(POLL_INTERVAL_MILLIS);
      size = Files.size(recording);
    }

    return size;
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
  void stopTheRecording() {
    if (!isObsReachable()) {
      return;
    }

    if (ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      CLIENT.run(TimelineCancelCommandHandler.COMMAND);
    }
    CLIENT.recording().stop();
    CLIENT
        .recording()
        .select(Parameters.of(PARAMETER_PROVIDER, ScreenshotOnlyProvider.PROVIDER_ID));
  }

  @Test
  @DisplayName("OBS confirms the start, takes a marker and writes a file with frames on the stop")
  void obsRecordsARun() throws IOException, InterruptedException {
    RecordingStartResult started =
        CLIENT
            .recording()
            .start(Parameters.of(PARAMETER_PROVIDER, ObsWebSocketProvider.PROVIDER_ID));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());

    RecordingMarkerResult marked =
        CLIENT.recording().marker(Parameters.of(PARAMETER_LABEL, MARKER_LABEL));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), marked.state(), marked.toString());
    Assertions.assertTrue(marked.timecode().isPresent(), marked.toString());
    Thread.sleep(RECORDING_DURATION_MILLIS);

    RecordingStopResult stopped = CLIENT.recording().stop();
    Assertions.assertEquals(RecordingState.IDLE.wireName(), stopped.state(), stopped.toString());
    Path recording =
        Path.of(
            stopped
                .outputPath()
                .orElseThrow(
                    () -> new AssertionError("OBS reported no file for the stopped recording.")));
    long recordingSize = finalizedSizeOf(recording);
    Assertions.assertTrue(
        recordingSize >= MINIMUM_RECORDING_BYTES,
        "OBS wrote only " + recordingSize + " bytes to " + recording + ".");
  }

  @Test
  @DisplayName("A timeline starts OBS, marks tick 0, flies the camera and stops the recording")
  void timelineRecordsACameraPath() throws IOException, InterruptedException {
    TimelineClientTest.assumeInputScenario(CLIENT);

    CLIENT.run(
        TimelineStartCommandHandler.COMMAND,
        TimelineClientTest.tracks(
            TimelineClientTest.track(
                "take",
                TimelineClientTest.command(
                        RecordingApi.COMMAND_START,
                        Parameters.of(PARAMETER_PROVIDER, ObsWebSocketProvider.PROVIDER_ID))
                    .with("keepResult", true),
                TimelineClientTest.command(
                        RecordingApi.COMMAND_MARKER, Parameters.of(PARAMETER_LABEL, MARKER_LABEL))
                    .with("keepResult", true),
                TimelineClientTest.command(
                    CameraPlayCommandHandler.COMMAND,
                    TimelineClientTest.pathAbove(
                        TimelineClientTest.standing(CLIENT), TIMELINE_PATH_TICKS)),
                TimelineClientTest.waitTicks(TIMELINE_PATH_TICKS),
                TimelineClientTest.command(RecordingApi.COMMAND_STOP).with("keepResult", true))));
    JsonValue completed = TimelineClientTest.awaitTimelineState(CLIENT, "completed");
    List<JsonValue> results = completed.list("tracks").get(0).list("entryResults");

    RecordingStartResult started = RecordingStartResult.from(results.get(0));
    RecordingMarkerResult marked = RecordingMarkerResult.from(results.get(1));
    RecordingStopResult stopped = RecordingStopResult.from(results.get(4));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());
    Assertions.assertTrue(marked.timecode().isPresent(), marked.toString());
    Assertions.assertEquals(RecordingState.IDLE.wireName(), stopped.state(), stopped.toString());
    Path recording =
        Path.of(
            stopped
                .outputPath()
                .orElseThrow(
                    () -> new AssertionError("OBS reported no file for the timeline recording.")));
    long recordingSize = finalizedSizeOf(recording);
    Assertions.assertTrue(
        recordingSize >= MINIMUM_RECORDING_BYTES,
        "OBS wrote only " + recordingSize + " bytes to " + recording + ".");
  }

  @ParameterizedTest
  @EnumSource(names = {"TEST", "FULL_HD", "QUAD_HD", "ULTRA_HD"})
  @DisplayName("Every preset records its OBS profile with a sound passing from left to right")
  void presetRecordsWithStereoSound(RecordingPreset preset)
      throws IOException, InterruptedException {
    TimelineClientTest.assumeInputScenario(CLIENT);
    CLIENT.renderSettings(
        Parameters.of().with(RenderSettingKey.SOUND_VOLUME.wireName(), FULL_VOLUME_PERCENT));

    RecordingStartResult started;
    try {
      started =
          CLIENT
              .recording()
              .start(
                  Parameters.of(PARAMETER_PROVIDER, ObsWebSocketProvider.PROVIDER_ID)
                      .with(PARAMETER_PRESET, preset.wireName()));
    } catch (CommandFailedException e) {
      Assumptions.assumeFalse(e.hasErrorCode(ApiErrorCode.INVALID_PARAMS), e.getMessage());
      throw e;
    }
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());
    Thread.sleep(SOUND_INTERVAL_MILLIS);
    for (String localPosition : SOUND_POSITIONS_LEFT_TO_RIGHT) {
      CommandRunResult played =
          CLIENT
              .command()
              .run(Parameters.of("command", "playsound " + PASSING_SOUND + " " + localPosition));
      Assertions.assertTrue(played.sent(), played.toString());
      Thread.sleep(SOUND_INTERVAL_MILLIS);
    }

    RecordingStopResult stopped = CLIENT.recording().stop();
    Assertions.assertEquals(RecordingState.IDLE.wireName(), stopped.state(), stopped.toString());
    Path recording =
        Path.of(
            stopped
                .outputPath()
                .orElseThrow(
                    () -> new AssertionError("OBS reported no file for preset " + preset + ".")));
    long recordingSize = finalizedSizeOf(recording);
    Assertions.assertTrue(
        recordingSize >= MINIMUM_RECORDING_BYTES,
        "OBS wrote only " + recordingSize + " bytes to " + recording + ".");
  }

  private RecordingStatus obsStatus() {
    return CaptureProvidersClientTest.statusOf(CLIENT, ObsWebSocketProvider.PROVIDER_ID)
        .orElseThrow();
  }
}
