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

package de.markusbordihn.clientruntimeinterfacetoolkit.wait;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateSectionAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateSectionParser;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class WaitCommandHandler implements CommandHandler {

  public static final String COMMAND = "wait.until";

  private static final String PARAM_TIMEOUT_MILLIS = "timeoutMillis";

  private final WaitService waitService;
  private final AccessPolicy accessPolicy;

  public WaitCommandHandler(WaitService waitService, AccessPolicy accessPolicy) {
    this.waitService = Objects.requireNonNull(waitService, "waitService");
    this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WAIT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ConditionSet conditions;
    Set<StateSection> include;
    int timeoutMillis;
    try {
      conditions = ConditionParser.parse(params);
      include = StateSectionParser.parseOptional(params);
      timeoutMillis = this.timeoutMillis(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    Optional<ApiError> refusal =
        StateSectionAccess.refusalFor(include, this.accessPolicy, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    return this.waitService.submit(context, conditions, include, timeoutMillis);
  }

  private int timeoutMillis(JsonObject params) {
    JsonElement value = params.get(PARAM_TIMEOUT_MILLIS);
    if (value == null || value.isJsonNull()) {
      return this.waitService.maxTimeoutMillis();
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_TIMEOUT_MILLIS + " must be a number.");
    }
    int requested = value.getAsInt();
    if (requested < 1 || requested > this.waitService.maxTimeoutMillis()) {
      throw new IllegalArgumentException(
          "Parameter "
              + PARAM_TIMEOUT_MILLIS
              + " must be between 1 and "
              + this.waitService.maxTimeoutMillis()
              + " but was "
              + requested
              + ".");
    }

    return requested;
  }
}
