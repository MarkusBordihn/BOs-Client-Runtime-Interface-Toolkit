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

import de.markusbordihn.clientruntimeinterfacetoolkit.command.ActionRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import java.util.Objects;

public final class RunActionRecorder implements ActionRecorder {

  private final RunService runService;

  public RunActionRecorder(RunService runService) {
    this.runService = Objects.requireNonNull(runService, "runService");
  }

  private static String outcomeOf(CommandResult result, Throwable throwable) {
    if (throwable != null) {
      return ApiErrorCode.INTERNAL.name();
    }

    if (result instanceof CommandResult.Failed failed) {
      return failed.error().code().name();
    }

    return RecordedAction.OUTCOME_OK;
  }

  @Override
  public void record(CommandContext context, RequestMessage request, CommandResult result) {
    if (!this.runService.hasActiveRun()) {
      return;
    }

    String sessionId = context.session().id();
    if (result instanceof CommandResult.Deferred deferred) {
      this.runService.recordAction(
          sessionId, request.id(), request.command(), RecordedAction.OUTCOME_PENDING);
      deferred
          .future()
          .whenComplete(
              (completed, throwable) ->
                  this.runService.recordAction(
                      sessionId, request.id(), request.command(), outcomeOf(completed, throwable)));

      return;
    }

    this.runService.recordAction(
        sessionId, request.id(), request.command(), outcomeOf(result, null));
  }
}
