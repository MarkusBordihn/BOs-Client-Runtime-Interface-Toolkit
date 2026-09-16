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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;
import java.util.Set;

public sealed interface StateCondition {

  String NO_SCREEN = "none";

  default boolean requiresScreenInspection() {
    return false;
  }

  record SequenceAbove(long sequence) implements StateCondition {}

  record ScreenIs(String id) implements StateCondition {

    public ScreenIs {
      Objects.requireNonNull(id, "id");
    }

    public boolean expectsClosedScreen() {
      return NO_SCREEN.equals(this.id);
    }
  }

  record WorldLoaded(boolean loaded) implements StateCondition {}

  record PlayerAvailable(boolean available) implements StateCondition {}

  record PositionWithin(PositionSnapshot center, double radius) implements StateCondition {

    public PositionWithin {
      Objects.requireNonNull(center, "center");
    }
  }

  record HealthAtLeast(float health) implements StateCondition {}

  record WidgetPresent(String text, String translationKey) implements StateCondition {

    @Override
    public boolean requiresScreenInspection() {
      return true;
    }
  }

  record EventReceived(Set<EventName> events) implements StateCondition {

    public EventReceived {
      events = Set.copyOf(Objects.requireNonNull(events, "events"));
    }
  }

  record DimensionIs(String id) implements StateCondition {

    public DimensionIs {
      Objects.requireNonNull(id, "id");
    }
  }
}
