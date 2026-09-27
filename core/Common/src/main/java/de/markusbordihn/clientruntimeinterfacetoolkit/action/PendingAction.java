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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public record PendingAction(
    String actionId,
    String sessionId,
    ClientAction action,
    long deadlineNanos,
    CompletableFuture<CommandResult> future) {

  public PendingAction {
    Objects.requireNonNull(actionId, "actionId");
    Objects.requireNonNull(sessionId, "sessionId");
    Objects.requireNonNull(action, "action");
    Objects.requireNonNull(future, "future");
  }

  public boolean batchable() {
    return this.action.batchable();
  }

  public boolean overdue(long nowNanos) {
    return nowNanos - this.deadlineNanos >= 0L;
  }

  public void fail(ApiError error) {
    this.future.complete(CommandResult.failed(error));
  }
}
