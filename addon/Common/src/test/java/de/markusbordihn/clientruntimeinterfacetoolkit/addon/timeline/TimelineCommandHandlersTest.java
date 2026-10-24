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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TimelineCommandHandlersTest {

  private static final String TIMELINE =
      "{\"name\":\"demo\",\"tracks\":[{\"id\":\"actor\",\"entries\":["
          + "{\"command\":\"recording.marker\",\"params\":{\"label\":\"go\"}},"
          + "{\"waitTicks\":20}]}]}";

  private final FakeCommandRunner runner = new FakeCommandRunner();
  private final TimelineService service =
      new TimelineService(this.runner, () -> true, () -> 0L);
  private final CommandContext context = TimelineServiceTest.contextOf("s1");

  @TempDir Path timelineDirectory;

  private static JsonObject paramsOf(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }

  private static JsonObject resultOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Ok.class, result).result().getAsJsonObject();
  }

  private CommandResult start(String json) {
    return new TimelineStartCommandHandler(
            this.service, new TimelineParser(this.timelineDirectory, 30_000))
        .handle(this.context, paramsOf(json));
  }

  private JsonObject get() {
    return resultOf(new TimelineStateCommandHandler(this.service).handle(this.context, null));
  }

  private JsonObject cancel() {
    return resultOf(new TimelineCancelCommandHandler(this.service).handle(this.context, null));
  }

  private JsonObject pause() {
    return resultOf(new TimelinePauseCommandHandler(this.service).handle(this.context, null));
  }

  private JsonObject resume() {
    return resultOf(new TimelineResumeCommandHandler(this.service).handle(this.context, null));
  }

  private CommandResult await(String json) {
    return new TimelineAwaitCommandHandler(this.service, 30_000)
        .handle(this.context, paramsOf(json));
  }

  static String stateOf(JsonObject result) {
    return result
        .getAsJsonObject(TimelineResponses.FIELD_TIMELINE)
        .get(TimelineResponses.FIELD_STATE)
        .getAsString();
  }

  @Test
  @DisplayName("get reports null before the first start")
  void getBeforeStartIsNull() {
    Assertions.assertTrue(this.get().get(TimelineResponses.FIELD_TIMELINE).isJsonNull());
  }

  @Test
  @DisplayName("start answers with the running timeline and get follows its progress")
  void startReportsTheRunningTimeline() {
    JsonObject started =
        resultOf(this.start(TIMELINE)).getAsJsonObject(TimelineResponses.FIELD_TIMELINE);
    this.service.clientTick();
    JsonObject track =
        this.get()
            .getAsJsonObject(TimelineResponses.FIELD_TIMELINE)
            .getAsJsonArray(TimelineResponses.FIELD_TRACKS)
            .get(0)
            .getAsJsonObject();

    Assertions.assertEquals(1, started.get(TimelineResponses.FIELD_TIMELINE_ID).getAsLong());
    Assertions.assertEquals("demo", started.get(TimelineResponses.FIELD_NAME).getAsString());
    Assertions.assertEquals("running", started.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertTrue(started.get(TimelineResponses.FIELD_FAILURE).isJsonNull());
    Assertions.assertEquals("actor", track.get(TimelineResponses.FIELD_ID).getAsString());
    Assertions.assertEquals(1, track.get(TimelineResponses.FIELD_ENTRY_INDEX).getAsInt());
    Assertions.assertEquals(2, track.get(TimelineResponses.FIELD_ENTRY_COUNT).getAsInt());
    Assertions.assertEquals(
        "[0,0]", track.getAsJsonArray(TimelineResponses.FIELD_ENTRY_TICKS).toString());
    Assertions.assertEquals(
        "go", this.runner.callOf("recording.marker").params().get("label").getAsString());
  }

  @Test
  @DisplayName("get reports kept results and continued errors per entry")
  void getReportsEntryResultsAndErrors() {
    this.runner.answer(
        "bad",
        () -> CommandResult.failed(new ApiError(ApiErrorCode.ASSERTION_FAILED, "No.", null)));
    this.start(
        "{\"tracks\":[{\"id\":\"a\",\"entries\":["
            + "{\"command\":\"recording.marker\",\"keepResult\":true},"
            + "{\"command\":\"bad\",\"continueOnFailure\":true}]}]}");
    this.service.clientTick();

    JsonObject track =
        this.get()
            .getAsJsonObject(TimelineResponses.FIELD_TIMELINE)
            .getAsJsonArray(TimelineResponses.FIELD_TRACKS)
            .get(0)
            .getAsJsonObject();

    Assertions.assertEquals(
        "[{},null]", track.getAsJsonArray(TimelineResponses.FIELD_ENTRY_RESULTS).toString());
    Assertions.assertEquals(
        "[null,{\"code\":\"ASSERTION_FAILED\",\"message\":\"No.\",\"data\":null}]",
        track.getAsJsonArray(TimelineResponses.FIELD_ENTRY_ERRORS).toString());
  }

  @Test
  @DisplayName("start refuses invalid params and a second timeline while one runs")
  void startRefusesInvalidAndConcurrentTimelines() {
    Assertions.assertThrows(InvalidParameterException.class, () -> this.start("{}"));
    this.start(TIMELINE);

    CommandResult second = this.start(TIMELINE);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, second).error().code());
  }

  @Test
  @DisplayName("cancel reports whether a timeline was running")
  void cancelReportsWhetherItStoppedOne() {
    Assertions.assertFalse(
        this.cancel().get(TimelineCancelCommandHandler.FIELD_CANCELLED).getAsBoolean());
    this.start(TIMELINE);

    JsonObject cancelled = this.cancel();

    Assertions.assertTrue(
        cancelled.get(TimelineCancelCommandHandler.FIELD_CANCELLED).getAsBoolean());
    Assertions.assertEquals(
        "cancelled",
        cancelled
            .getAsJsonObject(TimelineResponses.FIELD_TIMELINE)
            .get(TimelineResponses.FIELD_STATE)
            .getAsString());
  }

  @Test
  @DisplayName("pause and resume report whether they changed the timeline")
  void pauseAndResumeReportTheirEffect() {
    Assertions.assertFalse(
        this.pause().get(TimelinePauseCommandHandler.FIELD_PAUSED).getAsBoolean());
    Assertions.assertTrue(this.pause().get(TimelineResponses.FIELD_TIMELINE).isJsonNull());
    this.start(TIMELINE);

    JsonObject paused = this.pause();
    JsonObject pausedAgain = this.pause();
    JsonObject resumed = this.resume();
    JsonObject resumedAgain = this.resume();

    Assertions.assertTrue(paused.get(TimelinePauseCommandHandler.FIELD_PAUSED).getAsBoolean());
    Assertions.assertEquals("paused", stateOf(paused));
    Assertions.assertFalse(
        pausedAgain.get(TimelinePauseCommandHandler.FIELD_PAUSED).getAsBoolean());
    Assertions.assertTrue(resumed.get(TimelineResumeCommandHandler.FIELD_RESUMED).getAsBoolean());
    Assertions.assertEquals("running", stateOf(resumed));
    Assertions.assertFalse(
        resumedAgain.get(TimelineResumeCommandHandler.FIELD_RESUMED).getAsBoolean());
  }

  @Test
  @DisplayName("A paused timeline can be cancelled and a new one started after it")
  void pausedTimelineCanBeCancelled() {
    this.start(TIMELINE);
    this.pause();

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        Assertions.assertInstanceOf(CommandResult.Failed.class, this.start(TIMELINE))
            .error()
            .code());
    Assertions.assertEquals("cancelled", stateOf(this.cancel()));
    Assertions.assertEquals("running", stateOf(resultOf(this.start(TIMELINE))));
  }

  @Test
  @DisplayName("get reports entry count, completed entries and progress over all tracks")
  void getReportsProgress() {
    this.start(
        "{\"tracks\":["
            + "{\"id\":\"a\",\"entries\":[{\"command\":\"recording.marker\"},{\"waitTicks\":4}]},"
            + "{\"id\":\"b\",\"entries\":[{\"waitTicks\":1},{\"waitTicks\":1},{\"waitTicks\":1}]}"
            + "]}");

    JsonObject before = this.get().getAsJsonObject(TimelineResponses.FIELD_TIMELINE);
    this.service.clientTick();
    this.service.clientTick();
    JsonObject during = this.get().getAsJsonObject(TimelineResponses.FIELD_TIMELINE);
    for (int i = 0; i < 10; i++) {
      this.service.clientTick();
    }
    JsonObject after = this.get().getAsJsonObject(TimelineResponses.FIELD_TIMELINE);

    Assertions.assertEquals(5, before.get(TimelineResponses.FIELD_ENTRY_COUNT).getAsInt());
    Assertions.assertEquals(0, before.get(TimelineResponses.FIELD_COMPLETED_ENTRIES).getAsInt());
    Assertions.assertEquals(0, before.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
    Assertions.assertEquals(2, during.get(TimelineResponses.FIELD_COMPLETED_ENTRIES).getAsInt());
    Assertions.assertEquals(40, during.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
    Assertions.assertEquals("completed", after.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(5, after.get(TimelineResponses.FIELD_COMPLETED_ENTRIES).getAsInt());
    Assertions.assertEquals(100, after.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
  }

  @Test
  @DisplayName("A failed timeline reports its failure and the progress it reached")
  void getReportsFailure() {
    this.runner.answer(
        "bad", () -> CommandResult.failed(new ApiError(ApiErrorCode.TIMEOUT, "Late.", null)));
    this.start(
        "{\"tracks\":[{\"id\":\"a\",\"entries\":["
            + "{\"command\":\"recording.marker\"},{\"command\":\"bad\"},{\"waitTicks\":1}]}]}");

    this.service.clientTick();
    JsonObject timeline = this.get().getAsJsonObject(TimelineResponses.FIELD_TIMELINE);
    JsonObject failure = timeline.getAsJsonObject(TimelineResponses.FIELD_FAILURE);

    Assertions.assertEquals("failed", timeline.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals("Late.", timeline.get(TimelineResponses.FIELD_DETAIL).getAsString());
    Assertions.assertEquals(33, timeline.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
    Assertions.assertEquals("a", failure.get(TimelineResponses.FIELD_TRACK).getAsString());
    Assertions.assertEquals(1, failure.get(TimelineResponses.FIELD_ENTRY_INDEX).getAsInt());
    Assertions.assertEquals("bad", failure.get(TimelineResponses.FIELD_COMMAND).getAsString());
    Assertions.assertEquals("TIMEOUT", failure.get(TimelineResponses.FIELD_CODE).getAsString());
  }

  @Test
  @DisplayName("Every timeline command is declared under the timeline capability")
  void contractsBelongToTheTimelineCapability() {
    Assertions.assertEquals(
        TimelineService.CAPABILITY, new TimelinePauseCommandHandler(this.service).capability());
    Assertions.assertEquals(
        TimelineService.CAPABILITY, new TimelineResumeCommandHandler(this.service).capability());
    Assertions.assertEquals("addon.timeline.pause", TimelinePauseCommandHandler.CONTRACT.command());
    Assertions.assertEquals(
        "addon.timeline.resume", TimelineResumeCommandHandler.CONTRACT.command());
  }

  @Test
  @DisplayName("await answers at once with null before the first start")
  void awaitBeforeStartIsNull() {
    Assertions.assertTrue(
        resultOf(this.await("{}")).get(TimelineResponses.FIELD_TIMELINE).isJsonNull());
  }

  @Test
  @DisplayName("await refuses a timeoutMillis outside 1 to the wait limit")
  void awaitRefusesAnInvalidTimeout() {
    Assertions.assertThrows(
        InvalidParameterException.class, () -> this.await("{\"timeoutMillis\":0}"));
    Assertions.assertThrows(
        InvalidParameterException.class, () -> this.await("{\"timeoutMillis\":30001}"));
  }
}
