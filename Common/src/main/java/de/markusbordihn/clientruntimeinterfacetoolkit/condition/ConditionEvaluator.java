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

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import java.util.Collections;
import java.util.Set;

public final class ConditionEvaluator {

  private ConditionEvaluator() {}

  public static boolean satisfied(
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents) {
    for (StateCondition condition : conditions.conditions()) {
      boolean matched = matches(condition, snapshot, gui, receivedEvents);
      if (matched != conditions.requireAll()) {
        return matched;
      }
    }

    return conditions.requireAll();
  }

  private static boolean matches(
      StateCondition condition,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents) {
    if (condition instanceof StateCondition.SequenceAbove sequenceAbove) {
      return snapshot.sequence() > sequenceAbove.sequence();
    }
    if (condition instanceof StateCondition.ScreenIs screenIs) {
      return screenMatches(screenIs, snapshot.screen());
    }
    if (condition instanceof StateCondition.WorldLoaded worldLoaded) {
      return snapshot.connectionMode().hasWorld() == worldLoaded.loaded();
    }
    if (condition instanceof StateCondition.PlayerAvailable playerAvailable) {
      return snapshot.playerAvailable() == playerAvailable.available();
    }
    if (condition instanceof StateCondition.PositionWithin positionWithin) {
      return snapshot.playerAvailable() && within(positionWithin, snapshot.player().position());
    }
    if (condition instanceof StateCondition.HealthAtLeast healthAtLeast) {
      return snapshot.playerAvailable()
          && snapshot.player().vitals().health() >= healthAtLeast.health();
    }
    if (condition instanceof StateCondition.WidgetPresent widgetPresent) {
      return widgetMatches(widgetPresent, gui);
    }
    if (condition instanceof StateCondition.EventReceived eventReceived) {
      return !Collections.disjoint(receivedEvents, eventReceived.events());
    }
    if (condition instanceof StateCondition.DimensionIs dimensionIs) {
      return snapshot.world() != null && dimensionIs.id().equals(snapshot.world().dimension());
    }

    return false;
  }

  private static boolean screenMatches(StateCondition.ScreenIs screenIs, ScreenSnapshot screen) {
    if (screenIs.expectsClosedScreen()) {
      return !screen.open();
    }

    return screen.open() && screenIs.id().equals(screen.id());
  }

  private static boolean within(
      StateCondition.PositionWithin positionWithin, PositionSnapshot position) {
    PositionSnapshot center = positionWithin.center();
    double deltaX = position.x() - center.x();
    double deltaY = position.y() - center.y();
    double deltaZ = position.z() - center.z();
    double radius = positionWithin.radius();

    return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius;
  }

  private static boolean widgetMatches(
      StateCondition.WidgetPresent widgetPresent, GuiSnapshot gui) {
    if (gui == null) {
      return false;
    }
    for (WidgetDescriptor widget : gui.widgets()) {
      if (widget.visible() && describes(widgetPresent, widget)) {
        return true;
      }
    }

    return false;
  }

  private static boolean describes(
      StateCondition.WidgetPresent widgetPresent, WidgetDescriptor widget) {
    if (widgetPresent.translationKey() != null
        && !widgetPresent.translationKey().equals(widget.translationKey())) {
      return false;
    }

    return widgetPresent.text() == null || widgetPresent.text().equals(widget.text());
  }
}
