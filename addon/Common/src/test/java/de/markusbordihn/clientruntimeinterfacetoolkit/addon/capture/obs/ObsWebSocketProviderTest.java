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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOutputState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsWebSocketProviderTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);
  private static final int REQUEST_TIMEOUT_MILLIS = 5000;

  private final FakeObsRequestSender sender = new FakeObsRequestSender();
  private final List<Note> notes = new ArrayList<>();

  private static String failureMessage(CompletableFuture<RecordingStatus> future) {
    CompletionException exception =
        Assertions.assertThrows(CompletionException.class, future::join);

    return exception.getCause().getMessage();
  }

  private ObsWebSocketProvider provider(String sceneName) {
    return new ObsWebSocketProvider(
        this.sender,
        sceneName,
        "Marker",
        REQUEST_TIMEOUT_MILLIS,
        (run, name, data) -> this.notes.add(new Note(run, name, data)));
  }

  private ObsWebSocketProvider startedProvider() {
    this.sender.ready().confirmingStart();
    ObsWebSocketProvider provider = this.provider("");
    provider.start(DESCRIPTOR).join();

    return provider;
  }

  @Test
  @DisplayName("A disconnected OBS is listed as unavailable with its own detail")
  void disconnectedObsIsUnavailable() {
    this.sender.state(ObsConnectionState.REFUSED, "OBS rejected the password: bad auth");

    RecordingStatus status = this.provider("Scene").start(DESCRIPTOR).join();

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertEquals("OBS rejected the password: bad auth", status.detail());
    Assertions.assertEquals(List.of(), this.sender.requestTypes());
  }

  @Test
  @DisplayName("Starting switches the scene first and answers only after OBS reports started")
  void startingAnswersAfterTheStartedEvent() {
    this.sender.ready();
    ObsWebSocketProvider provider = this.provider("Scene");

    CompletableFuture<RecordingStatus> started = provider.start(DESCRIPTOR);

    Assertions.assertFalse(started.isDone());
    Assertions.assertEquals(
        List.of("GetStats", "SetCurrentProgramScene", "StartRecord"), this.sender.requestTypes());
    Assertions.assertEquals("Scene", this.sender.request(1).get("sceneName").getAsString());

    this.sender.emit(ObsOutputState.STARTED);

    Assertions.assertEquals(RecordingState.ACTIVE, started.join().state());
    Assertions.assertEquals(DESCRIPTOR.runId(), started.join().detail());
  }

  @Test
  @DisplayName("A started event that arrives before the StartRecord response still counts")
  void startedEventBeforeTheResponseCounts() {
    this.sender.ready();
    CompletableFuture<JsonObject> startResponse = new CompletableFuture<>();
    this.sender.respond("StartRecord", startResponse);
    ObsWebSocketProvider provider = this.provider("");

    CompletableFuture<RecordingStatus> started = provider.start(DESCRIPTOR);
    this.sender.emit(ObsOutputState.STARTED);

    Assertions.assertFalse(started.isDone());

    startResponse.complete(new JsonObject());

    Assertions.assertEquals(RecordingState.ACTIVE, started.join().state());
  }

  @Test
  @DisplayName("A refused start fails with the reason of OBS and leaves the provider idle")
  void refusedStartFailsWithTheReason() {
    this.sender.ready();
    this.sender.fail("StartRecord", "OBS refused the request: busy");
    ObsWebSocketProvider provider = this.provider("");

    Assertions.assertEquals(
        "OBS refused the request: busy", failureMessage(provider.start(DESCRIPTOR)));
    Assertions.assertEquals(RecordingState.IDLE, provider.status().state());
  }

  @Test
  @DisplayName("A start that OBS never confirms fails after the request timeout")
  void unconfirmedStartTimesOut() {
    this.sender.ready();
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "Marker", 50);

    Assertions.assertEquals(
        "OBS did not confirm the start of the recording within 50 ms.",
        failureMessage(provider.start(DESCRIPTOR)));
    Assertions.assertEquals(RecordingState.IDLE, provider.status().state());
  }

  @Test
  @DisplayName("A stop reported while starting fails the start")
  void stopWhileStartingFailsTheStart() {
    this.sender.ready();
    ObsWebSocketProvider provider = this.provider("");

    CompletableFuture<RecordingStatus> started = provider.start(DESCRIPTOR);
    this.sender.emit(ObsOutputState.STOPPED);

    Assertions.assertEquals(
        "OBS stopped the recording before it started.", failureMessage(started));
  }

  @Test
  @DisplayName("Stats that OBS refuses at the start leave the start untouched")
  void refusedStatsLeaveTheStartUntouched() {
    this.sender.fail("GetStats", "gone");

    ObsWebSocketProvider provider = this.startedProvider();

    Assertions.assertEquals(RecordingState.ACTIVE, provider.status().state());
    Assertions.assertNull(provider.recordingStartStats());
  }

  @Test
  @DisplayName("Start and stop each keep the stats OBS reported at that moment")
  void startAndStopKeepTheirStats() {
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(2, 3));
    ObsWebSocketProvider provider = this.startedProvider();
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(7, 11));

    provider.stop().join();

    Assertions.assertEquals(2, provider.recordingStartStats().renderSkippedFrames());
    Assertions.assertEquals(11, provider.recordingStopStats().outputSkippedFrames());
    Assertions.assertEquals(
        List.of("GetStats", "StartRecord", "StopRecord", "GetStats"), this.sender.requestTypes());
  }

  @Test
  @DisplayName("A marker writes the label into the configured text source")
  void markerWritesTheLabelIntoTheTextSource() {
    ObsWebSocketProvider provider = this.startedProvider();

    RecordingStatus status = provider.marker("before the click").join();

    Assertions.assertEquals(1, status.markers());
    Assertions.assertEquals(
        List.of("GetStats", "StartRecord", "GetRecordStatus", "SetInputSettings"),
        this.sender.requestTypes());

    JsonObject request = this.sender.request(3);
    Assertions.assertEquals("Marker", request.get("inputName").getAsString());
    Assertions.assertEquals(
        "before the click", request.getAsJsonObject("inputSettings").get("text").getAsString());
  }

  @Test
  @DisplayName("A marker reports the timecode OBS gives for the recording")
  void markerReportsTheTimecode() {
    ObsWebSocketProvider provider = this.startedProvider();
    this.sender.respond(
        "GetRecordStatus", FakeObsRequestSender.response("outputTimecode", "00:00:03.250"));

    Assertions.assertEquals("00:00:03.250", provider.marker("first").join().timecode());
  }

  @Test
  @DisplayName("A marker without a text source still counts and reads the timecode")
  void markerWithoutATextSourceStillCounts() {
    this.sender.ready().confirmingStart();
    ObsWebSocketProvider provider =
        new ObsWebSocketProvider(this.sender, "", "", REQUEST_TIMEOUT_MILLIS);
    provider.start(DESCRIPTOR).join();

    RecordingStatus status = provider.marker("first").join();

    Assertions.assertEquals(1, status.markers());
    Assertions.assertEquals(
        List.of("GetStats", "StartRecord", "GetRecordStatus"), this.sender.requestTypes());
  }

  @Test
  @DisplayName("A refused marker is logged and keeps the recording active without a timecode")
  void refusedMarkerKeepsTheRecordingActive() {
    ObsWebSocketProvider provider = this.startedProvider();
    this.sender.fail("SetInputSettings", "gone");
    this.sender.fail("GetRecordStatus", "gone");

    RecordingStatus status = provider.marker("first").join();

    Assertions.assertEquals(RecordingState.ACTIVE, status.state());
    Assertions.assertNull(status.timecode());
  }

  @Test
  @DisplayName("A marker without a started run reaches nothing")
  void markerWithoutAStartedRunReachesNothing() {
    this.sender.ready();

    Assertions.assertEquals(RecordingState.IDLE, this.provider("").marker("first").join().state());
    Assertions.assertEquals(List.of(), this.sender.requestTypes());
  }

  @Test
  @DisplayName("Stopping returns the file OBS wrote and stops the recording once")
  void stoppingReturnsTheOutputPath() {
    ObsWebSocketProvider provider = this.startedProvider();
    this.sender.respond(
        "StopRecord", FakeObsRequestSender.response("outputPath", "C:/obs/run.mkv"));

    RecordingStatus stopped = provider.stop().join();

    Assertions.assertEquals(RecordingState.IDLE, stopped.state());
    Assertions.assertEquals("C:/obs/run.mkv", stopped.outputPath());
    Assertions.assertEquals(RecordingState.IDLE, provider.stop().join().state());
    Assertions.assertEquals(
        List.of("GetStats", "StartRecord", "StopRecord", "GetStats"), this.sender.requestTypes());
  }

  @Test
  @DisplayName("A stop that OBS reports on its own ends the recording with a detail")
  void unrequestedStopEndsTheRecording() {
    ObsWebSocketProvider provider = this.startedProvider();

    this.sender.emit(ObsOutputState.STOPPED);

    RecordingStatus status = provider.status();
    Assertions.assertEquals(RecordingState.IDLE, status.state());
    Assertions.assertEquals(
        "OBS stopped the recording of run " + DESCRIPTOR.runId() + " on its own.",
        status.detail());
  }

  @Test
  @DisplayName("A stop that OBS reports on its own reaches the listener and the run notes")
  void unrequestedStopIsReportedAndNoted() {
    ObsWebSocketProvider provider = this.startedProvider();
    List<RecordingStatus> reported = new ArrayList<>();
    provider.setStatusListener(reported::add);

    this.sender.emit(ObsOutputState.STOPPED);

    Assertions.assertEquals(1, reported.size());
    Assertions.assertEquals(RecordingState.IDLE, reported.get(0).state());
    Assertions.assertEquals(1, this.notes.size());
    Note note = this.notes.get(0);
    Assertions.assertEquals(DESCRIPTOR, note.run());
    Assertions.assertEquals(ObsWebSocketProvider.NOTE_INTERRUPTION, note.name());
    Assertions.assertEquals(reported.get(0).detail(), note.data().get("detail").getAsString());
  }

  @Test
  @DisplayName("A requested stop notes the frames of the recording and stays off the listener")
  void requestedStopNotesTheFrames() {
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(2, 3));
    ObsWebSocketProvider provider = this.startedProvider();
    List<RecordingStatus> reported = new ArrayList<>();
    provider.setStatusListener(reported::add);
    provider.marker("first").join();
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(7, 11));
    this.sender.respond(
        "StopRecord", FakeObsRequestSender.response("outputPath", "C:/obs/run.mkv"));

    provider.stop().join();

    Assertions.assertEquals(List.of(), reported);
    Assertions.assertEquals(1, this.notes.size());
    Note note = this.notes.get(0);
    Assertions.assertEquals(DESCRIPTOR, note.run());
    Assertions.assertEquals(ObsWebSocketProvider.NOTE_STATS, note.name());
    Assertions.assertEquals("C:/obs/run.mkv", note.data().get("outputPath").getAsString());
    Assertions.assertEquals(1, note.data().get("markers").getAsInt());
    Assertions.assertEquals(5, note.data().get("renderSkippedFrames").getAsLong());
    Assertions.assertEquals(8, note.data().get("outputSkippedFrames").getAsLong());
    Assertions.assertEquals(0, note.data().get("renderTotalFrames").getAsLong());
  }

  @Test
  @DisplayName("Without stats from OBS the note keeps the frame counts empty")
  void missingStatsLeaveTheFrameCountsEmpty() {
    this.sender.fail("GetStats", "gone");
    ObsWebSocketProvider provider = this.startedProvider();

    provider.stop().join();

    Assertions.assertTrue(this.notes.get(0).data().get("renderSkippedFrames").isJsonNull());
  }

  @Test
  @DisplayName("The stopped event of a requested stop leaves no detail behind")
  void requestedStopLeavesNoDetail() {
    ObsWebSocketProvider provider = this.startedProvider();
    CompletableFuture<JsonObject> stopResponse = new CompletableFuture<>();
    this.sender.respond("StopRecord", stopResponse);

    CompletableFuture<RecordingStatus> stopped = provider.stop();
    this.sender.emit(ObsOutputState.STOPPED);
    stopResponse.complete(new JsonObject());

    Assertions.assertNull(stopped.join().detail());
    Assertions.assertNull(stopped.join().outputPath());
  }

  @Test
  @DisplayName("Closing the provider closes the connection")
  void closingTheProviderClosesTheConnection() {
    ObsWebSocketProvider provider = this.startedProvider();

    provider.close();

    Assertions.assertTrue(this.sender.closed());
  }

  private record Note(RunDescriptor run, String name, JsonObject data) {}
}
