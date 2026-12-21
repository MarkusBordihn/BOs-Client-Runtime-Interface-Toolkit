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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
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
  private static final String FULL_HD_PROFILE = "Minecraft Toolkit 1080p (1920x1080)";
  private static final String USER_SCENE_COLLECTION = "Ghost Capture";
  private static final String TOOLKIT = "Minecraft Toolkit";

  private final FakeObsRequestSender sender = new FakeObsRequestSender();
  private final List<Note> notes = new ArrayList<>();

  private static String failureMessage(CompletableFuture<RecordingStatus> future) {
    CompletionException exception =
        Assertions.assertThrows(CompletionException.class, future::join);

    return exception.getCause().getMessage();
  }

  private static JsonObject profileList(String currentProfileName, String... profileNames) {
    JsonArray profiles = new JsonArray();
    for (String profileName : profileNames) {
      profiles.add(profileName);
    }
    JsonObject responseData = new JsonObject();
    responseData.addProperty("currentProfileName", currentProfileName);
    responseData.add("profiles", profiles);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  private static JsonObject sceneCollectionList(
      String currentSceneCollectionName, String... otherSceneCollectionNames) {
    JsonArray sceneCollections = new JsonArray();
    sceneCollections.add(currentSceneCollectionName);
    for (String sceneCollectionName : otherSceneCollectionNames) {
      sceneCollections.add(sceneCollectionName);
    }
    JsonObject responseData = new JsonObject();
    responseData.addProperty("currentSceneCollectionName", currentSceneCollectionName);
    responseData.add("sceneCollections", sceneCollections);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  private static JsonObject arrayResponse(String key, JsonArray values) {
    JsonObject responseData = new JsonObject();
    responseData.add(key, values);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  private static JsonObject inputKindList(String... inputKinds) {
    JsonArray values = new JsonArray();
    for (String inputKind : inputKinds) {
      values.add(inputKind);
    }

    return arrayResponse("inputKinds", values);
  }

  private static JsonObject namedObjects(String arrayKey, String nameKey, String... names) {
    JsonArray objects = new JsonArray();
    for (String name : names) {
      JsonObject object = new JsonObject();
      object.addProperty(nameKey, name);
      objects.add(object);
    }

    return arrayResponse(arrayKey, objects);
  }

  private static JsonObject activeOutputStatus() {
    JsonObject responseData = new JsonObject();
    responseData.addProperty("outputActive", true);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  private List<JsonObject> requestsOf(String requestType) {
    List<JsonObject> requests = new ArrayList<>();
    for (int i = 0; i < this.sender.requestTypes().size(); i++) {
      if (this.sender.requestTypes().get(i).equals(requestType)) {
        requests.add(this.sender.request(i));
      }
    }

    return requests;
  }

  private String lastSwitch(String requestType, String field) {
    List<JsonObject> switches = this.requestsOf(requestType);

    return switches.get(switches.size() - 1).get(field).getAsString();
  }

  private String lastProfileSwitch() {
    return this.lastSwitch("SetCurrentProfile", "profileName");
  }

  private String lastSceneSwitch() {
    return this.lastSwitch("SetCurrentProgramScene", "sceneName");
  }

  private String lastSceneCollectionSwitch() {
    return this.lastSwitch("SetCurrentSceneCollection", "sceneCollectionName");
  }

  private ObsWebSocketProvider startedWithFullHdProfile() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled", FULL_HD_PROFILE));
    this.sender.respond("GetSceneCollectionList", sceneCollectionList(USER_SCENE_COLLECTION));
    ObsWebSocketProvider provider = this.provider("");
    provider.start(DESCRIPTOR, RecordingPreset.FULL_HD).join();

    return provider;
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
  @DisplayName("Starting switches to the configured scene and answers only after OBS started")
  void startingAnswersAfterTheStartedEvent() {
    this.sender.ready();
    ObsWebSocketProvider provider = this.provider("Scene");

    CompletableFuture<RecordingStatus> started = provider.start(DESCRIPTOR);

    Assertions.assertFalse(started.isDone());
    Assertions.assertEquals(
        List.of("GetStats", "GetCurrentProgramScene", "SetCurrentProgramScene", "StartRecord"),
        this.sender.requestTypes());
    Assertions.assertEquals("Scene", this.sender.request(2).get("sceneName").getAsString());

    this.sender.emit(ObsOutputState.STARTED);

    Assertions.assertEquals(RecordingState.ACTIVE, started.join().state());
    Assertions.assertEquals(DESCRIPTOR.runId(), started.join().detail());
  }

  @Test
  @DisplayName("Stopping switches back from the configured scene to the previous program scene")
  void stoppingRestoresTheProgramScene() {
    this.sender.ready().confirmingStart();
    this.sender.respond(
        "GetCurrentProgramScene",
        FakeObsRequestSender.response("currentProgramSceneName", "Just Chatting"));
    ObsWebSocketProvider provider = this.provider("Scene");
    provider.start(DESCRIPTOR).join();

    CompletableFuture<RecordingStatus> stopped = provider.stop();
    this.sender.emit(ObsOutputState.STOPPED);
    stopped.join();

    Assertions.assertEquals("Just Chatting", this.lastSceneSwitch());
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
        "OBS did not confirm the start of the recording within 50 ms. The log names the OBS"
            + " request that got no answer.",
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
        "OBS stopped the recording of run " + DESCRIPTOR.runId() + " on its own.", status.detail());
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

  @Test
  @DisplayName("A preset records in the toolkit scene collection with its profile and video")
  void presetRecordsInTheToolkitSceneCollection() {
    this.startedWithFullHdProfile();

    Assertions.assertEquals(
        List.of(
            "GetRecordStatus",
            "GetStreamStatus",
            "GetVirtualCamStatus",
            "GetReplayBufferStatus",
            "GetSceneCollectionList",
            "CreateSceneCollection",
            "GetProfileList",
            "SetCurrentProfile",
            "SetCurrentProfile",
            "SetCurrentProfile",
            "SetVideoSettings",
            "GetSceneList",
            "CreateScene",
            "GetInputList",
            "GetInputKindList",
            "GetStats",
            "SetCurrentProgramScene",
            "GetSceneItemList",
            "StartRecord"),
        this.sender.requestTypes().stream()
            .filter(requestType -> !requestType.endsWith("ProfileParameter"))
            .filter(requestType -> !requestType.equals("GetVersion"))
            .toList());
    Assertions.assertEquals(
        TOOLKIT,
        this.requestsOf("CreateSceneCollection").get(0).get("sceneCollectionName").getAsString());
    Assertions.assertEquals(TOOLKIT, this.lastSceneSwitch());
    Assertions.assertEquals(FULL_HD_PROFILE, this.lastProfileSwitch());
    JsonObject videoSettings = this.requestsOf("SetVideoSettings").get(0);
    Assertions.assertEquals(1920, videoSettings.get("baseWidth").getAsInt());
    Assertions.assertEquals(1080, videoSettings.get("outputHeight").getAsInt());
    Assertions.assertEquals(60, videoSettings.get("fpsNumerator").getAsInt());
  }

  @Test
  @DisplayName("An existing toolkit scene collection is opened, not created again")
  void existingToolkitSceneCollectionIsOpened() {
    this.sender.ready().confirmingStart();
    this.sender.respond(
        "GetSceneCollectionList", sceneCollectionList(USER_SCENE_COLLECTION, TOOLKIT));

    this.provider("").start(DESCRIPTOR, RecordingPreset.FULL_HD).join();

    Assertions.assertFalse(this.sender.requestTypes().contains("CreateSceneCollection"));
    Assertions.assertEquals(TOOLKIT, this.lastSceneCollectionSwitch());
  }

  @Test
  @DisplayName("An active OBS output refuses the preset before anything in OBS is switched")
  void activeOutputRefusesThePreset() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetStreamStatus", activeOutputStatus());
    ObsWebSocketProvider provider = this.provider("");

    String message = failureMessage(provider.start(DESCRIPTOR, RecordingPreset.FULL_HD));

    Assertions.assertTrue(message.startsWith("OBS output stream is active."), message);
    Assertions.assertEquals(
        List.of(
            "GetRecordStatus", "GetStreamStatus", "GetVirtualCamStatus", "GetReplayBufferStatus"),
        this.sender.requestTypes());
    Assertions.assertEquals(RecordingState.IDLE, provider.status().state());
  }

  @Test
  @DisplayName("Stopping switches back to the previous scene collection after the profile")
  void stoppingRestoresTheSceneCollectionAfterTheProfile() {
    ObsWebSocketProvider provider = this.startedWithFullHdProfile();

    CompletableFuture<RecordingStatus> stopped = provider.stop();
    this.sender.emit(ObsOutputState.STOPPED);
    stopped.join();

    List<String> requestTypes = this.sender.requestTypes();
    Assertions.assertEquals(USER_SCENE_COLLECTION, this.lastSceneCollectionSwitch());
    Assertions.assertTrue(
        requestTypes.lastIndexOf("SetCurrentProfile")
            < requestTypes.lastIndexOf("SetCurrentSceneCollection"),
        requestTypes.toString());
  }

  @Test
  @DisplayName("The toolkit scene gets a game capture and a marker text source")
  void toolkitSceneGetsItsInputs() {
    this.sender.respond(
        "GetInputKindList",
        inputKindList("image_source", "game_capture", "text_gdiplus_v2", "text_gdiplus_v3"));

    ObsWebSocketProvider provider = this.startedWithFullHdProfile();
    provider.marker("first").join();

    List<JsonObject> createdInputs = this.requestsOf("CreateInput");
    Assertions.assertEquals(2, createdInputs.size());
    Assertions.assertEquals(TOOLKIT, createdInputs.get(0).get("sceneName").getAsString());
    Assertions.assertEquals(
        "Minecraft Toolkit Game Capture", createdInputs.get(0).get("inputName").getAsString());
    Assertions.assertEquals("game_capture", createdInputs.get(0).get("inputKind").getAsString());
    Assertions.assertEquals("text_gdiplus_v3", createdInputs.get(1).get("inputKind").getAsString());
    Assertions.assertEquals(
        "Minecraft Toolkit Marker", this.lastSwitch("SetInputSettings", "inputName"));
  }

  @Test
  @DisplayName("Existing toolkit inputs are kept, the game capture is retargeted and unmuted")
  void existingToolkitInputsAreKept() {
    this.sender.respond("GetSceneList", namedObjects("scenes", "sceneName", TOOLKIT));
    this.sender.respond(
        "GetInputList",
        namedObjects(
            "inputs", "inputName", "Minecraft Toolkit Game Capture", "Minecraft Toolkit Marker"));
    this.sender.respond("GetInputKindList", inputKindList("game_capture", "text_gdiplus_v3"));

    this.startedWithFullHdProfile();

    Assertions.assertFalse(this.sender.requestTypes().contains("CreateScene"));
    Assertions.assertFalse(this.sender.requestTypes().contains("CreateInput"));
    JsonObject update = this.requestsOf("SetInputSettings").get(0);
    Assertions.assertEquals(
        "Minecraft Toolkit Game Capture", update.get("inputName").getAsString());
    Assertions.assertTrue(update.get("overlay").getAsBoolean());
    JsonObject unmute = this.requestsOf("SetInputMute").get(0);
    Assertions.assertEquals(
        "Minecraft Toolkit Game Capture", unmute.get("inputName").getAsString());
    Assertions.assertFalse(unmute.get("inputMuted").getAsBoolean());
  }

  @Test
  @DisplayName("A preset with a configured scene switches only profile and program scene")
  void presetWithAConfiguredSceneLeavesTheSceneCollectionAlone() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled", FULL_HD_PROFILE));
    this.sender.respond(
        "GetCurrentProgramScene",
        FakeObsRequestSender.response("currentProgramSceneName", "Just Chatting"));
    ObsWebSocketProvider provider = this.provider("Scene");
    provider.start(DESCRIPTOR, RecordingPreset.FULL_HD).join();
    provider.marker("first").join();

    CompletableFuture<RecordingStatus> stopped = provider.stop();
    this.sender.emit(ObsOutputState.STOPPED);
    stopped.join();

    List<String> requestTypes = this.sender.requestTypes();
    Assertions.assertFalse(
        requestTypes.contains("GetSceneCollectionList"), requestTypes.toString());
    Assertions.assertFalse(requestTypes.contains("GetSceneItemList"), requestTypes.toString());
    Assertions.assertEquals("Marker", this.lastSwitch("SetInputSettings", "inputName"));
    Assertions.assertEquals("Just Chatting", this.lastSceneSwitch());
    Assertions.assertEquals("Untitled", this.lastProfileSwitch());
  }

  @Test
  @DisplayName("A missing preset profile is created and set to the toolkit recording settings")
  void missingProfileIsCreated() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled"));
    this.sender.respond(
        "GetProfileParameter", FakeObsRequestSender.response("parameterValue", "copied"));
    this.sender.respond("GetVersion", FakeObsRequestSender.response("obsVersion", "30.2.3"));

    this.provider("").start(DESCRIPTOR, RecordingPreset.ULTRA_HD).join();

    String profileName = "Minecraft Toolkit 2160p (3840x2160)";
    Assertions.assertEquals(
        profileName, this.requestsOf("CreateProfile").get(0).get("profileName").getAsString());
    Assertions.assertEquals(
        List.of("Simple", "HQ", "p6", "hybrid_mp4", "48000", "Stereo", "2"),
        this.requestsOf("SetProfileParameter").stream()
            .map(request -> request.get("parameterValue").getAsString())
            .toList());
    Assertions.assertEquals(profileName, this.lastProfileSwitch());
    Assertions.assertTrue(
        this.sender.requestTypes().indexOf("SetVideoSettings")
            < this.sender.requestTypes().indexOf("StartRecord"));
  }

  @Test
  @DisplayName("An existing preset profile is updated in place, not created again")
  void existingProfileIsUpdatedInPlace() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled", FULL_HD_PROFILE));
    this.sender.respond(
        "GetProfileParameter", FakeObsRequestSender.response("parameterValue", "nvenc"));

    this.provider("").start(DESCRIPTOR, RecordingPreset.FULL_HD).join();

    Assertions.assertFalse(this.sender.requestTypes().contains("CreateProfile"));
    Assertions.assertEquals(
        List.of("Simple", "HQ", "p6", "mkv", "48000", "Stereo", "nvenc_hevc", "2"),
        this.requestsOf("SetProfileParameter").stream()
            .map(request -> request.get("parameterValue").getAsString())
            .toList());
    Assertions.assertEquals(
        List.of(FULL_HD_PROFILE, "Untitled", FULL_HD_PROFILE),
        this.requestsOf("SetCurrentProfile").stream()
            .map(request -> request.get("profileName").getAsString())
            .toList());
  }

  @Test
  @DisplayName("A preset profile with the current marker is switched to without a change")
  void markedProfileIsSwitchedToUnchanged() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled", FULL_HD_PROFILE));
    this.sender.respond(
        "GetProfileParameter", FakeObsRequestSender.response("parameterValue", "2"));

    this.provider("").start(DESCRIPTOR, RecordingPreset.FULL_HD).join();

    Assertions.assertFalse(this.sender.requestTypes().contains("SetProfileParameter"));
    Assertions.assertEquals(
        List.of(FULL_HD_PROFILE),
        this.requestsOf("SetCurrentProfile").stream()
            .map(request -> request.get("profileName").getAsString())
            .toList());
  }

  @Test
  @DisplayName("The unchanged preset leaves OBS alone")
  void unchangedPresetLeavesObsAlone() {
    this.sender.ready().confirmingStart();

    this.provider("").start(DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals(List.of("GetStats", "StartRecord"), this.sender.requestTypes());
  }

  @Test
  @DisplayName("Stopping switches back to the previous profile only after OBS reports stopped")
  void stoppingRestoresTheProfileAfterTheStoppedEvent() {
    ObsWebSocketProvider provider = this.startedWithFullHdProfile();

    CompletableFuture<RecordingStatus> stopped = provider.stop();

    Assertions.assertFalse(stopped.isDone());
    Assertions.assertEquals(FULL_HD_PROFILE, this.lastProfileSwitch());

    this.sender.emit(ObsOutputState.STOPPED);

    Assertions.assertEquals(RecordingState.IDLE, stopped.join().state());
    Assertions.assertEquals("Untitled", this.lastProfileSwitch());
  }

  @Test
  @DisplayName("Stopping takes the stats before the profile switch resets the OBS video output")
  void stoppingTakesTheStatsBeforeSwitchingBack() {
    ObsWebSocketProvider provider = this.startedWithFullHdProfile();

    CompletableFuture<RecordingStatus> stopped = provider.stop();
    this.sender.emit(ObsOutputState.STOPPED);
    stopped.join();

    List<String> requestTypes = this.sender.requestTypes();
    Assertions.assertTrue(
        requestTypes.lastIndexOf("GetStats") < requestTypes.lastIndexOf("SetCurrentProfile"),
        requestTypes.toString());
  }

  @Test
  @DisplayName("A recording OBS stopped on its own switches back to profile and scene collection")
  void selfStoppedRecordingRestoresObs() {
    this.startedWithFullHdProfile();

    this.sender.emit(ObsOutputState.STOPPED);

    Assertions.assertEquals("Untitled", this.lastProfileSwitch());
    Assertions.assertEquals(USER_SCENE_COLLECTION, this.lastSceneCollectionSwitch());
  }

  @Test
  @DisplayName("A failed profile switch fails the start and switches back")
  void failedProfileSwitchFailsTheStart() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetProfileList", profileList("Untitled", "Untitled", FULL_HD_PROFILE));
    this.sender.respond("GetSceneCollectionList", sceneCollectionList(USER_SCENE_COLLECTION));
    this.sender.fail("SetVideoSettings", "OBS refused the request: output running");
    ObsWebSocketProvider provider = this.provider("");

    Assertions.assertEquals(
        "OBS refused the request: output running",
        failureMessage(provider.start(DESCRIPTOR, RecordingPreset.FULL_HD)));
    Assertions.assertEquals("Untitled", this.lastProfileSwitch());
    Assertions.assertEquals(USER_SCENE_COLLECTION, this.lastSceneCollectionSwitch());
    Assertions.assertFalse(this.sender.requestTypes().contains("StartRecord"));
  }

  @Test
  @DisplayName("A preset fits the game and window captures of the toolkit scene to its canvas")
  void presetFitsTheGameCaptureToItsCanvas() {
    this.sender.respond(
        "GetSceneItemList",
        FakeObsRequestSender.sceneItemList("game_capture", "image_source", "window_capture"));
    this.sender.ready().confirmingStart();
    this.sender.respond(
        "GetProfileList",
        profileList("Untitled", "Untitled", "Minecraft Toolkit 2160p (3840x2160)"));

    this.provider("").start(DESCRIPTOR, RecordingPreset.ULTRA_HD).join();

    List<JsonObject> transforms = this.requestsOf("SetSceneItemTransform");
    Assertions.assertEquals(
        List.of(1, 3),
        transforms.stream().map(request -> request.get("sceneItemId").getAsInt()).toList());
    JsonObject transform = transforms.get(0).getAsJsonObject("sceneItemTransform");
    Assertions.assertEquals(TOOLKIT, transforms.get(0).get("sceneName").getAsString());
    Assertions.assertEquals("OBS_BOUNDS_SCALE_INNER", transform.get("boundsType").getAsString());
    Assertions.assertEquals(3840, transform.get("boundsWidth").getAsInt());
    Assertions.assertEquals(2160, transform.get("boundsHeight").getAsInt());
    Assertions.assertTrue(
        this.sender.requestTypes().lastIndexOf("SetSceneItemTransform")
            < this.sender.requestTypes().indexOf("StartRecord"));
  }

  @Test
  @DisplayName("A failed game capture fit still starts the recording")
  void failedFitStillStartsTheRecording() {
    this.sender.fail("GetSceneItemList", "OBS refused the request: no such scene");

    ObsWebSocketProvider provider = this.startedWithFullHdProfile();

    Assertions.assertEquals(RecordingState.ACTIVE, provider.status().state());
    Assertions.assertFalse(this.sender.requestTypes().contains("SetSceneItemTransform"));
  }

  private record Note(RunDescriptor run, String name, JsonObject data) {}
}
