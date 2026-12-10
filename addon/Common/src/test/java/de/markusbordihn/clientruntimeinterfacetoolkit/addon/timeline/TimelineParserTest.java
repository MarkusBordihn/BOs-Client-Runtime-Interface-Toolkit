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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineEntry;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineTrack;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TimelineParserTest {

  private static final int MAXIMUM_WAIT_MILLIS = 30_000;

  @TempDir Path timelineDirectory;

  private static String trackOf(String id, String entries) {
    return "{\"id\":\"" + id + "\",\"entries\":[" + entries + "]}";
  }

  private static String timelineOf(String... tracks) {
    return "{\"tracks\":[" + String.join(",", tracks) + "]}";
  }

  private static String nestedObjectOf(int levels) {
    return "{\"a\":".repeat(levels) + "{}" + "}".repeat(levels);
  }

  private Timeline parse(String json) {
    return new TimelineParser(this.timelineDirectory, MAXIMUM_WAIT_MILLIS)
        .parse(JsonParser.parseString(json).getAsJsonObject());
  }

  private void assertRefused(String json, String messagePart) {
    InvalidParameterException exception =
        Assertions.assertThrows(InvalidParameterException.class, () -> this.parse(json));
    Assertions.assertTrue(exception.getMessage().contains(messagePart), exception.getMessage());
  }

  private void writeTimeline(String fileName, String content) throws IOException {
    Files.writeString(
        this.timelineDirectory.resolve(fileName + ".json"), content, StandardCharsets.UTF_8);
  }

  @Test
  @DisplayName("Every entry kind is parsed into its own record")
  void parsesEveryEntryKind() {
    Timeline timeline =
        this.parse(
            "{\"name\":\"demo\",\"tracks\":["
                + trackOf(
                    "actor",
                    "{\"command\":\"recording.marker\",\"params\":{\"label\":\"go\"}},"
                        + "{\"waitTicks\":20},{\"atTick\":60},"
                        + "{\"waitUntil\":{\"all\":[{\"hotbarSlot\":3}]},\"timeoutMillis\":500}")
                + "]}");

    List<TimelineEntry> entries = timeline.tracks().get(0).entries();
    Assertions.assertEquals("demo", timeline.name());
    Assertions.assertEquals(
        "go",
        Assertions.assertInstanceOf(TimelineEntry.Command.class, entries.get(0))
            .params()
            .get("label")
            .getAsString());
    Assertions.assertEquals(20, ((TimelineEntry.WaitTicks) entries.get(1)).ticks());
    Assertions.assertEquals(60, ((TimelineEntry.AtTick) entries.get(2)).tick());
    Assertions.assertEquals(500, ((TimelineEntry.WaitUntil) entries.get(3)).timeoutMillis());
  }

  @Test
  @DisplayName("keepResult and continueOnFailure default to false on command and waitUntil")
  void parsesEntryFlags() {
    List<TimelineEntry> entries =
        this.parse(
                timelineOf(
                    trackOf(
                        "a",
                        "{\"command\":\"state.player.get\",\"keepResult\":true},"
                            + "{\"waitUntil\":{\"all\":[{\"hotbarSlot\":3}]},"
                            + "\"continueOnFailure\":true},"
                            + "{\"command\":\"state.player.get\"}")))
            .tracks()
            .get(0)
            .entries();

    Assertions.assertTrue(entries.get(0).keepResult());
    Assertions.assertFalse(entries.get(0).continueOnFailure());
    Assertions.assertFalse(entries.get(1).keepResult());
    Assertions.assertTrue(entries.get(1).continueOnFailure());
    Assertions.assertFalse(entries.get(2).keepResult());
    this.assertRefused(
        timelineOf(trackOf("a", "{\"command\":\"state.player.get\",\"keepResult\":1}")),
        "tracks[0].entries[0].keepResult must be a boolean");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitTicks\":1,\"continueOnFailure\":true}")),
        "does not accept the field continueOnFailure");
  }

  @Test
  @DisplayName("waitUntil defaults its timeout to the configured maximum and refuses more")
  void waitUntilTimeoutIsBoundedByTheConfiguredMaximum() {
    Timeline timeline =
        this.parse(timelineOf(trackOf("a", "{\"waitUntil\":{\"any\":[{\"hotbarSlot\":1}]}}")));

    Assertions.assertEquals(
        MAXIMUM_WAIT_MILLIS,
        ((TimelineEntry.WaitUntil) timeline.tracks().get(0).entries().get(0)).timeoutMillis());
    this.assertRefused(
        timelineOf(
            trackOf(
                "a",
                "{\"waitUntil\":{\"any\":[{\"hotbarSlot\":1}]},\"timeoutMillis\":"
                    + (MAXIMUM_WAIT_MILLIS + 1)
                    + "}")),
        "timeoutMillis");
  }

  @Test
  @DisplayName("Invalid conditions are refused with the path of the entry")
  void refusesInvalidConditions() {
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitTicks\":1}"), trackOf("b", "{\"waitUntil\":{}}")),
        "tracks[1].entries[0].waitUntil");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitUntil\":{\"all\":[{\"hotbarSlot\":9}]}}")),
        "tracks[0].entries[0].waitUntil");
  }

  @Test
  @DisplayName("An entry needs exactly one kind and no foreign fields")
  void refusesEntriesWithoutExactlyOneKind() {
    this.assertRefused(timelineOf(trackOf("a", "{}")), "tracks[0].entries[0] needs exactly one");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitTicks\":1,\"atTick\":5}")), "needs exactly one");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitTicks\":1,\"params\":{}}")), "does not accept the field");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"command\":\"state.screen.get\",\"timeoutMillis\":5}")),
        "does not accept the field");
  }

  @Test
  @DisplayName("Session, run, wait and timeline commands are refused inside a timeline")
  void refusesCommandsThatMustNotRunInATimeline() {
    this.assertRefused(
        timelineOf(trackOf("a", "{\"command\":\"wait.until\"}")), "use a waitUntil entry");
    for (String command : TimelineParser.REFUSED_COMMANDS) {
      this.assertRefused(
          timelineOf(trackOf("a", "{\"command\":\"" + command + "\"}")), "cannot run " + command);
    }
    this.assertRefused(
        timelineOf(trackOf("a", "{\"command\":\"" + TimelineCancelCommandHandler.COMMAND + "\"}")),
        "cannot run");
    this.assertRefused(timelineOf(trackOf("a", "{\"command\":\" \"}")), "must not be empty");
  }

  @Test
  @DisplayName("Opening or joining another world is refused inside a timeline")
  void refusesWorldChanges() {
    for (String command : List.of("world.open", "world.join")) {
      this.assertRefused(
          timelineOf(trackOf("a", "{\"command\":\"" + command + "\"}")), "cannot run " + command);
    }
  }

  @Test
  @DisplayName("Track count, ids, entry count and tick bounds are enforced")
  void enforcesTrackLimits() {
    String[] tracks = new String[Timeline.MAXIMUM_TRACKS + 1];
    for (int i = 0; i < tracks.length; i++) {
      tracks[i] = trackOf("t" + i, "{\"waitTicks\":1}");
    }
    String fullTrack =
        String.join(",", Collections.nCopies(TimelineTrack.MAXIMUM_ENTRIES, "{\"waitTicks\":1}"));

    this.assertRefused(timelineOf(tracks), "between 1 and " + Timeline.MAXIMUM_TRACKS);
    this.assertRefused(timelineOf(), "between 1 and " + Timeline.MAXIMUM_TRACKS);
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitTicks\":1}"), trackOf("a", "{\"waitTicks\":1}")),
        "used twice");
    this.assertRefused(timelineOf(trackOf("Camera", "{\"waitTicks\":1}")), "must match");
    this.assertRefused(timelineOf(trackOf("a", "")), "needs between 1 and");
    this.assertRefused(
        timelineOf(
            trackOf("a", fullTrack), trackOf("b", fullTrack), trackOf("c", "{\"atTick\":1}")),
        "up to " + Timeline.MAXIMUM_ENTRIES);
    this.assertRefused(timelineOf(trackOf("a", "{\"waitTicks\":0}")), "waitTicks");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"atTick\":" + (Timeline.MAXIMUM_TICKS + 1) + "}")), "atTick");
    Assertions.assertEquals(
        TimelineTrack.MAXIMUM_ENTRIES,
        this.parse(timelineOf(trackOf("a", fullTrack))).tracks().get(0).entries().size());
  }

  @Test
  @DisplayName("Exactly one of tracks and file is required")
  void requiresExactlyOneSource() {
    this.assertRefused("{}", "Exactly one of");
    this.assertRefused(
        "{\"file\":\"demo\",\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]}",
        "Exactly one of");
  }

  @Test
  @DisplayName("A file source takes the name parameter, then its own name, then the file name")
  void fileSourceResolvesItsName() throws IOException {
    String tracks = "\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]";
    this.writeTimeline("named", "{\"name\":\"From file\"," + tracks + "}");
    this.writeTimeline("unnamed", "{" + tracks + "}");

    Assertions.assertEquals("From file", this.parse("{\"file\":\"named\"}").name());
    Assertions.assertEquals("unnamed", this.parse("{\"file\":\"unnamed\"}").name());
    Assertions.assertEquals(
        "Override", this.parse("{\"file\":\"named\",\"name\":\"Override\"}").name());
  }

  @Test
  @DisplayName("Path separators and missing, broken or oversized files are refused")
  void refusesBadFiles() throws IOException {
    this.assertRefused("{\"file\":\"../secret\"}", "must match");
    this.assertRefused("{\"file\":\"sub/demo\"}", "must match");
    this.assertRefused("{\"file\":\"missing\"}", "no timeline file missing.json");

    this.writeTimeline("broken", "{\"tracks\":[");
    this.assertRefused("{\"file\":\"broken\"}", "is not valid JSON");

    this.writeTimeline("array", "[]");
    this.assertRefused("{\"file\":\"array\"}", "must hold a JSON object");

    this.writeTimeline("extra", "{\"tracks\":[],\"speed\":2}");
    this.assertRefused("{\"file\":\"extra\"}", "Timeline file extra.json: The field speed");

    this.writeTimeline("empty", "{\"name\":\"x\"}");
    this.assertRefused("{\"file\":\"empty\"}", "Timeline file empty.json: The field tracks");

    this.writeTimeline(
        "large", " ".repeat((int) TimelineParser.MAXIMUM_FILE_BYTES) + "{\"tracks\":[]}");
    this.assertRefused("{\"file\":\"large\"}", "is larger than");
  }

  @Test
  @DisplayName("Errors inside a file name the file and the entry path")
  void fileErrorsNameTheFile() throws IOException {
    this.writeTimeline("bad", "{\"tracks\":[" + trackOf("a", "{\"waitTicks\":0}") + "]}");

    this.assertRefused("{\"file\":\"bad\"}", "Timeline file bad.json: tracks[0].entries[0]");
  }

  @Test
  @DisplayName("Wrong value types are refused with the path of the field")
  void refusesWrongValueTypes() {
    this.assertRefused(timelineOf(trackOf("a", "{\"waitTicks\":\"5\"}")), "must be a number");
    this.assertRefused(timelineOf(trackOf("a", "{\"waitTicks\":1.5}")), "whole number");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"atTick\":1e30}")), "atTick must be a whole number");
    this.assertRefused(timelineOf(trackOf("a", "{\"atTick\":-1}")), "must be between");
    this.assertRefused(timelineOf(trackOf("a", "{\"waitTicks\":null}")), "needs the field");
    this.assertRefused(timelineOf(trackOf("a", "{\"command\":null}")), "must be a string");
    this.assertRefused(timelineOf(trackOf("a", "{\"command\":5}")), "must be a string");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"command\":\"state.player.get\",\"params\":[]}")),
        "tracks[0].entries[0].params must be an object");
    this.assertRefused(
        timelineOf(trackOf("a", "{\"waitUntil\":\"soon\"}")), "waitUntil must be an object");
    this.assertRefused(
        timelineOf(
            trackOf("a", "{\"waitUntil\":{\"all\":[{\"hotbarSlot\":1}]},\"timeoutMillis\":0}")),
        "timeoutMillis");
  }

  @Test
  @DisplayName("Tracks and entries that are no objects or arrays are refused")
  void refusesWrongStructure() {
    this.assertRefused("{\"tracks\":{}}", "must be an array of tracks");
    this.assertRefused("{\"tracks\":\"all\"}", "must be an array of tracks");
    this.assertRefused("{\"tracks\":null}", "Exactly one of");
    this.assertRefused("{\"tracks\":[1]}", "tracks[0] must be an object");
    this.assertRefused("{\"tracks\":[null]}", "tracks[0] must be an object");
    this.assertRefused("{\"tracks\":[{\"entries\":[]}]}", "needs the field id");
    this.assertRefused("{\"tracks\":[{\"id\":5,\"entries\":[]}]}", "tracks[0].id must be");
    this.assertRefused("{\"tracks\":[{\"id\":\"a\"}]}", "needs the field entries");
    this.assertRefused(
        "{\"tracks\":[{\"id\":\"a\",\"entries\":{}}]}", "entries must be an array of entries");
    this.assertRefused(timelineOf(trackOf("a", "null")), "tracks[0].entries[0] must be an object");
    this.assertRefused(timelineOf(trackOf("a", "[]")), "tracks[0].entries[0] must be an object");
    this.assertRefused(
        "{\"name\":5,\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]}", "name");
    this.assertRefused(
        "{\"name\":\"" + "n".repeat(Timeline.MAXIMUM_NAME_LENGTH + 1) + "\",\"tracks\":[]}",
        "name");
  }

  @Test
  @DisplayName("Inline tracks nested deeper than the limit are refused, up to the limit pass")
  void refusesDeepInlineNesting() {
    String atLimit =
        "{\"command\":\"state.player.get\",\"params\":"
            + nestedObjectOf(TimelineParser.MAXIMUM_NESTING_DEPTH - 5)
            + "}";
    String overLimit =
        "{\"command\":\"state.player.get\",\"params\":"
            + nestedObjectOf(TimelineParser.MAXIMUM_NESTING_DEPTH - 4)
            + "}";

    Assertions.assertEquals(1, this.parse(timelineOf(trackOf("a", atLimit))).tracks().size());
    this.assertRefused(
        timelineOf(trackOf("a", overLimit)),
        "Parameter tracks is nested deeper than " + TimelineParser.MAXIMUM_NESTING_DEPTH);
  }

  @Test
  @DisplayName("A file nested far too deep is refused instead of overflowing the stack")
  void refusesDeepFileNesting() throws IOException {
    int levels = 200_000;
    this.writeTimeline("deep", "{\"tracks\":" + "[".repeat(levels) + "]".repeat(levels) + "}");

    this.assertRefused("{\"file\":\"deep\"}", "Timeline file deep.json is nested deeper than");
  }

  @Test
  @DisplayName("Malformed UTF-8, an empty file and trailing content are refused, a BOM is not")
  void handlesFileEncodingEdges() throws IOException {
    Files.write(
        this.timelineDirectory.resolve("latin.json"),
        new byte[] {'{', '"', 'n', 'a', 'm', 'e', '"', ':', '"', (byte) 0xE4, '"', '}'});
    this.assertRefused("{\"file\":\"latin\"}", "could not be read");

    this.writeTimeline("blank", "");
    this.assertRefused("{\"file\":\"blank\"}", "must hold a JSON object");

    String tracks = "{\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]}";
    this.writeTimeline("trailing", tracks + " {}");
    this.assertRefused("{\"file\":\"trailing\"}", "is not valid JSON");

    this.writeTimeline("bom", "﻿" + tracks);
    Assertions.assertEquals("bom", this.parse("{\"file\":\"bom\"}").name());
  }

  @Test
  @DisplayName("A folder named like a timeline file is no timeline file")
  void refusesFolderAsFile() throws IOException {
    Files.createDirectories(this.timelineDirectory.resolve("folder.json"));

    this.assertRefused("{\"file\":\"folder\"}", "no timeline file folder.json");
  }

  @Test
  @DisplayName("A missing timelines folder reports the missing file")
  void missingFolderReportsTheFile() {
    TimelineParser parser =
        new TimelineParser(this.timelineDirectory.resolve("absent"), MAXIMUM_WAIT_MILLIS);

    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class,
            () -> parser.parse(JsonParser.parseString("{\"file\":\"demo\"}").getAsJsonObject()));

    Assertions.assertTrue(exception.getMessage().contains("no timeline file demo.json"));
  }

  @Test
  @DisplayName("Parsed entries do not share their params with the request")
  void parsedEntriesCopyTheirParams() {
    JsonObject request =
        JsonParser.parseString(
                timelineOf(
                    trackOf("a", "{\"command\":\"gui.click\",\"params\":{\"x\":1,\"y\":2}}")))
            .getAsJsonObject();
    Timeline timeline =
        new TimelineParser(this.timelineDirectory, MAXIMUM_WAIT_MILLIS).parse(request);

    request
        .getAsJsonArray("tracks")
        .get(0)
        .getAsJsonObject()
        .getAsJsonArray("entries")
        .get(0)
        .getAsJsonObject()
        .getAsJsonObject("params")
        .addProperty("x", 99);

    Assertions.assertEquals(
        1,
        ((TimelineEntry.Command) timeline.tracks().get(0).entries().get(0))
            .params()
            .get("x")
            .getAsInt());
  }

  @Test
  @DisplayName("marker and startRecording default to none and false")
  void markerAndStartRecordingDefaultToOff() {
    Timeline timeline = this.parse(timelineOf(trackOf("a", "{\"waitTicks\":1}")));

    Assertions.assertNull(timeline.marker());
    Assertions.assertFalse(timeline.startRecording());
  }

  @Test
  @DisplayName("marker and startRecording are read from the top level")
  void parsesMarkerAndStartRecording() {
    Timeline timeline =
        this.parse(
            "{\"marker\":\"intro\",\"startRecording\":true,\"tracks\":["
                + trackOf("a", "{\"waitTicks\":1}")
                + "]}");

    Assertions.assertEquals("intro", timeline.marker());
    Assertions.assertTrue(timeline.startRecording());
    this.assertRefused(
        "{\"marker\":\""
            + "m".repeat(65)
            + "\",\"tracks\":["
            + trackOf("a", "{\"waitTicks\":1}")
            + "]}",
        "marker");
  }

  @Test
  @DisplayName("Without renderSettings or chat the timeline changes no render setting")
  void renderSettingsDefaultToNone() {
    Timeline timeline = this.parse(timelineOf(trackOf("a", "{\"waitTicks\":1}")));

    Assertions.assertEquals(new JsonObject(), timeline.renderSettings());
    Assertions.assertFalse(timeline.clearChat());
  }

  @Test
  @DisplayName("chat is short for the chat render setting, shownClean also clears the chat")
  void chatShortcutSetsTheChatRenderSetting() {
    String tracks = ",\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]}";

    Timeline hidden = this.parse("{\"chat\":\"hidden\"" + tracks);
    Timeline shown = this.parse("{\"chat\":\"shown\",\"renderSettings\":{\"hud\":false}" + tracks);
    Timeline shownClean = this.parse("{\"chat\":\"shownClean\"" + tracks);

    Assertions.assertFalse(hidden.renderSettings().get("chat").getAsBoolean());
    Assertions.assertFalse(hidden.clearChat());
    Assertions.assertTrue(shown.renderSettings().get("chat").getAsBoolean());
    Assertions.assertFalse(shown.renderSettings().get("hud").getAsBoolean());
    Assertions.assertFalse(shown.clearChat());
    Assertions.assertTrue(shownClean.renderSettings().get("chat").getAsBoolean());
    Assertions.assertTrue(shownClean.clearChat());
  }

  @Test
  @DisplayName("Unknown or invalid render settings and a doubled chat are refused")
  void refusesInvalidRenderSettings() {
    String tracks = ",\"tracks\":[" + trackOf("a", "{\"waitTicks\":1}") + "]}";

    this.assertRefused("{\"renderSettings\":{\"colour\":true}" + tracks, "renderSettings");
    this.assertRefused("{\"renderSettings\":{\"hud\":\"no\"}" + tracks, "renderSettings");
    this.assertRefused("{\"renderSettings\":true" + tracks, "renderSettings");
    this.assertRefused("{\"chat\":\"loud\"" + tracks, "chat");
    this.assertRefused(
        "{\"chat\":\"shown\",\"renderSettings\":{\"chat\":false}" + tracks, "not both");
  }

  @Test
  @DisplayName("A file brings its own renderSettings unless the request names some")
  void requestRenderSettingsReplaceThoseOfTheFile() throws IOException {
    this.writeTimeline(
        "scene",
        "{\"chat\":\"shownClean\",\"renderSettings\":{\"hud\":false},\"tracks\":["
            + trackOf("a", "{\"waitTicks\":1}")
            + "]}");

    Timeline fromFile = this.parse("{\"file\":\"scene\"}");
    Timeline fromRequest = this.parse("{\"file\":\"scene\",\"chat\":\"hidden\"}");

    Assertions.assertFalse(fromFile.renderSettings().get("hud").getAsBoolean());
    Assertions.assertTrue(fromFile.clearChat());
    Assertions.assertEquals(1, fromRequest.renderSettings().size());
    Assertions.assertFalse(fromRequest.renderSettings().get("chat").getAsBoolean());
    Assertions.assertFalse(fromRequest.clearChat());
  }
}
