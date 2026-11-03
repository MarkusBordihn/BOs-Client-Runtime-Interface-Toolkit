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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline;

import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record Timeline(
    String name,
    List<TimelineTrack> tracks,
    String marker,
    boolean startRecording,
    JsonObject renderSettings,
    boolean clearChat) {

  public static final int MAXIMUM_TRACKS = 8;
  public static final int MAXIMUM_ENTRIES = 1024;
  public static final int MAXIMUM_TICKS = 72_000;
  public static final int MAXIMUM_NAME_LENGTH = 64;

  public Timeline {
    tracks = List.copyOf(tracks);
    renderSettings = renderSettings == null ? new JsonObject() : renderSettings.deepCopy();
    if (name != null && (name.isBlank() || name.length() > MAXIMUM_NAME_LENGTH)) {
      throw new IllegalArgumentException(
          "A timeline name needs between 1 and " + MAXIMUM_NAME_LENGTH + " characters.");
    }
    if (tracks.isEmpty() || tracks.size() > MAXIMUM_TRACKS) {
      throw new IllegalArgumentException(
          "A timeline needs between 1 and "
              + MAXIMUM_TRACKS
              + " tracks but had "
              + tracks.size()
              + ".");
    }
    Set<String> trackIds = new HashSet<>();
    for (TimelineTrack track : tracks) {
      if (!trackIds.add(track.id())) {
        throw new IllegalArgumentException("Track id " + track.id() + " is used twice.");
      }
    }
    int entryCount = tracks.stream().mapToInt(track -> track.entries().size()).sum();
    if (entryCount > MAXIMUM_ENTRIES) {
      throw new IllegalArgumentException(
          "A timeline may have up to "
              + MAXIMUM_ENTRIES
              + " entries over all tracks but had "
              + entryCount
              + ".");
    }
  }

  @Override
  public JsonObject renderSettings() {
    return this.renderSettings.deepCopy();
  }
}
