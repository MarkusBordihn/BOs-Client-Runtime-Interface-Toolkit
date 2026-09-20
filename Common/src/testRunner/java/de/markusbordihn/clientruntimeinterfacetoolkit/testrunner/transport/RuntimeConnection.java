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
import java.io.ByteArrayOutputStream;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

public final class RuntimeConnection implements AutoCloseable {

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final int NORMAL_CLOSURE = 1000;
  private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(2);

  private final MessageRouter router;
  private final WebSocket webSocket;
  private final String sessionId;
  private final Object sendLock = new Object();

  private RuntimeConnection(MessageRouter router, WebSocket webSocket, String sessionId) {
    this.router = router;
    this.webSocket = webSocket;
    this.sessionId = sessionId;
  }

  public static RuntimeConnection open(SessionFile session, Duration timeout) {
    MessageRouter router = new MessageRouter();
    WebSocket webSocket =
        await(
            HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .header(AUTHORIZATION_HEADER, session.authorizationHeader())
                .connectTimeout(timeout)
                .buildAsync(session.webSocketUri(), new FrameListener(router)),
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
    String requestId = this.router.nextRequestId();
    CompletableFuture<JsonValue> result = this.router.expect(requestId, command);
    Parameters frame = requestFrame(requestId, command, parameters);

    try {
      // java.net.http.WebSocket refuses a send while an earlier one is still in flight.
      synchronized (this.sendLock) {
        await(this.webSocket.sendText(frame.toJson(), true), timeout, "send " + command);
      }

      return await(result, timeout, "run " + command);
    } finally {
      this.router.forget(requestId);
    }
  }

  public BinaryFrame binaryFrame(String frameId, Duration timeout) {
    CompletableFuture<BinaryFrame> frame = this.router.expectBinaryFrame(frameId);

    try {
      return await(frame, timeout, "receive the binary frame " + frameId);
    } finally {
      this.router.forgetBinaryFrame(frameId);
    }
  }

  @Override
  public void close() {
    if (!this.webSocket.isOutputClosed()) {
      this.webSocket
          .sendClose(NORMAL_CLOSURE, "done")
          .orTimeout(CLOSE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
          .exceptionally(cause -> null)
          .join();
    }

    this.webSocket.abort();
    this.router.closed(new ConnectionClosedException("The connection was closed by the runner."));
  }

  private static final class FrameListener implements WebSocket.Listener {

    private final MessageRouter router;
    private final StringBuilder partialFrame = new StringBuilder();
    private final ByteArrayOutputStream partialBinaryFrame = new ByteArrayOutputStream();

    private FrameListener(MessageRouter router) {
      this.router = router;
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
      this.partialFrame.append(data);
      if (last) {
        String frame = this.partialFrame.toString();
        this.partialFrame.setLength(0);
        this.router.accept(frame);
      }

      webSocket.request(1);

      return null;
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
      byte[] chunk = new byte[data.remaining()];
      data.get(chunk);
      this.partialBinaryFrame.writeBytes(chunk);
      if (last) {
        byte[] frame = this.partialBinaryFrame.toByteArray();
        this.partialBinaryFrame.reset();
        this.router.accept(frame);
      }

      webSocket.request(1);

      return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
      this.router.closed(
          new ConnectionClosedException(
              "The client closed the connection: " + statusCode + " " + reason));

      return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
      this.router.closed(new ConnectionClosedException("The connection failed.", error));
    }
  }
}
