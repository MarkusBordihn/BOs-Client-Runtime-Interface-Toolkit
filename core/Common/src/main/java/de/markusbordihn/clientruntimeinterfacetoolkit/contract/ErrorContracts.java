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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.AssertionFailureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ObjectShape;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RateLimitFailureField;
import java.util.Map;
import java.util.Objects;

/**
 * Lives next to the command contracts because {@code data/api} must not depend on {@code
 * data/contract}: the contract package describes the API, never the other way round.
 */
public final class ErrorContracts {

  private static final Map<ApiErrorCode, ObjectShape> DATA_SHAPES =
      Map.of(
          ApiErrorCode.ASSERTION_FAILED,
          AssertionFailureField.SHAPE,
          ApiErrorCode.RATE_LIMITED,
          RateLimitFailureField.SHAPE);

  private static final Map<ApiErrorCode, String> SUMMARIES =
      Map.ofEntries(
          Map.entry(ApiErrorCode.UNAUTHORIZED, "The request carried no valid session token."),
          Map.entry(
              ApiErrorCode.RATE_LIMITED,
              "The session spent its request budget; data says when to retry."),
          Map.entry(ApiErrorCode.UNKNOWN_COMMAND, "No handler is registered for that command."),
          Map.entry(
              ApiErrorCode.INVALID_PARAMS,
              "A parameter is missing, of the wrong type or outside its allowed values."),
          Map.entry(
              ApiErrorCode.CAPABILITY_UNAVAILABLE,
              "The capability is switched off, or the client is not in a state that can serve it."),
          Map.entry(ApiErrorCode.POLICY_DENIED, "The runtime profile or a policy forbids this."),
          Map.entry(
              ApiErrorCode.PAYLOAD_TOO_LARGE, "The message exceeds the configured size limit."),
          Map.entry(ApiErrorCode.TIMEOUT, "The command did not finish within its deadline."),
          Map.entry(
              ApiErrorCode.QUEUE_FULL, "The client task queue is full, nothing was carried out."),
          Map.entry(
              ApiErrorCode.ASSERTION_FAILED,
              "The assertion did not hold; data carries the expected and the actual value."),
          Map.entry(ApiErrorCode.INTERNAL, "The command failed unexpectedly, see the client log."));

  private ErrorContracts() {}

  public static ObjectShape dataShape(ApiErrorCode code) {
    return DATA_SHAPES.get(code);
  }

  public static String summary(ApiErrorCode code) {
    return Objects.requireNonNull(SUMMARIES.get(code), () -> "No summary for error code " + code);
  }
}
