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

import com.google.gson.JsonElement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record TimelineTrackStatus(
    String id,
    int entryIndex,
    int entryCount,
    boolean finished,
    List<Long> entryTicks,
    List<Long> entryMillis,
    List<JsonElement> entryResults,
    List<ApiError> entryErrors) {

  public TimelineTrackStatus {
    Objects.requireNonNull(id, "id");
    entryTicks = perEntryOf(entryTicks, entryCount);
    entryMillis = perEntryOf(entryMillis, entryCount);
    entryResults =
        perEntryOf(
            entryResults.stream().map(result -> result == null ? null : result.deepCopy()).toList(),
            entryCount);
    entryErrors = perEntryOf(entryErrors, entryCount);
  }

  // An entry not started, without kept result or without error holds null, so List.copyOf is out.
  private static <T> List<T> perEntryOf(List<T> values, int entryCount) {
    if (values.size() != entryCount) {
      throw new IllegalArgumentException(
          "Expected " + entryCount + " entry values but got " + values.size() + ".");
    }

    return Collections.unmodifiableList(new ArrayList<>(values));
  }

  @Override
  public List<JsonElement> entryResults() {
    return this.entryResults.stream()
        .map(result -> result == null ? null : result.deepCopy())
        .toList();
  }
}
