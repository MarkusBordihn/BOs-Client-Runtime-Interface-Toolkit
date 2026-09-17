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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandParams;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import java.util.Objects;

public final class RunEndCommandHandler implements CommandHandler {

  public static final String COMMAND = "run.end";

  public static final int MAXIMUM_REASON_LENGTH = 512;

  private static final String PARAM_STATUS = "status";
  private static final String PARAM_REASON = "reason";
  private static final String PARAM_KEEP_EVIDENCE = "keepEvidence";

  private final RunService runService;

  public RunEndCommandHandler(RunService runService) {
    this.runService = Objects.requireNonNull(runService, "runService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RUN.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    RunStatus status;
    String reason;
    boolean keepEvidence;
    try {
      status = this.status(params);
      reason = CommandParams.optionalText(params, PARAM_REASON, MAXIMUM_REASON_LENGTH);
      keepEvidence = CommandParams.optionalFlag(params, PARAM_KEEP_EVIDENCE);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return this.runService.end(context, status, reason, keepEvidence);
  }

  private RunStatus status(JsonObject params) {
    String requested = CommandParams.optionalText(params, PARAM_STATUS, MAXIMUM_REASON_LENGTH);
    if (requested == null) {
      return RunStatus.PASS;
    }

    RunStatus status = RunStatus.fromWireName(requested);
    if (status == null) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_STATUS + " must be one of " + RunStatus.wireNames() + ".");
    }

    return status;
  }
}
