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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.EventMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.util.Collection;

public final class EventResponses {

  public static final String DROPPED = "events.dropped";

  private EventResponses() {}

  public static JsonObject subscribed(Collection<EventFamily> families, int queueCapacity) {
    JsonObject result = new JsonObject();
    result.add("subscribed", wireNames(families));
    result.addProperty("queueCapacity", queueCapacity);
    return result;
  }

  public static JsonObject unsubscribed(Collection<EventFamily> families) {
    JsonObject result = new JsonObject();
    result.add("subscribed", wireNames(families));
    return result;
  }

  public static String frame(ToolkitEvent event) {
    return MessageCodec.encode(
        new EventMessage(event.name(), event.sequence(), event.gameTick(), event.data()));
  }

  public static String droppedFrame(Subscription.DropReport report) {
    JsonArray families = new JsonArray();
    report.families().forEach(families::add);

    JsonObject data = new JsonObject();
    data.addProperty("count", report.count());
    data.add("families", families);
    return MessageCodec.encode(
        new EventMessage(DROPPED, report.sequence(), report.gameTick(), data));
  }

  private static JsonArray wireNames(Collection<EventFamily> families) {
    JsonArray names = new JsonArray();
    families.stream().sorted().map(EventFamily::wireName).forEach(names::add);
    return names;
  }
}
