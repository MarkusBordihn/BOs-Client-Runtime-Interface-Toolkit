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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineChat;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineEntry;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrack;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldJoinCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldOpenCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsSetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.SessionLabelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class TimelineParser {

  static final String PARAM_NAME = "name";
  static final String PARAM_TRACKS = "tracks";
  static final String PARAM_FILE = "file";
  static final String PARAM_MARKER = "marker";
  static final String PARAM_START_RECORDING = "startRecording";
  static final String PARAM_RENDER_SETTINGS = "renderSettings";
  static final String PARAM_CHAT = "chat";
  static final String FIELD_ID = "id";
  static final String FIELD_ENTRIES = "entries";
  static final String FIELD_COMMAND = "command";
  static final String FIELD_PARAMS = "params";
  static final String FIELD_WAIT_TICKS = "waitTicks";
  static final String FIELD_AT_TICK = "atTick";
  static final String FIELD_WAIT_UNTIL = "waitUntil";
  static final String FIELD_TIMEOUT_MILLIS = "timeoutMillis";
  static final String FIELD_KEEP_RESULT = "keepResult";
  static final String FIELD_CONTINUE_ON_FAILURE = "continueOnFailure";
  static final Pattern FILE_NAME_PATTERN = Pattern.compile("[a-z0-9_-]{1,64}");
  static final long MAXIMUM_FILE_BYTES = 1024L * 1024L;
  static final int MAXIMUM_NESTING_DEPTH = 64;
  static final String TIMELINE_COMMAND_PREFIX =
      ToolkitAddonExtension.COMMAND_PREFIX + ".timeline.";
  static final Set<String> REFUSED_COMMANDS =
      Set.of(
          WaitCommandHandler.COMMAND,
          RunBeginCommandHandler.COMMAND,
          RunEndCommandHandler.COMMAND,
          SessionLabelCommandHandler.COMMAND,
          SessionRotateCommandHandler.COMMAND,
          EventSubscribeCommandHandler.COMMAND,
          EventUnsubscribeCommandHandler.COMMAND,
          CompanionSubscribeCommandHandler.COMMAND,
          BrowserPairCommandHandler.COMMAND,
          BrowserRevokeCommandHandler.COMMAND,
          WorldCreateCommandHandler.COMMAND,
          WorldOpenCommandHandler.COMMAND,
          WorldJoinCommandHandler.COMMAND,
          WorldLeaveCommandHandler.COMMAND,
          ClientQuitCommandHandler.COMMAND);
  private static final List<String> ENTRY_KINDS =
      List.of(FIELD_COMMAND, FIELD_WAIT_TICKS, FIELD_AT_TICK, FIELD_WAIT_UNTIL);
  private static final Map<String, Set<String>> OPTIONAL_FIELDS_BY_KIND =
      Map.of(
          FIELD_COMMAND,
          Set.of(FIELD_PARAMS, FIELD_KEEP_RESULT, FIELD_CONTINUE_ON_FAILURE),
          FIELD_WAIT_UNTIL,
          Set.of(FIELD_TIMEOUT_MILLIS, FIELD_KEEP_RESULT, FIELD_CONTINUE_ON_FAILURE));
  private static final Set<String> FILE_FIELDS =
      Set.of(PARAM_NAME, PARAM_TRACKS, PARAM_RENDER_SETTINGS, PARAM_CHAT);

  private final Path timelineDirectory;
  private final int maximumWaitMillis;

  public TimelineParser(Path timelineDirectory, int maximumWaitMillis) {
    this.timelineDirectory = Objects.requireNonNull(timelineDirectory, "timelineDirectory");
    this.maximumWaitMillis = maximumWaitMillis;
  }

  public Timeline parse(JsonObject params) {
    boolean fromFile = !Parameters.isAbsent(params, PARAM_FILE);
    if (fromFile == !Parameters.isAbsent(params, PARAM_TRACKS)) {
      throw new InvalidParameterException(
          "Exactly one of the parameters " + PARAM_TRACKS + " and " + PARAM_FILE + " is required.");
    }

    String name = Parameters.optionalText(params, PARAM_NAME, Timeline.MAXIMUM_NAME_LENGTH);
    String marker =
        Parameters.optionalText(
            params, PARAM_MARKER, RecordingMarkerCommandHandler.MAXIMUM_LABEL_LENGTH);
    boolean startRecording = Parameters.optionalFlag(params, PARAM_START_RECORDING, false);
    Presentation presentation = presentationOf(params);
    if (!fromFile) {
      requireNestingWithinLimit("Parameter " + PARAM_TRACKS, params.get(PARAM_TRACKS));
      return this.timelineOf(
          name, params.get(PARAM_TRACKS), marker, startRecording, presentation);
    }

    String fileName = Parameters.requiredString(params, PARAM_FILE);
    JsonObject content = this.contentOf(fileName);
    try {
      for (String field : content.keySet()) {
        if (!FILE_FIELDS.contains(field)) {
          throw new InvalidParameterException("The field " + field + " is unknown.");
        }
      }
      String fileTimelineName =
          Parameters.optionalText(content, PARAM_NAME, Timeline.MAXIMUM_NAME_LENGTH);
      if (Parameters.isAbsent(content, PARAM_TRACKS)) {
        throw new InvalidParameterException("The field " + PARAM_TRACKS + " is required.");
      }

      return this.timelineOf(
          Objects.requireNonNullElse(name, Objects.requireNonNullElse(fileTimelineName, fileName)),
          content.get(PARAM_TRACKS),
          marker,
          startRecording,
          presentation.renderSettings().size() == 0 ? presentationOf(content) : presentation);
    } catch (InvalidParameterException e) {
      throw new InvalidParameterException(
          "Timeline file " + fileName + ".json: " + e.getMessage());
    }
  }

  private JsonObject contentOf(String fileName) {
    if (!FILE_NAME_PATTERN.matcher(fileName).matches()) {
      throw new InvalidParameterException(
          "Parameter "
              + PARAM_FILE
              + " must match "
              + FILE_NAME_PATTERN.pattern()
              + " but was \""
              + fileName
              + "\".");
    }

    Path file = this.timelineDirectory.resolve(fileName + ".json");
    try {
      if (!Files.isRegularFile(file)) {
        throw new InvalidParameterException(
            "There is no timeline file " + fileName + ".json in the timelines folder.");
      }
      if (Files.size(file) > MAXIMUM_FILE_BYTES) {
        throw new InvalidParameterException(
            "Timeline file " + fileName + ".json is larger than " + MAXIMUM_FILE_BYTES + " bytes.");
      }
      JsonElement content = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
      if (!content.isJsonObject()) {
        throw new InvalidParameterException(
            "Timeline file " + fileName + ".json must hold a JSON object.");
      }

      requireNestingWithinLimit("Timeline file " + fileName + ".json", content);
      return content.getAsJsonObject();
    } catch (IOException e) {
      throw new InvalidParameterException(
          "Timeline file " + fileName + ".json could not be read: " + e.getMessage());
    } catch (JsonParseException e) {
      throw new InvalidParameterException(
          "Timeline file " + fileName + ".json is not valid JSON: " + e.getMessage());
    }
  }

  private static void requireNestingWithinLimit(String subject, JsonElement root) {
    Deque<NestedValue> pending = new ArrayDeque<>();
    pending.push(new NestedValue(root, 1));
    while (!pending.isEmpty()) {
      NestedValue nested = pending.pop();
      if (nested.depth() > MAXIMUM_NESTING_DEPTH) {
        throw new InvalidParameterException(
            subject + " is nested deeper than " + MAXIMUM_NESTING_DEPTH + " levels.");
      }
      int childDepth = nested.depth() + 1;
      if (nested.value().isJsonObject()) {
        nested
            .value()
            .getAsJsonObject()
            .entrySet()
            .forEach(member -> pending.push(new NestedValue(member.getValue(), childDepth)));
      } else if (nested.value().isJsonArray()) {
        nested
            .value()
            .getAsJsonArray()
            .forEach(element -> pending.push(new NestedValue(element, childDepth)));
      }
    }
  }

  private static Presentation presentationOf(JsonObject source) {
    JsonObject renderSettings =
        Parameters.isAbsent(source, PARAM_RENDER_SETTINGS)
            ? new JsonObject()
            : Parameters.objectOf(PARAM_RENDER_SETTINGS, source.get(PARAM_RENDER_SETTINGS))
                .deepCopy();
    TimelineChat chat = Parameters.boxedEnum(source, PARAM_CHAT, TimelineChat.class);
    String chatSetting = RenderSettingKey.CHAT.wireName();
    if (chat != null) {
      if (renderSettings.has(chatSetting)) {
        throw new InvalidParameterException(
            "Set the chat with "
                + PARAM_CHAT
                + " or with "
                + PARAM_RENDER_SETTINGS
                + "."
                + chatSetting
                + ", not both.");
      }
      renderSettings.addProperty(chatSetting, chat != TimelineChat.HIDDEN);
    }
    if (renderSettings.size() > 0) {
      try {
        RenderSettingsSetCommandHandler.settingsOf(renderSettings);
      } catch (InvalidParameterException e) {
        throw new InvalidParameterException(PARAM_RENDER_SETTINGS + ": " + e.getMessage());
      }
    }

    return new Presentation(renderSettings, chat == TimelineChat.SHOWN_CLEAN);
  }

  private Timeline timelineOf(
      String name,
      JsonElement value,
      String marker,
      boolean startRecording,
      Presentation presentation) {
    if (!value.isJsonArray()) {
      throw new InvalidParameterException(
          "Parameter " + PARAM_TRACKS + " must be an array of tracks.");
    }

    JsonArray trackValues = value.getAsJsonArray();
    List<TimelineTrack> tracks = new ArrayList<>(trackValues.size());
    for (int i = 0; i < trackValues.size(); i++) {
      tracks.add(this.trackOf(PARAM_TRACKS + "[" + i + "]", trackValues.get(i)));
    }

    return InvalidParameterException.rejecting(
        () ->
            new Timeline(
                name,
                tracks,
                marker,
                startRecording,
                presentation.renderSettings(),
                presentation.clearChat()));
  }

  private TimelineTrack trackOf(String subject, JsonElement value) {
    JsonObject track = Parameters.objectOf(subject, value);
    String id =
        Parameters.stringOf(
            subject + "." + FIELD_ID, Parameters.requiredField(subject, track, FIELD_ID));
    JsonElement entryValues = Parameters.requiredField(subject, track, FIELD_ENTRIES);
    if (!entryValues.isJsonArray()) {
      throw new InvalidParameterException(
          subject + "." + FIELD_ENTRIES + " must be an array of entries.");
    }

    JsonArray entryArray = entryValues.getAsJsonArray();
    List<TimelineEntry> entries = new ArrayList<>(entryArray.size());
    for (int i = 0; i < entryArray.size(); i++) {
      entries.add(this.entryOf(subject + "." + FIELD_ENTRIES + "[" + i + "]", entryArray.get(i)));
    }

    return InvalidParameterException.rejecting(() -> new TimelineTrack(id, entries));
  }

  private TimelineEntry entryOf(String subject, JsonElement value) {
    JsonObject entry = Parameters.objectOf(subject, value);
    List<String> kinds = ENTRY_KINDS.stream().filter(entry::has).toList();
    if (kinds.size() != 1) {
      throw new InvalidParameterException(
          subject + " needs exactly one of " + String.join(", ", ENTRY_KINDS) + ".");
    }

    String kind = kinds.get(0);
    for (String field : entry.keySet()) {
      if (!field.equals(kind)
          && !OPTIONAL_FIELDS_BY_KIND.getOrDefault(kind, Set.of()).contains(field)) {
        throw new InvalidParameterException(
            subject + " does not accept the field " + field + " next to " + kind + ".");
      }
    }

    return switch (kind) {
      case FIELD_COMMAND -> commandOf(subject, entry);
      case FIELD_WAIT_TICKS ->
          new TimelineEntry.WaitTicks(
              Parameters.requiredBoundedIntField(
                  subject, entry, FIELD_WAIT_TICKS, 1, Timeline.MAXIMUM_TICKS));
      case FIELD_AT_TICK ->
          new TimelineEntry.AtTick(
              Parameters.requiredBoundedIntField(
                  subject, entry, FIELD_AT_TICK, 0, Timeline.MAXIMUM_TICKS));
      default -> this.waitUntilOf(subject, entry);
    };
  }

  private static TimelineEntry commandOf(String subject, JsonObject entry) {
    String command =
        Parameters.stringOf(subject + "." + FIELD_COMMAND, entry.get(FIELD_COMMAND)).trim();
    if (command.isEmpty()) {
      throw new InvalidParameterException(subject + "." + FIELD_COMMAND + " must not be empty.");
    }
    if (command.equals(WaitCommandHandler.COMMAND)) {
      throw new InvalidParameterException(
          subject + " cannot run " + command + ", use a " + FIELD_WAIT_UNTIL + " entry instead.");
    }
    if (command.startsWith(TIMELINE_COMMAND_PREFIX) || REFUSED_COMMANDS.contains(command)) {
      throw new InvalidParameterException(subject + " cannot run " + command + " in a timeline.");
    }

    JsonObject commandParams =
        Parameters.isAbsent(entry, FIELD_PARAMS)
            ? null
            : Parameters.objectOf(subject + "." + FIELD_PARAMS, entry.get(FIELD_PARAMS));

    return new TimelineEntry.Command(
        command,
        commandParams,
        flagOf(subject, entry, FIELD_KEEP_RESULT),
        flagOf(subject, entry, FIELD_CONTINUE_ON_FAILURE));
  }

  private TimelineEntry waitUntilOf(String subject, JsonObject entry) {
    String conditionsSubject = subject + "." + FIELD_WAIT_UNTIL;
    JsonObject conditions = Parameters.objectOf(conditionsSubject, entry.get(FIELD_WAIT_UNTIL));
    try {
      ConditionParser.parse(conditions);
    } catch (InvalidParameterException e) {
      throw new InvalidParameterException(conditionsSubject + ": " + e.getMessage());
    }
    int timeoutMillis =
        Parameters.optionalBoundedIntField(
            subject,
            entry,
            FIELD_TIMEOUT_MILLIS,
            this.maximumWaitMillis,
            1,
            this.maximumWaitMillis);

    return new TimelineEntry.WaitUntil(
        conditions,
        timeoutMillis,
        flagOf(subject, entry, FIELD_KEEP_RESULT),
        flagOf(subject, entry, FIELD_CONTINUE_ON_FAILURE));
  }

  private static boolean flagOf(String subject, JsonObject entry, String field) {
    if (Parameters.isAbsent(entry, field)) {
      return false;
    }

    return Parameters.flagOf(subject + "." + field, entry.get(field));
  }

  private record NestedValue(JsonElement value, int depth) {}

  private record Presentation(JsonObject renderSettings, boolean clearChat) {}
}
