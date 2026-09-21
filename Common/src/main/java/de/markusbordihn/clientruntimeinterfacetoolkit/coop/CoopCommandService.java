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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CoopCommandService {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final CoopClientSession session;

  public CoopCommandService(CoopClientSession session) {
    this.session = Objects.requireNonNull(session, "session");
  }

  private static ApiError refusalOf(CoopRefusal refusal) {
    ApiErrorCode code;
    try {
      code = ApiErrorCode.valueOf(refusal.errorCode());
    } catch (IllegalArgumentException e) {
      code = ApiErrorCode.POLICY_DENIED;
    }

    return new ApiError(code, refusal.message());
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The server did not answer the cooperation request.");
    }

    log.error("A cooperation request failed.", cause);
    return ApiError.internal();
  }

  private static CommandResult result(
      CoopResponse response, Function<CoopResponse, JsonObject> mapper) {
    if (response instanceof CoopRefusal refusal) {
      return CommandResult.failed(refusalOf(refusal));
    }

    JsonObject mapped = mapper.apply(response);
    if (mapped == null) {
      log.error("The server answered a cooperation request with a {}.", response.type());
      return CommandResult.failed(ApiError.internal());
    }

    return CommandResult.ok(mapped);
  }

  public CommandResult applied(CoopRequest request) {
    return this.dispatch(
        request,
        response ->
            response instanceof CoopAcknowledgement acknowledgement
                ? CoopResponses.applied(acknowledgement)
                : null);
  }

  public CommandResult playerState() {
    return this.dispatch(
        CoopPlayerStateRequest.INSTANCE,
        response ->
            response instanceof ServerPlayerSnapshot snapshot
                ? CoopResponses.playerState(snapshot)
                : null);
  }

  private CommandResult dispatch(CoopRequest request, Function<CoopResponse, JsonObject> mapper) {
    CompletableFuture<CommandResult> result =
        this.session
            .request(request)
            .thenApply(response -> result(response, mapper))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }
}
