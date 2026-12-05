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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.POLICY_DENIED;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.ARRAY;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineChat;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrack;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.ChatClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import java.util.Objects;

public final class TimelineStartCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".timeline.start";

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Runs tracks of commands and waits side by side on one tick clock and answers once"
                  + " the timeline was accepted. The clock stops while the game is paused.")
          .withParams(
              of(TimelineParser.PARAM_TRACKS, ARRAY)
                  .optional()
                  .noting(
                      "1 to "
                          + Timeline.MAXIMUM_TRACKS
                          + " tracks, each an id matching "
                          + TimelineTrack.ID_PATTERN.pattern()
                          + " and 1 to "
                          + TimelineTrack.MAXIMUM_ENTRIES
                          + " entries, "
                          + Timeline.MAXIMUM_ENTRIES
                          + " over all tracks. An entry holds command with optional params,"
                          + " waitTicks, atTick, or waitUntil with all or any and optional"
                          + " timeoutMillis. command and waitUntil entries take keepResult to"
                          + " report their result and continueOnFailure to go on after an error."
                          + " Required unless file is given."),
              of(TimelineParser.PARAM_FILE, STRING)
                  .optional()
                  .noting(
                      "A file name matching "
                          + TimelineParser.FILE_NAME_PATTERN.pattern()
                          + " in the timelines folder of the toolkit configuration, without .json,"
                          + " holding name and tracks. Required unless tracks is given."),
              of(TimelineParser.PARAM_NAME, STRING)
                  .optional()
                  .noting(
                      "Up to "
                          + Timeline.MAXIMUM_NAME_LENGTH
                          + " characters; a file falls back to its own name, then to the file"
                          + " name."),
              of(TimelineParser.PARAM_MARKER, STRING)
                  .optional()
                  .noting(
                      "A label of up to "
                          + RecordingMarkerCommandHandler.MAXIMUM_LABEL_LENGTH
                          + " characters, sent as "
                          + RecordingMarkerCommandHandler.COMMAND
                          + " on tick 0 without holding the tracks; the timeline fails if it is"
                          + " refused, e.g. while nothing records."),
              of(TimelineParser.PARAM_START_RECORDING, BOOLEAN)
                  .optional()
                  .noting(
                      "true sends "
                          + RecordingStartCommandHandler.COMMAND
                          + " first and holds tick 0 in state starting until the recording is"
                          + " active; needs an active run. cancel does not stop the recording."),
              of(TimelineParser.PARAM_RENDER_SETTINGS, OBJECT)
                  .optional()
                  .noting(
                      "Settings as for "
                          + RenderSettingsService.SET_COMMAND
                          + ", applied before tick 0 and before startRecording, and reset with "
                          + RenderSettingsService.RESET_COMMAND
                          + " once the timeline ends. Given here, renderSettings and chat replace"
                          + " those of the file."),
              of(TimelineParser.PARAM_CHAT, STRING)
                  .optional()
                  .allowing(TimelineChat.class)
                  .noting(
                      "Short for the chat render setting; shownClean sends "
                          + ChatClearCommandHandler.COMMAND
                          + " first, so no message from before the timeline shows."))
          .withResult(TimelineResponses.TIMELINE_FIELD)
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  private final TimelineService timelineService;
  private final TimelineParser timelineParser;

  public TimelineStartCommandHandler(
      TimelineService timelineService, TimelineParser timelineParser) {
    this.timelineService = Objects.requireNonNull(timelineService, "timelineService");
    this.timelineParser = Objects.requireNonNull(timelineParser, "timelineParser");
  }

  @Override
  public Capability capability() {
    return TimelineService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    Timeline timeline = this.timelineParser.parse(params);
    TimelineStatus status;
    try {
      status = this.timelineService.start(context, timeline);
    } catch (IllegalStateException e) {
      return CommandResult.failed(ApiError.policyDenied(e.getMessage()));
    }

    return CommandResult.ok(TimelineResponses.result(status));
  }
}
