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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.Objects;
import java.util.Set;

public final class EventSubscribeCommandHandler implements CommandHandler {

  public static final String COMMAND = "events.subscribe";

  private static final String PARAM_COALESCE = "coalesce";
  private static final boolean DEFAULT_COALESCE = true;

  private final EventDispatcher eventDispatcher;

  public EventSubscribeCommandHandler(EventDispatcher eventDispatcher) {
    this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher");
  }

  private static boolean coalesce(JsonObject params) {
    JsonElement value = params.get(PARAM_COALESCE);
    if (value == null || value.isJsonNull()) {
      return DEFAULT_COALESCE;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("Parameter " + PARAM_COALESCE + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.EVENTS.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    Set<EventName> events;
    boolean coalesce;
    try {
      events = EventSelectionParser.parse(params);
      coalesce = coalesce(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }
    if (events.isEmpty()) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "Parameter "
                  + EventSelectionParser.PARAM_FAMILIES
                  + " or "
                  + EventSelectionParser.PARAM_EVENTS
                  + " must name at least one event."));
    }
    if (events.stream().anyMatch(event -> event.family() == EventFamily.COMPANION)) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "The "
                  + EventFamily.COMPANION.wireName()
                  + " family is subscribed with "
                  + CompanionSubscribeCommandHandler.COMMAND
                  + "."));
    }

    return CommandResult.ok(
        EventResponses.subscribed(
            this.eventDispatcher.subscribe(context.session(), events, coalesce),
            this.eventDispatcher.queueCapacity()));
  }
}
