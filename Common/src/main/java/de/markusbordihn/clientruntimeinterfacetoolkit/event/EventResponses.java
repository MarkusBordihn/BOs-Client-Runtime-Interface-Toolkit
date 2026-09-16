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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.EventMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.util.Collection;

public final class EventResponses {

  public static final String DROPPED = "events.dropped";

  private EventResponses() {}

  public static JsonObject subscribed(Collection<EventName> events, int queueCapacity) {
    JsonObject result = selection(events);
    result.addProperty("queueCapacity", queueCapacity);
    return result;
  }

  public static JsonObject unsubscribed(Collection<EventName> events) {
    return selection(events);
  }

  public static String frame(ToolkitEvent event) {
    return MessageCodec.encode(
        new EventMessage(
            event.name().wireName(), event.sequence(), event.gameTick(), event.data()));
  }

  public static String droppedFrame(Subscription.DropReport report) {
    JsonObject data = new JsonObject();
    data.addProperty("count", report.count());
    data.add("families", familyNames(report.events()));
    data.add("events", eventNames(report.events()));
    return MessageCodec.encode(
        new EventMessage(DROPPED, report.sequence(), report.gameTick(), data));
  }

  private static JsonObject selection(Collection<EventName> events) {
    JsonObject result = new JsonObject();
    result.add("subscribed", familyNames(events));
    result.add("events", eventNames(events));
    return result;
  }

  private static JsonArray familyNames(Collection<EventName> events) {
    JsonArray names = new JsonArray();
    events.stream()
        .map(EventName::family)
        .distinct()
        .sorted()
        .map(EventFamily::wireName)
        .forEach(names::add);
    return names;
  }

  private static JsonArray eventNames(Collection<EventName> events) {
    JsonArray names = new JsonArray();
    events.stream().sorted().map(EventName::wireName).forEach(names::add);
    return names;
  }
}
