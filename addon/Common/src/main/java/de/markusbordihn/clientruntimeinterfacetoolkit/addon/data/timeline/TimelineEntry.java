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
import java.util.Objects;

public sealed interface TimelineEntry {

  default boolean keepResult() {
    return false;
  }

  default boolean continueOnFailure() {
    return false;
  }

  record Command(
      String command, JsonObject params, boolean keepResult, boolean continueOnFailure)
      implements TimelineEntry {

    public Command {
      Objects.requireNonNull(command, "command");
      params = params == null ? new JsonObject() : params.deepCopy();
    }

    @Override
    public JsonObject params() {
      return this.params.deepCopy();
    }
  }

  record WaitTicks(int ticks) implements TimelineEntry {

    public WaitTicks {
      if (ticks < 1 || ticks > Timeline.MAXIMUM_TICKS) {
        throw new IllegalArgumentException(
            "waitTicks must be between 1 and "
                + Timeline.MAXIMUM_TICKS
                + " but was "
                + ticks
                + ".");
      }
    }
  }

  record AtTick(int tick) implements TimelineEntry {

    public AtTick {
      if (tick < 0 || tick > Timeline.MAXIMUM_TICKS) {
        throw new IllegalArgumentException(
            "atTick must be between 0 and " + Timeline.MAXIMUM_TICKS + " but was " + tick + ".");
      }
    }
  }

  record WaitUntil(
      JsonObject conditions, int timeoutMillis, boolean keepResult, boolean continueOnFailure)
      implements TimelineEntry {

    public WaitUntil {
      conditions = Objects.requireNonNull(conditions, "conditions").deepCopy();
      if (timeoutMillis < 1) {
        throw new IllegalArgumentException(
            "timeoutMillis must be at least 1 but was " + timeoutMillis + ".");
      }
    }

    @Override
    public JsonObject conditions() {
      return this.conditions.deepCopy();
    }
  }
}
