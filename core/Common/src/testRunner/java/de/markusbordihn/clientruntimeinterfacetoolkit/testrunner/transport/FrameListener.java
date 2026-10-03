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

import java.io.ByteArrayOutputStream;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

final class FrameListener implements WebSocket.Listener {

  private static final int NORMAL_CLOSURE = 1000;
  private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(2);

  private final Consumer<String> textFrames;
  private final Consumer<byte[]> binaryFrames;
  private final Consumer<ConnectionClosedException> closed;
  private final StringBuilder partialText = new StringBuilder();
  private final ByteArrayOutputStream partialBinary = new ByteArrayOutputStream();

  FrameListener(
      Consumer<String> textFrames,
      Consumer<byte[]> binaryFrames,
      Consumer<ConnectionClosedException> closed) {
    this.textFrames = textFrames;
    this.binaryFrames = binaryFrames;
    this.closed = closed;
  }

  static void closeNormally(WebSocket webSocket) {
    if (!webSocket.isOutputClosed()) {
      webSocket
          .sendClose(NORMAL_CLOSURE, "done")
          .orTimeout(CLOSE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
          .exceptionally(cause -> null)
          .join();
    }

    webSocket.abort();
  }

  @Override
  public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
    this.partialText.append(data);
    if (last) {
      String frame = this.partialText.toString();
      this.partialText.setLength(0);
      this.textFrames.accept(frame);
    }

    webSocket.request(1);

    return null;
  }

  @Override
  public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
    byte[] chunk = new byte[data.remaining()];
    data.get(chunk);
    this.partialBinary.writeBytes(chunk);
    if (last) {
      byte[] frame = this.partialBinary.toByteArray();
      this.partialBinary.reset();
      this.binaryFrames.accept(frame);
    }

    webSocket.request(1);

    return null;
  }

  @Override
  public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
    this.closed.accept(
        new ConnectionClosedException(
            "The client closed the connection: " + statusCode + " " + reason));

    return null;
  }

  @Override
  public void onError(WebSocket webSocket, Throwable error) {
    this.closed.accept(new ConnectionClosedException("The connection failed.", error));
  }
}
