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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.BinaryFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class RuntimeConnection implements AutoCloseable {

  private static final String AUTHORIZATION_HEADER = "Authorization";

  private final MessageRouter router;
  private final WebSocket webSocket;
  private final String sessionId;
  private final Object sendLock = new Object();

  RuntimeConnection(MessageRouter router, WebSocket webSocket, String sessionId) {
    this.router = router;
    this.webSocket = webSocket;
    this.sessionId = sessionId;
  }

  public static RuntimeConnection open(SessionFile session, Duration timeout) {
    MessageRouter router = new MessageRouter();
    FrameListener listener = new FrameListener(router::accept, router::accept, router::closed);
    WebSocket webSocket =
        await(
            HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .header(AUTHORIZATION_HEADER, session.authorizationHeader())
                .connectTimeout(timeout)
                .buildAsync(session.webSocketUri(), listener),
            timeout,
            "connect to " + session.webSocketUri());

    String sessionId = await(router.authentication(), timeout, "authenticate");

    return new RuntimeConnection(router, webSocket, sessionId);
  }

  private static <T> T await(CompletableFuture<T> future, Duration timeout, String action) {
    try {
      return future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ConnectionClosedException("Interrupted while trying to " + action + ".", e);
    } catch (TimeoutException e) {
      throw new ConnectionClosedException(
          "Timed out after " + timeout.toMillis() + " ms trying to " + action + ".", e);
    } catch (ExecutionException | CompletionException e) {
      throw unwrap(e.getCause(), "Unable to " + action + ".");
    }
  }

  private static RuntimeException unwrap(Throwable cause, String message) {
    if (cause instanceof CommandFailedException failure) {
      return failure;
    }

    if (cause instanceof ConnectionClosedException closed) {
      return closed;
    }

    return new ConnectionClosedException(message, cause);
  }

  public static Parameters requestFrame(String requestId, String command, Parameters parameters) {
    return Parameters.of()
        .with("id", requestId)
        .with("type", "request")
        .with("command", command)
        .with("params", parameters);
  }

  public String sessionId() {
    return this.sessionId;
  }

  public boolean isOpen() {
    return !this.webSocket.isInputClosed() && !this.webSocket.isOutputClosed();
  }

  public void addEventListener(Consumer<RuntimeEvent> listener) {
    this.router.addEventListener(listener);
  }

  public void removeEventListener(Consumer<RuntimeEvent> listener) {
    this.router.removeEventListener(listener);
  }

  public JsonValue send(String command, Parameters parameters, Duration timeout) {
    return this.submit(command, parameters, timeout).get();
  }

  public Supplier<JsonValue> submit(String command, Parameters parameters, Duration timeout) {
    String requestId = this.router.nextRequestId();
    CompletableFuture<JsonValue> result = this.router.expect(requestId, command);
    Parameters frame = requestFrame(requestId, command, parameters);

    try {
      // java.net.http.WebSocket refuses a send while an earlier one is still in flight.
      synchronized (this.sendLock) {
        await(this.webSocket.sendText(frame.toJson(), true), timeout, "send " + command);
      }
    } catch (ConnectionClosedException e) {
      this.router.forget(requestId);
      throw this.failWhenFrozen(e);
    }

    return () -> this.awaitResponse(requestId, result, command, timeout);
  }

  private JsonValue awaitResponse(
      String requestId, CompletableFuture<JsonValue> result, String command, Duration timeout) {
    try {
      return await(result, timeout, "run " + command);
    } catch (ConnectionClosedException e) {
      throw this.failWhenFrozen(e);
    } finally {
      this.router.forget(requestId);
    }
  }

  private ConnectionClosedException failWhenFrozen(ConnectionClosedException closed) {
    if (closed.getCause() instanceof TimeoutException) {
      this.fail("The client is frozen: " + closed.getMessage());
    }

    return closed;
  }

  public BinaryFrame binaryFrame(String frameId, Duration timeout) {
    CompletableFuture<BinaryFrame> frame = this.router.expectBinaryFrame(frameId);

    try {
      return await(frame, timeout, "receive the binary frame " + frameId);
    } finally {
      this.router.forgetBinaryFrame(frameId);
    }
  }

  public void fail(String reason) {
    this.router.closed(new ConnectionClosedException(reason));
    this.webSocket.abort();
  }

  @Override
  public void close() {
    FrameListener.closeNormally(this.webSocket);
    this.router.closed(new ConnectionClosedException("The connection was closed by the runner."));
  }
}
