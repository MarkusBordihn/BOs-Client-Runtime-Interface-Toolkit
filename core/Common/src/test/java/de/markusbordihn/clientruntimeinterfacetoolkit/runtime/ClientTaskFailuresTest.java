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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientTaskFailuresTest {

  private static final String TIMEOUT_MESSAGE = "The screenshot timed out.";
  private static final String FAILURE_LOG_MESSAGE = "Screenshot failed.";

  private static ApiError apiErrorOf(Throwable throwable) {
    return ClientTaskFailures.apiErrorOf(throwable, TIMEOUT_MESSAGE, FAILURE_LOG_MESSAGE);
  }

  @Test
  @DisplayName("A full tick task queue is reported as QUEUE_FULL")
  void fullQueueIsReportedAsQueueFull() {
    ApiError error = apiErrorOf(new RejectedExecutionException());

    Assertions.assertEquals(ApiErrorCode.QUEUE_FULL, error.code());
    Assertions.assertEquals("The client tick task queue is full.", error.message());
  }

  @Test
  @DisplayName("A timeout is reported as TIMEOUT with the caller's message")
  void timeoutIsReportedWithTheCallersMessage() {
    ApiError error = apiErrorOf(new TimeoutException());

    Assertions.assertEquals(ApiErrorCode.TIMEOUT, error.code());
    Assertions.assertEquals(TIMEOUT_MESSAGE, error.message());
  }

  @Test
  @DisplayName("Any other failure is reported as INTERNAL without leaking the cause")
  void otherFailureIsReportedAsInternal() {
    ApiError error = apiErrorOf(new IllegalStateException("secret detail"));

    Assertions.assertEquals(ApiErrorCode.INTERNAL, error.code());
    Assertions.assertFalse(error.message().contains("secret detail"));
  }

  @Test
  @DisplayName("A failure wrapped by the future is mapped by its cause")
  void wrappedFailureIsMappedByItsCause() {
    Assertions.assertEquals(
        ApiErrorCode.QUEUE_FULL,
        apiErrorOf(new CompletionException(new RejectedExecutionException())).code());
    Assertions.assertEquals(
        ApiErrorCode.TIMEOUT, apiErrorOf(new CompletionException(new TimeoutException())).code());
  }

  @Test
  @DisplayName("Only a completion exception is unwrapped")
  void onlyACompletionExceptionIsUnwrapped() {
    TimeoutException cause = new TimeoutException();
    RuntimeException wrapper = new RuntimeException(cause);

    Assertions.assertSame(cause, ClientTaskFailures.causeOf(new CompletionException(cause)));
    Assertions.assertSame(wrapper, ClientTaskFailures.causeOf(wrapper));
  }

  @Test
  @DisplayName("The failed result function wraps the mapped error")
  void failedResultWrapsTheMappedError() {
    Assertions.assertEquals(
        ApiErrorCode.TIMEOUT,
        errorCodeOf(
            ClientTaskFailures.failedResult(TIMEOUT_MESSAGE, FAILURE_LOG_MESSAGE)
                .apply(new CompletionException(new TimeoutException()))));
  }
}
