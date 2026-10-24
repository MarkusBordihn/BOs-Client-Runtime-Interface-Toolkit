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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOutputState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsRecordStateChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsStats;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunNotes;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsWebSocketProvider implements RecordingProvider {

  public static final String PROVIDER_ID = "obs";

  static final String REQUEST_START_RECORD = "StartRecord";
  static final String REQUEST_STOP_RECORD = "StopRecord";
  static final String REQUEST_SET_INPUT_SETTINGS = "SetInputSettings";
  static final String REQUEST_GET_RECORD_STATUS = "GetRecordStatus";
  static final String REQUEST_GET_STATS = "GetStats";
  static final String FIELD_INPUT_NAME = "inputName";
  static final String FIELD_INPUT_SETTINGS = "inputSettings";
  static final String FIELD_OVERLAY = "overlay";
  static final String FIELD_TEXT = "text";
  static final String NOTE_STATS = "capture.stats";
  static final String NOTE_INTERRUPTION = "capture.interruption";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String NOT_CONNECTED =
      "OBS is not connected, start OBS with its WebSocket server enabled.";

  private final ObsRequestSender sender;
  private final String sceneName;
  private final String markerTextSource;
  private final int requestTimeoutMillis;
  private final RunNotes runNotes;
  private final ObsOutputGuard outputGuard;
  private final ObsSceneCollectionSwitcher sceneCollectionSwitcher;
  private final ObsProfileSwitcher profileSwitcher;
  private final ObsProgramSceneSwitcher programSceneSwitcher;
  private final ObsToolkitScene toolkitScene;
  private final AtomicInteger markerCounter = new AtomicInteger();

  private volatile Consumer<RecordingStatus> statusListener = status -> {};
  private volatile RunDescriptor descriptor;
  private volatile String markerInputName = "";
  private volatile CompletableFuture<Void> startConfirmation;
  private volatile CompletableFuture<Void> stopConfirmation;
  private volatile boolean stopRequested;
  private volatile String interruption;
  private volatile ObsStats recordingStartStats;
  private volatile ObsStats recordingStopStats;

  public ObsWebSocketProvider(
      ObsRequestSender sender,
      String sceneName,
      String markerTextSource,
      int requestTimeoutMillis) {
    this(sender, sceneName, markerTextSource, requestTimeoutMillis, (run, name, data) -> false);
  }

  public ObsWebSocketProvider(
      ObsRequestSender sender,
      String sceneName,
      String markerTextSource,
      int requestTimeoutMillis,
      RunNotes runNotes) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.sceneName = sceneName == null ? "" : sceneName;
    this.markerTextSource = markerTextSource == null ? "" : markerTextSource;
    this.requestTimeoutMillis = requestTimeoutMillis;
    this.runNotes = Objects.requireNonNull(runNotes, "runNotes");
    this.outputGuard = new ObsOutputGuard(sender);
    this.sceneCollectionSwitcher = new ObsSceneCollectionSwitcher(sender);
    this.profileSwitcher = new ObsProfileSwitcher(sender);
    this.programSceneSwitcher = new ObsProgramSceneSwitcher(sender);
    this.toolkitScene = new ObsToolkitScene(sender, ObsToolkitScene.currentGameExecutable());
    this.sender.onRecordStateChanged(this::recordStateChanged);
  }

  public static ObsWebSocketProvider create(
      ObsSettings settings, Path configDirectory, RunNotes runNotes) {
    ObsConnection connection =
        new ObsConnection(
            settings.endpoint(),
            ObsPasswordFile.read(configDirectory, settings.passwordFile()),
            settings.requestTimeoutMillis());
    connection.start();

    return new ObsWebSocketProvider(
        connection,
        settings.scene(),
        settings.markerTextSource(),
        settings.requestTimeoutMillis(),
        runNotes);
  }

  public static Long framesSince(
      ObsStats startStats, ObsStats endStats, ToLongFunction<ObsStats> frames) {
    if (startStats == null || endStats == null) {
      return null;
    }

    return frames.applyAsLong(endStats) - frames.applyAsLong(startStats);
  }

  private static JsonObject statsNote(
      ObsStats startStats, ObsStats stopStats, int markers, String outputPath) {
    JsonObject note = new JsonObject();
    note.addProperty("outputPath", outputPath);
    note.addProperty("markers", markers);
    note.addProperty(
        "renderSkippedFrames", framesSince(startStats, stopStats, ObsStats::renderSkippedFrames));
    note.addProperty(
        "renderTotalFrames", framesSince(startStats, stopStats, ObsStats::renderTotalFrames));
    note.addProperty(
        "outputSkippedFrames", framesSince(startStats, stopStats, ObsStats::outputSkippedFrames));
    note.addProperty(
        "outputTotalFrames", framesSince(startStats, stopStats, ObsStats::outputTotalFrames));

    return note;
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
      return new RecordingStatus(
          PROVIDER_ID, RecordingState.IDLE, 0, this.interruption, null, null);
    }

    return new RecordingStatus(
        PROVIDER_ID, RecordingState.ACTIVE, this.markerCounter.get(), active.runId(), null, null);
  }

  @Override
  public void setStatusListener(Consumer<RecordingStatus> statusListener) {
    this.statusListener = Objects.requireNonNull(statusListener, "statusListener");
  }

  public CompletableFuture<ObsStats> stats() {
    return this.sender
        .request(REQUEST_GET_STATS, new JsonObject())
        .thenApply(ObsProtocolHandler::stats);
  }

  public ObsStats recordingStartStats() {
    return this.recordingStartStats;
  }

  public ObsStats recordingStopStats() {
    return this.recordingStopStats;
  }

  @Override
  public CompletableFuture<RecordingStatus> start(RunDescriptor runDescriptor) {
    return this.startRecording(runDescriptor, this.markerTextSource, this::switchToConfiguredScene)
        .whenComplete(this::restoreObsAfterFailure);
  }

  private CompletableFuture<RecordingStatus> startRecording(
      RunDescriptor runDescriptor,
      String markerInputName,
      Supplier<CompletableFuture<?>> sceneSetup) {
    RecordingStatus status = this.status();
    if (status.state() == RecordingState.UNAVAILABLE) {
      return CompletableFuture.completedFuture(status);
    }

    CompletableFuture<Void> started = new CompletableFuture<>();
    this.startConfirmation = started;
    this.interruption = null;
    CompletableFuture<ObsStats> startStats = this.statsOrNull("the start");

    return startStats
        .thenCompose(stats -> sceneSetup.get())
        .thenCompose(sceneResponse -> this.sender.request(REQUEST_START_RECORD, new JsonObject()))
        .thenCompose(startResponse -> started)
        .orTimeout(this.requestTimeoutMillis, TimeUnit.MILLISECONDS)
        .handle(
            (confirmed, throwable) -> {
              this.startConfirmation = null;
              if (throwable != null) {
                throw this.failure(throwable, "the start");
              }

              this.markerCounter.set(0);
              this.markerInputName = markerInputName;
              this.recordingStartStats = startStats.join();
              this.recordingStopStats = null;
              this.descriptor = runDescriptor;

              return this.status();
            });
  }

  @Override
  public CompletableFuture<RecordingStatus> start(
      RunDescriptor runDescriptor, RecordingPreset preset) {
    if (!preset.changesDisplay() || this.status().state() == RecordingState.UNAVAILABLE) {
      return this.start(runDescriptor);
    }

    return this.prepareObs(preset)
        .orTimeout(this.requestTimeoutMillis, TimeUnit.MILLISECONDS)
        .handle(
            (prepared, throwable) -> {
              if (throwable != null) {
                throw this.failure(throwable, "the setup");
              }

              return prepared;
            })
        .thenCompose(
            prepared ->
                this.startRecording(
                    runDescriptor, this.presetMarkerInputName(), () -> this.showScene(preset)))
        .whenComplete(this::restoreObsAfterFailure);
  }

  private CompletableFuture<Void> prepareObs(RecordingPreset preset) {
    CompletableFuture<Void> noActiveOutput = this.outputGuard.requireNoActiveOutput();
    if (!this.sceneName.isEmpty()) {
      return noActiveOutput.thenCompose(idle -> this.profileSwitcher.switchTo(preset));
    }

    return noActiveOutput
        .thenCompose(idle -> this.sceneCollectionSwitcher.switchTo(ObsToolkitScene.NAME))
        .thenCompose(collectionSwitched -> this.profileSwitcher.switchTo(preset))
        .thenCompose(profileSwitched -> this.toolkitScene.prepare());
  }

  private String presetMarkerInputName() {
    if (this.sceneName.isEmpty()) {
      return ObsToolkitScene.MARKER_INPUT_NAME;
    }

    return this.markerTextSource;
  }

  private CompletableFuture<?> showScene(RecordingPreset preset) {
    if (this.sceneName.isEmpty()) {
      return this.toolkitScene.show(preset.width(), preset.height());
    }

    return this.programSceneSwitcher.switchTo(this.sceneName);
  }

  @Override
  public boolean recordsGameWindow() {
    return true;
  }

  @Override
  public CompletableFuture<RecordingStatus> marker(String label) {
    if (this.descriptor == null) {
      return CompletableFuture.completedFuture(this.status());
    }

    this.markerCounter.incrementAndGet();

    CompletableFuture<String> timecode =
        this.sender
            .request(REQUEST_GET_RECORD_STATUS, new JsonObject())
            .handle(
                (response, throwable) -> {
                  if (throwable != null) {
                    log.warn("OBS did not report the timecode of the marker {}.", label, throwable);
                    return null;
                  }

                  return ObsProtocolHandler.responseString(
                      response, ObsProtocolHandler.KEY_OUTPUT_TIMECODE);
                });

    return timecode.thenCombine(
        this.showMarker(label),
        (markerTimecode, shownMarker) -> this.status().withTimecode(markerTimecode));
  }

  private CompletableFuture<Void> showMarker(String label) {
    String inputName = this.markerInputName;
    if (inputName.isEmpty()) {
      return CompletableFuture.completedFuture(null);
    }

    JsonObject text = new JsonObject();
    text.addProperty(FIELD_TEXT, label == null ? "" : label);
    JsonObject request = new JsonObject();
    request.addProperty(FIELD_INPUT_NAME, inputName);
    request.add(FIELD_INPUT_SETTINGS, text);
    request.addProperty(FIELD_OVERLAY, true);

    return this.sender
        .request(REQUEST_SET_INPUT_SETTINGS, request)
        .handle(
            (response, throwable) -> {
              if (throwable != null) {
                log.warn("OBS did not show the marker {}.", label, throwable);
              }

              return null;
            });
  }

  @Override
  public CompletableFuture<RecordingStatus> stop() {
    RunDescriptor stopped = this.descriptor;
    if (stopped == null) {
      return CompletableFuture.completedFuture(this.status());
    }

    this.stopRequested = true;
    CompletableFuture<Void> outputStopped = new CompletableFuture<>();
    this.stopConfirmation = outputStopped;

    return this.sender
        .request(REQUEST_STOP_RECORD, new JsonObject())
        .handle(
            (response, throwable) -> {
              this.descriptor = null;
              this.stopRequested = false;
              if (throwable != null) {
                throw this.failure(throwable, "the stop");
              }

              return ObsProtocolHandler.responseString(
                  response, ObsProtocolHandler.KEY_OUTPUT_PATH);
            })
        .thenCompose(
            outputPath ->
                this.statsOrNull("the stop")
                    .thenApply(
                        stopStats -> {
                          this.recordingStopStats = stopStats;
                          this.runNotes.add(
                              stopped,
                              NOTE_STATS,
                              statsNote(
                                  this.recordingStartStats,
                                  stopStats,
                                  this.markerCounter.get(),
                                  outputPath));

                          return outputPath;
                        }))
        .thenCompose(
            outputPath ->
                this.awaitOutputStoppedThenRestoreObs(outputStopped)
                    .thenApply(restored -> this.status().withOutputPath(outputPath)));
  }

  @Override
  public void close() {
    this.descriptor = null;
    this.sender.close();
  }

  private CompletableFuture<Void> awaitOutputStoppedThenRestoreObs(
      CompletableFuture<Void> outputStopped) {
    return outputStopped
        .orTimeout(this.requestTimeoutMillis, TimeUnit.MILLISECONDS)
        .handle(
            (stopped, throwable) -> {
              this.stopConfirmation = null;
              if (throwable != null) {
                log.warn("OBS did not report the end of the recording.");
              }

              return null;
            })
        .thenCompose(
            stopped -> {
              if (!this.hasObsStateToRestore()) {
                return CompletableFuture.completedFuture(null);
              }

              return this.restoreObs();
            });
  }

  private boolean hasObsStateToRestore() {
    return this.profileSwitcher.hasProfileToRestore()
        || this.programSceneSwitcher.hasSceneToRestore()
        || this.sceneCollectionSwitcher.hasSceneCollectionToRestore();
  }

  private void restoreObsAfterFailure(RecordingStatus status, Throwable throwable) {
    if (throwable != null) {
      this.restoreObs();
    }
  }

  private CompletableFuture<Void> restoreObs() {
    return this.profileSwitcher
        .restore()
        .thenCompose(profileRestored -> this.programSceneSwitcher.restore())
        .thenCompose(sceneRestored -> this.sceneCollectionSwitcher.restore());
  }

  private CompletableFuture<ObsStats> statsOrNull(String action) {
    return this.stats()
        .handle(
            (stats, throwable) -> {
              if (throwable != null) {
                log.warn("OBS did not report its stats at {} of the recording.", action, throwable);
                return null;
              }

              return stats;
            });
  }

  private CompletableFuture<Void> switchToConfiguredScene() {
    if (this.sceneName.isEmpty()) {
      return CompletableFuture.completedFuture(null);
    }

    return this.programSceneSwitcher.switchTo(this.sceneName);
  }

  private void recordStateChanged(ObsRecordStateChange change) {
    CompletableFuture<Void> started = this.startConfirmation;
    if (change.state() == ObsOutputState.STARTED) {
      if (started != null) {
        started.complete(null);
      }

      return;
    }

    if (change.state() != ObsOutputState.STOPPED) {
      return;
    }

    CompletableFuture<Void> stopped = this.stopConfirmation;
    if (stopped != null) {
      stopped.complete(null);
    }

    if (started != null) {
      started.completeExceptionally(
          new IllegalStateException("OBS stopped the recording before it started."));

      return;
    }

    RunDescriptor active = this.descriptor;
    if (active == null || this.stopRequested) {
      return;
    }

    this.descriptor = null;
    this.restoreObs();
    this.interruption = "OBS stopped the recording of run " + active.runId() + " on its own.";
    log.warn("OBS stopped the recording of run {} without being asked to.", active.runId());
    JsonObject note = new JsonObject();
    note.addProperty("detail", this.interruption);
    this.runNotes.add(active, NOTE_INTERRUPTION, note);
    this.statusListener.accept(this.status());
  }

  private CompletionException failure(Throwable throwable, String action) {
    Throwable cause = throwable;
    if (cause instanceof CompletionException && cause.getCause() != null) {
      cause = cause.getCause();
    }

    if (cause instanceof TimeoutException) {
      return new CompletionException(
          new IllegalStateException(
              "OBS did not confirm "
                  + action
                  + " of the recording within "
                  + this.requestTimeoutMillis
                  + " ms. An open OBS dialog, such as its restart question, holds every request."));
    }

    return new CompletionException(cause);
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
}
