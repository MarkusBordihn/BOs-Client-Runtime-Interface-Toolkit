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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineEntry;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrack;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.ChatClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TimelineServiceTest {

  private static final String OWNER_SESSION = "s1";

  private final FakeCommandRunner runner = new FakeCommandRunner();
  private final TimelineService service =
      new TimelineService(this.runner, () -> this.worldTicking, () -> this.nanoTime);
  private boolean worldTicking = true;
  private long nanoTime = 7_000_000_000L;

  static CommandContext contextOf(String sessionId) {
    Session.Channel channel =
        new Session.Channel() {
          @Override
          public void send(String message) {}

          @Override
          public void sendBinary(byte[] frame) {}

          @Override
          public boolean isWritable() {
            return true;
          }

          @Override
          public void close() {}
        };
    Session session = new Session(sessionId, channel, new RequestRateLimiter(20, 40, () -> 0L));

    return new CommandContext(session, ConnectionMode.SINGLEPLAYER, "r1");
  }

  private static TimelineEntry command(String command) {
    return new TimelineEntry.Command(command, new JsonObject(), false, false);
  }

  private static TimelineTrack track(String id, TimelineEntry... entries) {
    return new TimelineTrack(id, List.of(entries));
  }

  private static Timeline timeline(TimelineTrack... tracks) {
    return new Timeline("test", List.of(tracks), null, false, null, false);
  }

  private static Timeline recordedTimeline(
      String marker, boolean startRecording, TimelineTrack... tracks) {
    return new Timeline("test", List.of(tracks), marker, startRecording, null, false);
  }

  private static Timeline presentedTimeline(
      String renderSettings, boolean clearChat, boolean startRecording, TimelineTrack... tracks) {
    return new Timeline(
        "test", List.of(tracks), null, startRecording, jsonOf(renderSettings), clearChat);
  }

  private static JsonObject jsonOf(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }

  private static String awaitedStateOf(CompletableFuture<CommandResult> future) {
    return TimelineCommandHandlersTest.stateOf(
        Assertions.assertInstanceOf(CommandResult.Ok.class, future.getNow(null))
            .result()
            .getAsJsonObject());
  }

  private CompletableFuture<CommandResult> await(int timeoutMillis) {
    return Assertions.assertInstanceOf(
            CommandResult.Deferred.class, this.service.await(timeoutMillis))
        .future();
  }

  private static RunDescriptor runOf(String sessionId) {
    return new RunDescriptor("101112-abcd", "timeline", List.of(), sessionId, Instant.EPOCH);
  }

  private static CommandResult failedWith(ApiErrorCode code) {
    return CommandResult.failed(new ApiError(code, "Refused by the test.", null));
  }

  private void start(Timeline timeline) {
    this.service.start(contextOf(OWNER_SESSION), timeline);
  }

  private void tickTimes(int count) {
    for (int i = 0; i < count; i++) {
      this.runner.setTick(this.service.status().elapsedTicks());
      this.service.clientTick();
    }
  }

  private TimelineStatus status() {
    return this.service.status();
  }

  @Test
  @DisplayName("The first entry of every track starts on tick 0, waits land on their exact tick")
  void tracksShareOneClock() {
    this.start(
        timeline(
            track("actor", command("first"), new TimelineEntry.WaitTicks(20), command("second")),
            track("camera", new TimelineEntry.AtTick(60), command("third")),
            track("marker", command("marker"))));

    this.tickTimes(100);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertEquals(60, this.status().elapsedTicks());
    Assertions.assertEquals(0, this.runner.callOf("first").tick());
    Assertions.assertEquals(0, this.runner.callOf("marker").tick());
    Assertions.assertEquals(20, this.runner.callOf("second").tick());
    Assertions.assertEquals(60, this.runner.callOf("third").tick());
    Assertions.assertEquals(
        Arrays.asList(0L, 0L, 20L), this.status().tracks().get(0).entryTicks());
    Assertions.assertEquals(Arrays.asList(0L, 60L), this.status().tracks().get(1).entryTicks());
    Assertions.assertTrue(this.status().tracks().stream().allMatch(track -> track.finished()));
    Assertions.assertEquals(
        List.of("first", "marker", "second", "third"), this.runner.commands());
  }

  @Test
  @DisplayName("waitTicks counts from the end of a deferred entry, atTick does not drift")
  void deferredEntriesHoldOnlyTheirTrack() {
    CompletableFuture<CommandResult> slow = new CompletableFuture<>();
    this.runner.answer("slow", () -> CommandResult.deferred(slow));
    this.start(
        timeline(
            track("a", command("slow"), new TimelineEntry.WaitTicks(5), command("after")),
            track("b", new TimelineEntry.AtTick(4), command("fixed"))));

    this.tickTimes(10);
    Assertions.assertFalse(this.runner.commands().contains("after"));
    Assertions.assertEquals(4, this.runner.callOf("fixed").tick());

    slow.complete(CommandResult.ok(new JsonObject()));
    this.tickTimes(10);

    Assertions.assertEquals(15, this.runner.callOf("after").tick());
    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
  }

  @Test
  @DisplayName("A paused world holds the clock")
  void pausedWorldHoldsTheClock() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(3), command("after"))));

    this.tickTimes(2);
    this.worldTicking = false;
    this.tickTimes(50);

    Assertions.assertEquals(2, this.status().elapsedTicks());
    Assertions.assertTrue(this.runner.commands().isEmpty());

    this.worldTicking = true;
    this.tickTimes(2);

    Assertions.assertEquals(3, this.runner.callOf("after").tick());
  }

  @Test
  @DisplayName("entryMillis is the monotonic time since tick 0")
  void entryMillisCountFromTickZero() {
    this.start(
        timeline(track("a", command("first"), new TimelineEntry.WaitTicks(2), command("x"))));

    this.tickTimes(1);
    this.nanoTime += 250_000_000L;
    this.tickTimes(2);

    Assertions.assertEquals(
        Arrays.asList(0L, 0L, 250L), this.status().tracks().get(0).entryMillis());
  }

  @Test
  @DisplayName("waitUntil is sent as wait.until with its timeout")
  void waitUntilIsSentAsWait() {
    JsonObject conditions =
        JsonParser.parseString("{\"all\":[{\"hotbarSlot\":3}]}").getAsJsonObject();
    this.start(timeline(track("a", new TimelineEntry.WaitUntil(conditions, 1500, false, false))));

    this.tickTimes(1);

    JsonObject params = this.runner.callOf(WaitCommandHandler.COMMAND).params();
    Assertions.assertEquals(1500, params.get(TimelineParser.FIELD_TIMEOUT_MILLIS).getAsInt());
    Assertions.assertEquals(conditions.get("all"), params.get("all"));
  }

  @Test
  @DisplayName("A failed entry fails the timeline and releases camera and input")
  void failedEntryTearsDown() {
    this.runner.answer("bad", () -> failedWith(ApiErrorCode.INVALID_PARAMS));
    this.start(
        timeline(
            track("camera", command(CameraPlayCommandHandler.COMMAND)),
            track("actor", new TimelineEntry.WaitTicks(2), command("bad"), command("never"))));

    this.tickTimes(5);

    TimelineFailure failure = this.status().failure();
    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals("actor", failure.trackId());
    Assertions.assertEquals(1, failure.entryIndex());
    Assertions.assertEquals("bad", failure.command());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, failure.code());
    Assertions.assertEquals(
        List.of(
            CameraPlayCommandHandler.COMMAND,
            "bad",
            CameraReleaseCommandHandler.COMMAND,
            ReleaseAllAction.COMMAND),
        this.runner.commands());
  }

  @Test
  @DisplayName("keepResult keeps the result of a direct and a deferred entry, others hold null")
  void keepResultKeepsTheEntryResult() {
    JsonObject player = JsonParser.parseString("{\"health\":20}").getAsJsonObject();
    CompletableFuture<CommandResult> slow = new CompletableFuture<>();
    this.runner.answer("player", () -> CommandResult.ok(player));
    this.runner.answer("slow", () -> CommandResult.deferred(slow));
    this.start(
        timeline(
            track(
                "a",
                new TimelineEntry.Command("player", new JsonObject(), true, false),
                command("player"),
                new TimelineEntry.Command("slow", new JsonObject(), true, false))));

    this.tickTimes(1);
    slow.complete(CommandResult.ok(player));
    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertEquals(
        Arrays.asList(player, null, player), this.status().tracks().get(0).entryResults());
    Assertions.assertEquals(
        Arrays.asList(null, null, null), this.status().tracks().get(0).entryErrors());
  }

  @Test
  @DisplayName("continueOnFailure records the error and runs the next entry")
  void continueOnFailureGoesOn() {
    this.runner.answer("bad", () -> failedWith(ApiErrorCode.ASSERTION_FAILED));
    this.start(
        timeline(
            track(
                "a",
                new TimelineEntry.Command("bad", new JsonObject(), true, true),
                command("next"))));

    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertNull(this.status().failure());
    Assertions.assertEquals(
        ApiErrorCode.ASSERTION_FAILED,
        this.status().tracks().get(0).entryErrors().get(0).code());
    Assertions.assertNull(this.status().tracks().get(0).entryResults().get(0));
    Assertions.assertEquals(List.of("bad", "next"), this.runner.commands());
  }

  @Test
  @DisplayName("Without a camera entry the teardown releases input only")
  void teardownWithoutCameraReleasesInputOnly() {
    CompletableFuture<CommandResult> slow = new CompletableFuture<>();
    this.runner.answer("slow", () -> CommandResult.deferred(slow));
    this.start(timeline(track("a", command("slow"), command("never"))));

    this.tickTimes(1);
    slow.complete(failedWith(ApiErrorCode.TIMEOUT));
    this.tickTimes(1);

    Assertions.assertEquals(ApiErrorCode.TIMEOUT, this.status().failure().code());
    Assertions.assertEquals(List.of("slow", ReleaseAllAction.COMMAND), this.runner.commands());
  }

  @Test
  @DisplayName("A throwing runner fails the timeline as INTERNAL instead of throwing")
  void throwingRunnerFailsInternally() {
    this.runner.answer(
        "boom",
        () -> {
          throw new IllegalStateException("broken");
        });
    this.start(timeline(track("a", command("boom"))));

    Assertions.assertDoesNotThrow(() -> this.tickTimes(1));

    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(ApiErrorCode.INTERNAL, this.status().failure().code());
    Assertions.assertEquals("broken", this.status().failure().message());
  }

  @Test
  @DisplayName("A timeline running past the tick limit fails with TIMEOUT")
  void tickLimitFailsTheTimeline() {
    this.runner.answer("endless", () -> CommandResult.deferred(new CompletableFuture<>()));
    this.start(timeline(track("a", command("endless"))));

    this.tickTimes(Timeline.MAXIMUM_TICKS + 1);

    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(ApiErrorCode.TIMEOUT, this.status().failure().code());
    Assertions.assertNull(this.status().failure().trackId());
  }

  @Test
  @DisplayName("Cancel ends a running timeline once and tears it down")
  void cancelEndsARunningTimeline() {
    Assertions.assertFalse(this.service.cancel());
    this.start(
        timeline(
            track(
                "camera",
                command(CameraPlayCommandHandler.COMMAND),
                new TimelineEntry.WaitTicks(9))));
    this.tickTimes(1);

    Assertions.assertTrue(this.service.cancel());
    Assertions.assertFalse(this.service.cancel());

    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());
    Assertions.assertEquals(TimelineService.CANCELLED, this.status().detail());
    Assertions.assertEquals(
        List.of(
            CameraPlayCommandHandler.COMMAND,
            CameraReleaseCommandHandler.COMMAND,
            ReleaseAllAction.COMMAND),
        this.runner.commands());
  }

  @Test
  @DisplayName("Only one timeline runs at a time, the next one gets the next id")
  void secondStartIsRefusedWhileRunning() {
    Timeline timeline = timeline(track("a", new TimelineEntry.WaitTicks(2)));
    Assertions.assertNull(this.service.status());
    this.start(timeline);

    Assertions.assertThrows(IllegalStateException.class, () -> this.start(timeline));

    this.tickTimes(3);
    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    this.start(timeline);
    Assertions.assertEquals(2, this.status().timelineId());
    Assertions.assertEquals(TimelineState.RUNNING, this.status().state());
  }

  @Test
  @DisplayName("Closing the owning session cancels without sending commands")
  void sessionCloseCancelsOnlyForTheOwner() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(9))));

    this.service.sessionClosed("other");
    Assertions.assertEquals(TimelineState.RUNNING, this.status().state());

    this.service.sessionClosed(OWNER_SESSION);
    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());
    Assertions.assertEquals(TimelineService.SESSION_CLOSED, this.status().detail());
    Assertions.assertTrue(this.runner.commands().isEmpty());
  }

  @Test
  @DisplayName("Stopping the toolkit cancels without sending commands")
  void toolkitStoppingCancels() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(9))));

    this.service.toolkitStopping();

    Assertions.assertEquals(TimelineService.TOOLKIT_STOPPING, this.status().detail());
    Assertions.assertTrue(this.runner.commands().isEmpty());
  }

  @Test
  @DisplayName("A run of the owner ending without PASS cancels and tears down")
  void failedRunCancels() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(9))));

    this.service.runEnded(runOf(OWNER_SESSION), RunStatus.PASS);
    this.service.runEnded(runOf("other"), RunStatus.FAIL);
    Assertions.assertEquals(TimelineState.RUNNING, this.status().state());

    this.service.runEnded(runOf(OWNER_SESSION), RunStatus.FAIL);
    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());
    Assertions.assertEquals(List.of(ReleaseAllAction.COMMAND), this.runner.commands());
  }

  @Test
  @DisplayName("Pause holds clock and entries, resume goes on from the paused tick")
  void pauseHoldsTheTimeline() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(5), command("after"))));
    this.tickTimes(2);

    Assertions.assertTrue(this.service.pause());
    Assertions.assertFalse(this.service.pause());
    this.tickTimes(50);

    Assertions.assertEquals(TimelineState.PAUSED, this.status().state());
    Assertions.assertEquals(2, this.status().elapsedTicks());
    Assertions.assertTrue(this.runner.commands().isEmpty());

    Assertions.assertTrue(this.service.resume());
    Assertions.assertFalse(this.service.resume());
    this.tickTimes(10);

    Assertions.assertEquals(5, this.runner.callOf("after").tick());
    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
  }

  @Test
  @DisplayName("Pause and resume do nothing without a running or paused timeline")
  void pauseAndResumeNeedAnActiveTimeline() {
    Assertions.assertFalse(this.service.pause());
    Assertions.assertFalse(this.service.resume());
    this.start(timeline(track("a", command("only"))));

    Assertions.assertFalse(this.service.resume());
    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertFalse(this.service.pause());
    Assertions.assertFalse(this.service.resume());
  }

  @Test
  @DisplayName("A deferred entry finishing while paused is taken up after resume")
  void deferredEntryFinishingWhilePausedGoesOnAfterResume() {
    CompletableFuture<CommandResult> slow = new CompletableFuture<>();
    this.runner.answer("slow", () -> CommandResult.deferred(slow));
    this.start(timeline(track("a", command("slow"), command("after"))));
    this.tickTimes(1);
    this.service.pause();

    slow.complete(CommandResult.ok(new JsonObject()));
    this.tickTimes(5);
    Assertions.assertFalse(this.runner.commands().contains("after"));

    this.service.resume();
    this.tickTimes(1);

    Assertions.assertEquals(1, this.runner.callOf("after").tick());
    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
  }

  @Test
  @DisplayName("Cancel ends a paused timeline and tears it down")
  void cancelEndsAPausedTimeline() {
    this.start(
        timeline(
            track(
                "camera",
                command(CameraPlayCommandHandler.COMMAND),
                new TimelineEntry.WaitTicks(9))));
    this.tickTimes(1);
    this.service.pause();

    Assertions.assertTrue(this.service.cancel());

    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());
    Assertions.assertFalse(this.service.resume());
    Assertions.assertEquals(
        List.of(
            CameraPlayCommandHandler.COMMAND,
            CameraReleaseCommandHandler.COMMAND,
            ReleaseAllAction.COMMAND),
        this.runner.commands());
  }

  @Test
  @DisplayName("Session close, a failed run and the toolkit stopping also end a paused timeline")
  void lifecycleEndsAPausedTimeline() {
    Timeline timeline = timeline(track("a", new TimelineEntry.WaitTicks(9)));
    this.start(timeline);
    this.service.pause();
    this.service.sessionClosed(OWNER_SESSION);
    Assertions.assertEquals(TimelineService.SESSION_CLOSED, this.status().detail());

    this.start(timeline);
    this.service.pause();
    this.service.runEnded(runOf(OWNER_SESSION), RunStatus.FAIL);
    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());

    this.start(timeline);
    this.service.pause();
    this.service.toolkitStopping();
    Assertions.assertEquals(TimelineService.TOOLKIT_STOPPING, this.status().detail());
  }

  @Test
  @DisplayName("A second start is refused while a timeline is paused")
  void secondStartIsRefusedWhilePaused() {
    Timeline timeline = timeline(track("a", new TimelineEntry.WaitTicks(2)));
    this.start(timeline);
    this.service.pause();

    IllegalStateException refused =
        Assertions.assertThrows(IllegalStateException.class, () -> this.start(timeline));

    Assertions.assertTrue(refused.getMessage().contains("paused"), refused.getMessage());
    Assertions.assertEquals(1, this.status().timelineId());
  }

  @Test
  @DisplayName("A throwing world check fails the timeline as INTERNAL and frees the next start")
  void throwingWorldCheckFailsInternally() {
    TimelineService brokenWorld =
        new TimelineService(
            this.runner,
            () -> {
              throw new IllegalStateException("No level.");
            },
            () -> 0L);
    Timeline timeline = timeline(track("a", command("never")));
    brokenWorld.start(contextOf(OWNER_SESSION), timeline);

    Assertions.assertDoesNotThrow(brokenWorld::clientTick);

    Assertions.assertEquals(TimelineState.FAILED, brokenWorld.status().state());
    Assertions.assertEquals(ApiErrorCode.INTERNAL, brokenWorld.status().failure().code());
    Assertions.assertEquals("No level.", brokenWorld.status().failure().message());
    Assertions.assertEquals(List.of(ReleaseAllAction.COMMAND), this.runner.commands());
    Assertions.assertDoesNotThrow(() -> brokenWorld.start(contextOf(OWNER_SESSION), timeline));
  }

  @Test
  @DisplayName("A future completing exceptionally or cancelled fails the entry as INTERNAL")
  void brokenFuturesFailInternally() {
    CompletableFuture<CommandResult> broken = new CompletableFuture<>();
    CompletableFuture<CommandResult> cancelled = new CompletableFuture<>();
    this.runner.answer("broken", () -> CommandResult.deferred(broken));
    this.runner.answer("cancelled", () -> CommandResult.deferred(cancelled));
    this.start(
        timeline(
            track(
                "a",
                new TimelineEntry.Command("broken", new JsonObject(), false, true),
                command("cancelled"))));
    this.tickTimes(1);

    broken.completeExceptionally(new IllegalStateException("Lost."));
    this.tickTimes(1);
    cancelled.cancel(false);
    this.tickTimes(1);

    Assertions.assertEquals(
        ApiErrorCode.INTERNAL, this.status().tracks().get(0).entryErrors().get(0).code());
    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(ApiErrorCode.INTERNAL, this.status().failure().code());
    Assertions.assertEquals("cancelled", this.status().failure().command());
  }

  @Test
  @DisplayName("A command answering without a result fails as INTERNAL instead of looping")
  void missingResultsFailInternally() {
    this.runner.answer("nothing", () -> null);
    this.runner.answer("noFuture", () -> CommandResult.deferred(null));
    this.runner.answer(
        "emptyFuture", () -> CommandResult.deferred(CompletableFuture.completedFuture(null)));
    this.start(
        timeline(
            track(
                "a",
                new TimelineEntry.Command("nothing", new JsonObject(), false, true),
                new TimelineEntry.Command("emptyFuture", new JsonObject(), false, true),
                command("noFuture"))));

    Assertions.assertTimeoutPreemptively(Duration.ofSeconds(5), () -> this.tickTimes(1));

    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals("noFuture", this.status().failure().command());
    Assertions.assertEquals(TimelinePlayback.NO_RESULT, this.status().failure().message());
    Assertions.assertTrue(
        this.status().tracks().get(0).entryErrors().subList(0, 2).stream()
            .allMatch(error -> error.message().equals(TimelinePlayback.NO_RESULT)));
    Assertions.assertEquals(
        List.of("nothing", "emptyFuture", "noFuture", ReleaseAllAction.COMMAND),
        this.runner.commands());
  }

  @Test
  @DisplayName("A failing teardown command is only logged")
  void failingTeardownIsOnlyLogged() {
    this.runner.answer(
        ReleaseAllAction.COMMAND,
        () -> {
          throw new IllegalStateException("No input.");
        });
    this.runner.answer(
        CameraReleaseCommandHandler.COMMAND, () -> failedWith(ApiErrorCode.CAPABILITY_UNAVAILABLE));
    this.start(
        timeline(
            track(
                "camera",
                command(CameraPlayCommandHandler.COMMAND),
                new TimelineEntry.WaitTicks(9))));
    this.tickTimes(1);

    Assertions.assertTrue(Assertions.assertDoesNotThrow(this.service::cancel));
    Assertions.assertEquals(TimelineState.CANCELLED, this.status().state());
  }

  @Test
  @DisplayName("marker is sent on tick 0 beside the tracks and holds completion until it answers")
  void markerIsSentOnTickZero() {
    CompletableFuture<CommandResult> marked = new CompletableFuture<>();
    this.runner.answer(RecordingMarkerCommandHandler.COMMAND, () -> CommandResult.deferred(marked));
    this.start(recordedTimeline("intro", false, track("a", command("first"))));

    this.tickTimes(3);
    Assertions.assertEquals(TimelineState.RUNNING, this.status().state());
    Assertions.assertNull(this.status().marker());

    marked.complete(CommandResult.ok(jsonOf("{\"label\":\"intro\",\"timecode\":\"00:00:01\"}")));
    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertEquals(
        List.of(RecordingMarkerCommandHandler.COMMAND, "first"), this.runner.commands());
    Assertions.assertEquals(0, this.runner.callOf(RecordingMarkerCommandHandler.COMMAND).tick());
    Assertions.assertEquals(0, this.runner.callOf("first").tick());
    Assertions.assertEquals(
        "intro",
        this.runner
            .callOf(RecordingMarkerCommandHandler.COMMAND)
            .params()
            .get("label")
            .getAsString());
    Assertions.assertEquals(
        "00:00:01", this.status().marker().getAsJsonObject().get("timecode").getAsString());
  }

  @Test
  @DisplayName("A refused marker fails the timeline with recording.marker as command")
  void refusedMarkerFailsTheTimeline() {
    this.runner.answer(
        RecordingMarkerCommandHandler.COMMAND, () -> failedWith(ApiErrorCode.INVALID_PARAMS));
    this.start(recordedTimeline("intro", false, track("a", new TimelineEntry.WaitTicks(5))));

    this.tickTimes(1);

    TimelineFailure failure = this.status().failure();
    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(RecordingMarkerCommandHandler.COMMAND, failure.command());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, failure.code());
    Assertions.assertNull(failure.trackId());
  }

  @Test
  @DisplayName("startRecording holds tick 0 in starting until the recording is active")
  void startRecordingHoldsTickZero() {
    CompletableFuture<CommandResult> recording = new CompletableFuture<>();
    this.runner.answer(
        RecordingStartCommandHandler.COMMAND, () -> CommandResult.deferred(recording));
    this.start(recordedTimeline("intro", true, track("a", command("first"))));

    this.tickTimes(3);
    Assertions.assertEquals(TimelineState.STARTING, this.status().state());
    Assertions.assertEquals(0, this.status().elapsedTicks());
    Assertions.assertEquals(List.of(RecordingStartCommandHandler.COMMAND), this.runner.commands());

    recording.complete(CommandResult.ok(jsonOf("{\"state\":\"active\"}")));
    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertEquals(
        List.of(
            RecordingStartCommandHandler.COMMAND, RecordingMarkerCommandHandler.COMMAND, "first"),
        this.runner.commands());
    Assertions.assertEquals(0, this.runner.callOf("first").tick());
  }

  @Test
  @DisplayName("A refused recording start fails the timeline before tick 0")
  void refusedRecordingStartFailsTheTimeline() {
    this.runner.answer(
        RecordingStartCommandHandler.COMMAND, () -> failedWith(ApiErrorCode.INVALID_PARAMS));
    this.start(recordedTimeline(null, true, track("a", command("first"))));

    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(
        RecordingStartCommandHandler.COMMAND, this.status().failure().command());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.status().failure().code());
    Assertions.assertFalse(this.runner.commands().contains("first"));
  }

  @Test
  @DisplayName("A recording that is not active fails the timeline before tick 0")
  void inactiveRecordingFailsTheTimeline() {
    this.runner.answer(
        RecordingStartCommandHandler.COMMAND,
        () -> CommandResult.ok(jsonOf("{\"state\":\"idle\",\"detail\":\"No OBS.\"}")));
    this.start(recordedTimeline(null, true, track("a", command("first"))));

    this.tickTimes(1);

    TimelineFailure failure = this.status().failure();
    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, failure.code());
    Assertions.assertTrue(failure.message().contains("No OBS."), failure.message());
    Assertions.assertFalse(this.runner.commands().contains("first"));
  }

  @Test
  @DisplayName("await answers at once without a timeline and after it ended")
  void awaitAnswersAtOnceWithoutAnActiveTimeline() {
    JsonObject none =
        Assertions.assertInstanceOf(CommandResult.Ok.class, this.service.await(1000))
            .result()
            .getAsJsonObject();
    Assertions.assertTrue(none.get(TimelineResponses.FIELD_TIMELINE).isJsonNull());

    this.start(timeline(track("a", command("first"))));
    this.tickTimes(1);

    Assertions.assertEquals(
        "completed",
        TimelineCommandHandlersTest.stateOf(
            Assertions.assertInstanceOf(CommandResult.Ok.class, this.service.await(1000))
                .result()
                .getAsJsonObject()));
  }

  @Test
  @DisplayName("await answers when the timeline completes, fails or is cancelled")
  void awaitAnswersWhenTheTimelineEnds() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(3))));
    CompletableFuture<CommandResult> completion = this.await(1000);
    this.tickTimes(2);
    Assertions.assertFalse(completion.isDone());
    this.tickTimes(3);
    Assertions.assertEquals("completed", awaitedStateOf(completion));

    this.runner.answer("bad", () -> failedWith(ApiErrorCode.ASSERTION_FAILED));
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(2), command("bad"))));
    CompletableFuture<CommandResult> failure = this.await(1000);
    this.tickTimes(4);
    Assertions.assertEquals("failed", awaitedStateOf(failure));

    this.start(timeline(track("a", new TimelineEntry.WaitTicks(9))));
    this.service.pause();
    CompletableFuture<CommandResult> cancellation = this.await(1000);
    this.service.cancel();
    Assertions.assertEquals("cancelled", awaitedStateOf(cancellation));
  }

  @Test
  @DisplayName("await times out while the world is paused and leaves the timeline running")
  void awaitTimesOutWithoutEndingTheTimeline() {
    this.start(timeline(track("a", new TimelineEntry.WaitTicks(9))));
    CompletableFuture<CommandResult> waiting = this.await(100);
    this.worldTicking = false;
    this.nanoTime += 99_000_000L;
    this.service.clientTick();
    Assertions.assertFalse(waiting.isDone());

    this.nanoTime += 1_000_000L;
    this.service.clientTick();

    Assertions.assertEquals(
        ApiErrorCode.TIMEOUT,
        Assertions.assertInstanceOf(CommandResult.Failed.class, waiting.getNow(null))
            .error()
            .code());
    Assertions.assertEquals(TimelineState.RUNNING, this.status().state());
  }

  @Test
  @DisplayName("Render settings apply before the recording starts and reset once completed")
  void renderSettingsApplyBeforeTickZeroAndResetAfterwards() {
    CompletableFuture<CommandResult> settings = new CompletableFuture<>();
    this.runner.answer(RenderSettingsService.SET_COMMAND, () -> CommandResult.deferred(settings));
    this.runner.answer(
        RecordingStartCommandHandler.COMMAND,
        () -> CommandResult.ok(jsonOf("{\"state\":\"active\"}")));
    this.start(
        presentedTimeline(
            "{\"chat\":true,\"hud\":false}", true, true, track("a", command("first"))));

    this.tickTimes(2);
    Assertions.assertEquals(
        List.of(ChatClearCommandHandler.COMMAND, RenderSettingsService.SET_COMMAND),
        this.runner.commands());
    Assertions.assertEquals(
        jsonOf("{\"chat\":true,\"hud\":false}"),
        this.runner.callOf(RenderSettingsService.SET_COMMAND).params());

    settings.complete(CommandResult.ok(new JsonObject()));
    this.tickTimes(2);

    Assertions.assertEquals(TimelineState.COMPLETED, this.status().state());
    Assertions.assertEquals(
        List.of(
            ChatClearCommandHandler.COMMAND,
            RenderSettingsService.SET_COMMAND,
            RecordingStartCommandHandler.COMMAND,
            "first",
            RenderSettingsService.RESET_COMMAND),
        this.runner.commands());
    Assertions.assertEquals(
        jsonOf("{\"keys\":[\"chat\",\"hud\"]}"),
        this.runner.callOf(RenderSettingsService.RESET_COMMAND).params());
  }

  @Test
  @DisplayName("Refused render settings fail the timeline and reset what was sent")
  void refusedRenderSettingsFailTheTimeline() {
    this.runner.answer(
        RenderSettingsService.SET_COMMAND, () -> failedWith(ApiErrorCode.CAPABILITY_UNAVAILABLE));
    this.start(presentedTimeline("{\"chat\":false}", false, false, track("a", command("first"))));

    this.tickTimes(1);

    Assertions.assertEquals(TimelineState.FAILED, this.status().state());
    Assertions.assertEquals(RenderSettingsService.SET_COMMAND, this.status().failure().command());
    Assertions.assertFalse(this.runner.commands().contains("first"));
    Assertions.assertTrue(this.runner.commands().contains(RenderSettingsService.RESET_COMMAND));
  }

  @Test
  @DisplayName("A timeline without render settings never resets them")
  void timelineWithoutRenderSettingsLeavesThemAlone() {
    this.start(timeline(track("a", command("first"))));

    this.tickTimes(1);
    this.service.cancel();

    Assertions.assertFalse(this.runner.commands().contains(RenderSettingsService.SET_COMMAND));
    Assertions.assertFalse(this.runner.commands().contains(RenderSettingsService.RESET_COMMAND));
  }
}
