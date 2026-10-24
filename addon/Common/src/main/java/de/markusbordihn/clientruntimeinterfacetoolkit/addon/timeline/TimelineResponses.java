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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrackStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import java.util.List;

final class TimelineResponses {

  static final String FIELD_TIMELINE = "timeline";
  static final String FIELD_TIMELINE_ID = "timelineId";
  static final String FIELD_NAME = "name";
  static final String FIELD_STATE = "state";
  static final String FIELD_ELAPSED_TICKS = "elapsedTicks";
  static final String FIELD_COMPLETED_ENTRIES = "completedEntries";
  static final String FIELD_PROGRESS_PERCENT = "progressPercent";
  static final String FIELD_DETAIL = "detail";
  static final String FIELD_TRACKS = "tracks";
  static final String FIELD_ID = "id";
  static final String FIELD_ENTRY_INDEX = "entryIndex";
  static final String FIELD_ENTRY_COUNT = "entryCount";
  static final String FIELD_FINISHED = "finished";
  static final String FIELD_ENTRY_TICKS = "entryTicks";
  static final String FIELD_ENTRY_MILLIS = "entryMillis";
  static final String FIELD_ENTRY_RESULTS = "entryResults";
  static final String FIELD_ENTRY_ERRORS = "entryErrors";
  static final String FIELD_FAILURE = "failure";
  static final String FIELD_MARKER = "marker";
  static final String FIELD_TRACK = "track";
  static final String FIELD_COMMAND = "command";
  static final String FIELD_CODE = "code";
  static final String FIELD_MESSAGE = "message";
  static final String FIELD_DATA = "data";

  static final FieldContract TIMELINE_FIELD =
      of(FIELD_TIMELINE, OBJECT)
          .orNull()
          .noting(
              "The last timeline started as timelineId, name, state (starting, running,"
                  + " paused, completed, cancelled or failed), elapsedTicks, entryCount and"
                  + " completedEntries over all tracks, progressPercent, the share of completed"
                  + " entries rounded down, detail with the reason it ended, tracks and failure;"
                  + " kept until the next start. Each track has id, entryIndex,"
                  + " entryCount, finished, entryTicks and entryMillis, the tick and the"
                  + " milliseconds since tick 0 each entry started at, null before it started,"
                  + " entryResults, the result of each entry with keepResult, and entryErrors,"
                  + " the code, message and data of each failed entry with continueOnFailure,"
                  + " null otherwise. failure is null or has track, entryIndex, command, code and"
                  + " message. marker is the result of the marker parameter with its label and"
                  + " timecode, null until it answered.");

  private TimelineResponses() {}

  static JsonObject result(TimelineStatus status) {
    JsonObject result = new JsonObject();
    result.add(FIELD_TIMELINE, status == null ? null : timelineOf(status));

    return result;
  }

  private static JsonObject timelineOf(TimelineStatus status) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_TIMELINE_ID, status.timelineId());
    result.addProperty(FIELD_NAME, status.name());
    result.addProperty(FIELD_STATE, status.state().wireName());
    result.addProperty(FIELD_ELAPSED_TICKS, status.elapsedTicks());
    int entryCount = status.tracks().stream().mapToInt(TimelineTrackStatus::entryCount).sum();
    int completedEntries =
        status.tracks().stream().mapToInt(TimelineTrackStatus::entryIndex).sum();
    result.addProperty(FIELD_ENTRY_COUNT, entryCount);
    result.addProperty(FIELD_COMPLETED_ENTRIES, completedEntries);
    result.addProperty(FIELD_PROGRESS_PERCENT, completedEntries * 100 / entryCount);
    result.addProperty(FIELD_DETAIL, status.detail());
    JsonArray tracks = new JsonArray();
    status.tracks().forEach(track -> tracks.add(trackOf(track)));
    result.add(FIELD_TRACKS, tracks);
    result.add(FIELD_FAILURE, status.failure() == null ? null : failureOf(status.failure()));
    result.add(FIELD_MARKER, status.marker() == null ? null : status.marker().deepCopy());

    return result;
  }

  private static JsonObject trackOf(TimelineTrackStatus track) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_ID, track.id());
    result.addProperty(FIELD_ENTRY_INDEX, track.entryIndex());
    result.addProperty(FIELD_ENTRY_COUNT, track.entryCount());
    result.addProperty(FIELD_FINISHED, track.finished());
    result.add(FIELD_ENTRY_TICKS, startsOf(track.entryTicks()));
    result.add(FIELD_ENTRY_MILLIS, startsOf(track.entryMillis()));
    JsonArray entryResults = new JsonArray();
    track.entryResults().forEach(entryResults::add);
    result.add(FIELD_ENTRY_RESULTS, entryResults);
    JsonArray entryErrors = new JsonArray();
    track.entryErrors().forEach(error -> entryErrors.add(error == null ? null : errorOf(error)));
    result.add(FIELD_ENTRY_ERRORS, entryErrors);

    return result;
  }

  private static JsonArray startsOf(List<Long> starts) {
    JsonArray result = new JsonArray();
    starts.forEach(result::add);

    return result;
  }

  private static JsonObject errorOf(ApiError error) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_CODE, error.code().name());
    result.addProperty(FIELD_MESSAGE, error.message());
    result.add(FIELD_DATA, error.data() == null ? null : error.data().deepCopy());

    return result;
  }

  private static JsonObject failureOf(TimelineFailure failure) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_TRACK, failure.trackId());
    result.addProperty(FIELD_ENTRY_INDEX, failure.entryIndex());
    result.addProperty(FIELD_COMMAND, failure.command());
    result.addProperty(FIELD_CODE, failure.code().name());
    result.addProperty(FIELD_MESSAGE, failure.message());

    return result;
  }
}
