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

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public record TimelineTrack(String id, List<TimelineEntry> entries) {

  public static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");
  public static final int MAXIMUM_ENTRIES = 512;

  public TimelineTrack {
    Objects.requireNonNull(id, "id");
    entries = List.copyOf(entries);
    if (!ID_PATTERN.matcher(id).matches()) {
      throw new IllegalArgumentException(
          "A track id must match " + ID_PATTERN.pattern() + " but was \"" + id + "\".");
    }
    if (entries.isEmpty() || entries.size() > MAXIMUM_ENTRIES) {
      throw new IllegalArgumentException(
          "Track "
              + id
              + " needs between 1 and "
              + MAXIMUM_ENTRIES
              + " entries but had "
              + entries.size()
              + ".");
    }
  }
}
