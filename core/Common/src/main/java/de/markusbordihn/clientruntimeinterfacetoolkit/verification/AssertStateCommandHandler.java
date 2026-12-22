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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Objects;
import java.util.Optional;

public final class AssertStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "assert.state";
  public static final String PARAM_RECORD_FAILURE = "recordFailure";

  private final AssertionService assertionService;
  private final AccessPolicy accessPolicy;

  public AssertStateCommandHandler(AssertionService assertionService, AccessPolicy accessPolicy) {
    this.assertionService = Objects.requireNonNull(assertionService, "assertionService");
    this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy");
  }

  private static boolean recordsFailure(JsonObject params) {
    return Parameters.isAbsent(params, PARAM_RECORD_FAILURE)
        || Parameters.flagOf(
            "Parameter " + PARAM_RECORD_FAILURE, params.get(PARAM_RECORD_FAILURE));
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.ASSERT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ConditionSet conditions = ConditionParser.parse(params);
    Optional<ApiError> refusal =
        ConditionAccess.refusalFor(conditions, this.accessPolicy, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    return this.assertionService.evaluate(context, conditions, recordsFailure(params));
  }
}
