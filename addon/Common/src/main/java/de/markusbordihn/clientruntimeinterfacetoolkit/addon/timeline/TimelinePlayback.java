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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineEntry;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrack;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrackStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecordingStatusField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.CommandRunner;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.ChatClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.LongSupplier;

final class TimelinePlayback {

  static final String CAMERA_COMMAND_PREFIX = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.";
  static final String NO_RESULT = "The command answered without a result.";
  static final String RECORDING_MARKER_LABEL = "label";
  private static final long NANOS_PER_MILLISECOND = 1_000_000L;

  private final long timelineId;
  private final Timeline timeline;
  private final CommandRunner commandRunner;
  private final CommandContext context;
  private final LongSupplier nanoTimeSource;
  private final List<TrackCursor> cursors;
  private TimelineState state;
  private long elapsedTicks;
  private long startNanos;
  private boolean started;
  private boolean sentCameraCommand;
  private boolean sentRenderSettings;
  private List<AsideCommand> pendingPreparation;
  private boolean prepared;
  private String detail;
  private TimelineFailure failure;
  private CompletableFuture<CommandResult> pendingRecordingStart;
  private CompletableFuture<CommandResult> pendingMarker;
  private JsonElement marker;

  TimelinePlayback(
      long timelineId,
      Timeline timeline,
      CommandRunner commandRunner,
      CommandContext context,
      LongSupplier nanoTimeSource) {
    this.timelineId = timelineId;
    this.timeline = Objects.requireNonNull(timeline, "timeline");
    this.commandRunner = Objects.requireNonNull(commandRunner, "commandRunner");
    this.context = Objects.requireNonNull(context, "context");
    this.nanoTimeSource = Objects.requireNonNull(nanoTimeSource, "nanoTimeSource");
    this.cursors = timeline.tracks().stream().map(TrackCursor::new).toList();
    this.state = timeline.startRecording() ? TimelineState.STARTING : TimelineState.RUNNING;
    this.prepared = timeline.renderSettings().size() == 0;
  }

  private static boolean isMissing(CommandResult result) {
    return result == null
        || result instanceof CommandResult.Deferred deferred && deferred.future() == null;
  }

  private static boolean isActiveRecording(JsonElement recording) {
    return recording instanceof JsonObject object
        && object.get(RecordingStatusField.STATE.wireName()) instanceof JsonPrimitive state
        && RecordingState.ACTIVE.wireName().equals(state.getAsString());
  }

  private static String commandOf(TimelineEntry entry) {
    if (entry instanceof TimelineEntry.Command command) {
      return command.command();
    }

    return WaitCommandHandler.COMMAND;
  }

  private static JsonElement resultValueOf(CommandResult result) {
    if (result instanceof CommandResult.Ok ok) {
      return ok.result();
    }
    if (result instanceof CommandResult.OkWithBinaryFrame okWithBinaryFrame) {
      return okWithBinaryFrame.result();
    }

    return null;
  }

  private static CommandResult resultOf(CompletableFuture<CommandResult> future) {
    try {
      return future.join();
    } catch (CompletionException | CancellationException e) {
      return internalFailureOf(e);
    }
  }

  private static CommandResult internalFailureOf(RuntimeException exception) {
    return CommandResult.failed(
        new ApiError(ApiErrorCode.INTERNAL, String.valueOf(exception.getMessage()), null));
  }

  void tick() {
    if (!this.prepared) {
      this.prepare();
      if (!this.prepared) {
        return;
      }
    }
    if (this.state == TimelineState.STARTING) {
      this.awaitRecordingStart();
    }
    if (this.state != TimelineState.RUNNING) {
      return;
    }

    if (!this.started) {
      this.startNanos = this.nanoTimeSource.getAsLong();
      this.started = true;
      this.sendMarker();
    }
    this.collectMarker();
    if (this.state != TimelineState.RUNNING) {
      return;
    }

    for (TrackCursor cursor : this.cursors) {
      this.advance(cursor);
      if (this.state != TimelineState.RUNNING) {
        return;
      }
    }
    if (this.pendingMarker == null && this.cursors.stream().allMatch(TrackCursor::isFinished)) {
      this.state = TimelineState.COMPLETED;
      return;
    }

    this.elapsedTicks++;
    if (this.elapsedTicks > Timeline.MAXIMUM_TICKS) {
      this.fail(
          new TimelineFailure(
              null,
              null,
              null,
              ApiErrorCode.TIMEOUT,
              "The timeline ran longer than " + Timeline.MAXIMUM_TICKS + " ticks."));
    }
  }

  boolean end(TimelineState endState, String endDetail) {
    if (!this.isActive()) {
      return false;
    }

    this.state = endState;
    this.detail = endDetail;
    return true;
  }

  boolean pause() {
    return this.changeState(TimelineState.RUNNING, TimelineState.PAUSED);
  }

  boolean resume() {
    return this.changeState(TimelineState.PAUSED, TimelineState.RUNNING);
  }

  void failInternally(String message) {
    if (this.isActive()) {
      this.fail(new TimelineFailure(null, null, null, ApiErrorCode.INTERNAL, message));
    }
  }

  TimelineState state() {
    return this.state;
  }

  boolean isTicking() {
    return this.state == TimelineState.STARTING || this.state == TimelineState.RUNNING;
  }

  boolean isActive() {
    return this.isTicking() || this.state == TimelineState.PAUSED;
  }

  private boolean changeState(TimelineState from, TimelineState to) {
    if (this.state != from) {
      return false;
    }

    this.state = to;
    return true;
  }

  boolean sentCameraCommand() {
    return this.sentCameraCommand;
  }

  List<String> sentRenderSettingKeys() {
    if (!this.sentRenderSettings) {
      return List.of();
    }

    return List.copyOf(this.timeline.renderSettings().keySet());
  }

  TimelineStatus status() {
    return new TimelineStatus(
        this.timelineId,
        this.timeline.name(),
        this.state,
        this.elapsedTicks,
        this.detail,
        this.cursors.stream().map(TrackCursor::status).toList(),
        this.failure,
        this.marker);
  }

  private void prepare() {
    if (this.pendingPreparation == null) {
      this.pendingPreparation = new ArrayList<>();
      if (this.timeline.clearChat()) {
        this.pendingPreparation.add(
            new AsideCommand(
                ChatClearCommandHandler.COMMAND,
                this.runAside(ChatClearCommandHandler.COMMAND, new JsonObject())));
      }
      this.sentRenderSettings = true;
      this.pendingPreparation.add(
          new AsideCommand(
              RenderSettingsService.SET_COMMAND,
              this.runAside(RenderSettingsService.SET_COMMAND, this.timeline.renderSettings())));
    }
    if (!this.pendingPreparation.stream().allMatch(aside -> aside.future().isDone())) {
      return;
    }

    for (AsideCommand aside : this.pendingPreparation) {
      if (resultOf(aside.future()) instanceof CommandResult.Failed failed) {
        this.failAside(aside.command(), failed.error());
        return;
      }
    }
    this.pendingPreparation = null;
    this.prepared = true;
  }

  private void awaitRecordingStart() {
    if (this.pendingRecordingStart == null) {
      this.pendingRecordingStart =
          this.runAside(RecordingStartCommandHandler.COMMAND, new JsonObject());
    }
    if (!this.pendingRecordingStart.isDone()) {
      return;
    }

    CommandResult result = resultOf(this.pendingRecordingStart);
    this.pendingRecordingStart = null;
    if (result instanceof CommandResult.Failed failed) {
      this.failAside(RecordingStartCommandHandler.COMMAND, failed.error());
      return;
    }

    JsonElement recording = resultValueOf(result);
    if (!isActiveRecording(recording)) {
      this.fail(
          new TimelineFailure(
              null,
              null,
              RecordingStartCommandHandler.COMMAND,
              ApiErrorCode.CAPABILITY_UNAVAILABLE,
              "The recording did not start, the answer was " + recording + "."));
      return;
    }

    this.state = TimelineState.RUNNING;
  }

  private void sendMarker() {
    if (this.timeline.marker() == null) {
      return;
    }

    JsonObject params = new JsonObject();
    params.addProperty(RECORDING_MARKER_LABEL, this.timeline.marker());
    this.pendingMarker = this.runAside(RecordingMarkerCommandHandler.COMMAND, params);
  }

  private void collectMarker() {
    if (this.pendingMarker == null || !this.pendingMarker.isDone()) {
      return;
    }

    CommandResult result = resultOf(this.pendingMarker);
    this.pendingMarker = null;
    if (result instanceof CommandResult.Failed failed) {
      this.failAside(RecordingMarkerCommandHandler.COMMAND, failed.error());
      return;
    }

    this.marker = resultValueOf(result);
  }

  private CompletableFuture<CommandResult> runAside(String command, JsonObject params) {
    CommandResult result;
    try {
      result = this.commandRunner.run(this.context, command, params);
    } catch (RuntimeException e) {
      result = internalFailureOf(e);
    }
    if (isMissing(result)) {
      result = CommandResult.failed(new ApiError(ApiErrorCode.INTERNAL, NO_RESULT, null));
    }
    if (result instanceof CommandResult.Deferred deferred) {
      return deferred.future();
    }

    return CompletableFuture.completedFuture(result);
  }

  private void failAside(String command, ApiError error) {
    this.fail(new TimelineFailure(null, null, command, error.code(), error.message()));
  }

  private void advance(TrackCursor cursor) {
    while (this.state == TimelineState.RUNNING && !cursor.isFinished()) {
      if (cursor.pending != null) {
        if (!cursor.pending.isDone()) {
          return;
        }

        CommandResult result = resultOf(cursor.pending);
        cursor.pending = null;
        this.accept(cursor, result);
      } else if (cursor.resumeTick != null) {
        if (this.elapsedTicks < cursor.resumeTick) {
          return;
        }

        cursor.resumeTick = null;
        cursor.entryIndex++;
      } else {
        this.start(cursor);
      }
    }
  }

  private void start(TrackCursor cursor) {
    int index = cursor.entryIndex;
    cursor.entryTicks[index] = this.elapsedTicks;
    cursor.entryMillis[index] =
        (this.nanoTimeSource.getAsLong() - this.startNanos) / NANOS_PER_MILLISECOND;
    TimelineEntry entry = cursor.track.entries().get(index);
    if (entry instanceof TimelineEntry.WaitTicks waitTicks) {
      cursor.resumeTick = this.elapsedTicks + waitTicks.ticks();
    } else if (entry instanceof TimelineEntry.AtTick atTick) {
      cursor.resumeTick = (long) atTick.tick();
    } else if (entry instanceof TimelineEntry.Command command) {
      this.send(cursor, command.command(), command.params());
    } else if (entry instanceof TimelineEntry.WaitUntil waitUntil) {
      JsonObject params = waitUntil.conditions();
      params.addProperty(TimelineParser.FIELD_TIMEOUT_MILLIS, waitUntil.timeoutMillis());
      this.send(cursor, WaitCommandHandler.COMMAND, params);
    }
  }

  private void send(TrackCursor cursor, String command, JsonObject params) {
    if (command.startsWith(CAMERA_COMMAND_PREFIX)) {
      this.sentCameraCommand = true;
    }
    CommandResult result;
    try {
      result = this.commandRunner.run(this.context, command, params);
    } catch (RuntimeException e) {
      result = internalFailureOf(e);
    }

    this.accept(cursor, result);
  }

  private void accept(TrackCursor cursor, CommandResult result) {
    if (isMissing(result)) {
      this.accept(
          cursor, CommandResult.failed(new ApiError(ApiErrorCode.INTERNAL, NO_RESULT, null)));
      return;
    }
    if (result instanceof CommandResult.Deferred deferred) {
      cursor.pending = deferred.future();
      return;
    }

    TimelineEntry entry = cursor.track.entries().get(cursor.entryIndex);
    if (result instanceof CommandResult.Failed failed) {
      if (!entry.continueOnFailure()) {
        this.fail(
            new TimelineFailure(
                cursor.track.id(),
                cursor.entryIndex,
                commandOf(entry),
                failed.error().code(),
                failed.error().message()));
        return;
      }

      cursor.entryErrors[cursor.entryIndex] = failed.error();
    } else if (entry.keepResult()) {
      cursor.entryResults[cursor.entryIndex] = resultValueOf(result);
    }
    cursor.entryIndex++;
  }

  private void fail(TimelineFailure timelineFailure) {
    this.state = TimelineState.FAILED;
    this.failure = timelineFailure;
    this.detail = timelineFailure.message();
  }

  private record AsideCommand(String command, CompletableFuture<CommandResult> future) {}

  private static final class TrackCursor {

    private final TimelineTrack track;
    private final Long[] entryTicks;
    private final Long[] entryMillis;
    private final JsonElement[] entryResults;
    private final ApiError[] entryErrors;
    private int entryIndex;
    private Long resumeTick;
    private CompletableFuture<CommandResult> pending;

    private TrackCursor(TimelineTrack track) {
      this.track = track;
      this.entryTicks = new Long[track.entries().size()];
      this.entryMillis = new Long[track.entries().size()];
      this.entryResults = new JsonElement[track.entries().size()];
      this.entryErrors = new ApiError[track.entries().size()];
    }

    private boolean isFinished() {
      return this.entryIndex >= this.track.entries().size();
    }

    private TimelineTrackStatus status() {
      return new TimelineTrackStatus(
          this.track.id(),
          this.entryIndex,
          this.track.entries().size(),
          this.isFinished(),
          Arrays.asList(this.entryTicks),
          Arrays.asList(this.entryMillis),
          Arrays.asList(this.entryResults),
          Arrays.asList(this.entryErrors));
    }
  }
}
