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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientTaskFailures {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private ClientTaskFailures() {}

  public static Function<Throwable, CommandResult> failedResult(
      String timeoutMessage, String failureLogMessage) {
    return throwable ->
        CommandResult.failed(apiErrorOf(throwable, timeoutMessage, failureLogMessage));
  }

  public static Function<Throwable, CommandResult> refusedOrFailedResult(
      String timeoutMessage, String failureLogMessage) {
    return throwable ->
        CommandResult.failed(refusalOrApiErrorOf(throwable, timeoutMessage, failureLogMessage));
  }

  public static Throwable causeOf(Throwable throwable) {
    return throwable instanceof CompletionException ? throwable.getCause() : throwable;
  }

  public static ApiError apiErrorOf(
      Throwable throwable, String timeoutMessage, String failureLogMessage) {
    Throwable cause = causeOf(throwable);
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout(timeoutMessage);
    }

    log.error(failureLogMessage, cause);
    return ApiError.internal();
  }

  private static ApiError refusalOrApiErrorOf(
      Throwable throwable, String timeoutMessage, String failureLogMessage) {
    Throwable cause = causeOf(throwable);
    if (cause instanceof IllegalArgumentException) {
      return ApiError.invalidParams(cause.getMessage());
    }

    if (cause instanceof IllegalStateException) {
      return new ApiError(ApiErrorCode.CAPABILITY_UNAVAILABLE, cause.getMessage());
    }

    return apiErrorOf(cause, timeoutMessage, failureLogMessage);
  }
}
