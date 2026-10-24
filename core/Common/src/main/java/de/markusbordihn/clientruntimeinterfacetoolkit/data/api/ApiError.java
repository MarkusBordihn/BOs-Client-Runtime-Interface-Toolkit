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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.api;

import com.google.gson.JsonObject;
import java.util.Objects;

public record ApiError(ApiErrorCode code, String message, JsonObject data) {

  public ApiError {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(message, "message");
  }

  public ApiError(ApiErrorCode code, String message) {
    this(code, message, null);
  }

  public static ApiError unauthorized() {
    return new ApiError(ApiErrorCode.UNAUTHORIZED, "Authentication is required.");
  }

  public static ApiError rateLimited() {
    return new ApiError(ApiErrorCode.RATE_LIMITED, "Request budget exceeded.");
  }

  public static ApiError unknownCommand(String command) {
    return new ApiError(ApiErrorCode.UNKNOWN_COMMAND, "Unknown command: " + command);
  }

  public static ApiError invalidParams(String detail) {
    return new ApiError(ApiErrorCode.INVALID_PARAMS, detail);
  }

  public static ApiError capabilityUnavailable(String capabilityId) {
    return new ApiError(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, "Capability is not active: " + capabilityId);
  }

  public static ApiError playerUnavailable() {
    return new ApiError(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, "No local player is available for this action.");
  }

  public static ApiError worldNotLoaded(String command) {
    return new ApiError(ApiErrorCode.CAPABILITY_UNAVAILABLE, command + " needs a loaded world.");
  }

  public static ApiError gameWindowMinimized(String command) {
    return new ApiError(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        command + " needs a game window that is not minimized, a minimized one stops updating.");
  }

  public static ApiError payloadTooLarge(String detail) {
    return new ApiError(ApiErrorCode.PAYLOAD_TOO_LARGE, detail);
  }

  public static ApiError timeout(String detail) {
    return new ApiError(ApiErrorCode.TIMEOUT, detail);
  }

  public static ApiError queueFull(String detail) {
    return new ApiError(ApiErrorCode.QUEUE_FULL, detail);
  }

  public static ApiError policyDenied(String detail) {
    return new ApiError(ApiErrorCode.POLICY_DENIED, detail);
  }

  public static ApiError assertionFailed(String detail, JsonObject data) {
    return new ApiError(ApiErrorCode.ASSERTION_FAILED, detail, data);
  }

  public static ApiError internal() {
    return new ApiError(ApiErrorCode.INTERNAL, "Internal error, see the client log.");
  }
}
