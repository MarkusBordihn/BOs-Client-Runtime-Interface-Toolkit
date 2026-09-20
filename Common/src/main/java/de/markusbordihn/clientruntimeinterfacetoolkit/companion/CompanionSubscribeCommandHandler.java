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

package de.markusbordihn.clientruntimeinterfacetoolkit.companion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import java.util.Objects;

public final class CompanionSubscribeCommandHandler implements CommandHandler {

  public static final String COMMAND = "companion.subscribe";
  public static final String PARAM_RATE_PER_SECOND = "ratePerSecond";

  private final CompanionFeedService companionFeedService;
  private final EventDispatcher eventDispatcher;

  public CompanionSubscribeCommandHandler(
      CompanionFeedService companionFeedService, EventDispatcher eventDispatcher) {
    this.companionFeedService =
        Objects.requireNonNull(companionFeedService, "companionFeedService");
    this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher");
  }

  private static int ratePerSecond(JsonObject params) {
    JsonElement value = params.get(PARAM_RATE_PER_SECOND);
    if (value == null || value.isJsonNull()) {
      return CompanionFeedService.DEFAULT_RATE_PER_SECOND;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_RATE_PER_SECOND + " must be a number.");
    }
    int requested = value.getAsInt();
    if (requested < 1) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_RATE_PER_SECOND + " must be at least 1 but was " + requested + ".");
    }

    return requested;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.COMPANION.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    int ratePerSecond;
    try {
      ratePerSecond = ratePerSecond(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return CommandResult.ok(
        CompanionResponses.subscribed(
            this.companionFeedService.subscribe(context.session(), ratePerSecond),
            this.eventDispatcher.queueCapacity()));
  }
}
