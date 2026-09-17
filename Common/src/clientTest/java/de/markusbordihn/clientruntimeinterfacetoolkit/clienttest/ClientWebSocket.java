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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;

final class ClientWebSocket implements AutoCloseable {

  private static final long RECEIVE_TIMEOUT_MILLIS = 10_000L;

  private final BlockingQueue<String> receivedMessages = new LinkedBlockingQueue<>();
  private final BlockingQueue<byte[]> receivedBinaryFrames = new LinkedBlockingQueue<>();
  private final WebSocket webSocket;

  private ClientWebSocket(
      RunningClient client, HttpClient httpClient, boolean sendAuthorizationHeader, String origin) {
    WebSocket.Builder builder = httpClient.newWebSocketBuilder();
    if (sendAuthorizationHeader) {
      builder.header("Authorization", client.bearerHeader());
    }
    if (origin != null) {
      builder.header("Origin", origin);
    }
    this.webSocket = builder.buildAsync(client.webSocketUri(), new MessageCollector()).join();
  }

  static ClientWebSocket authenticatedByHeader(RunningClient client, HttpClient httpClient) {
    return new ClientWebSocket(client, httpClient, true, null);
  }

  static ClientWebSocket authenticatedByHeaderFromOrigin(
      RunningClient client, HttpClient httpClient, String origin) {
    return new ClientWebSocket(client, httpClient, true, origin);
  }

  static ClientWebSocket unauthenticated(RunningClient client, HttpClient httpClient) {
    return new ClientWebSocket(client, httpClient, false, null);
  }

  static ClientWebSocket fromOrigin(RunningClient client, HttpClient httpClient, String origin) {
    return new ClientWebSocket(client, httpClient, false, origin);
  }

  void sendAuthentication(String secret) {
    this.send("{\"type\":\"auth\",\"secret\":\"" + secret + "\"}");
  }

  void sendRequest(String id, String command) {
    this.send("{\"id\":\"" + id + "\",\"type\":\"request\",\"command\":\"" + command + "\"}");
  }

  void sendRequest(String id, String command, JsonObject params) {
    this.send(
        "{\"id\":\""
            + id
            + "\",\"type\":\"request\",\"command\":\""
            + command
            + "\",\"params\":"
            + params
            + "}");
  }

  JsonObject receive() throws InterruptedException {
    String message = this.receivedMessages.poll(RECEIVE_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    Assertions.assertNotNull(
        message, "No message arrived within " + RECEIVE_TIMEOUT_MILLIS + " ms.");

    return JsonParser.parseString(message).getAsJsonObject();
  }

  JsonObject receiveWithin(long timeoutMillis) throws InterruptedException {
    String message = this.receivedMessages.poll(timeoutMillis, TimeUnit.MILLISECONDS);
    if (message == null) {
      return null;
    }

    return JsonParser.parseString(message).getAsJsonObject();
  }

  byte[] receiveBinaryFrame() throws InterruptedException {
    byte[] frame = this.receivedBinaryFrames.poll(RECEIVE_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    Assertions.assertNotNull(
        frame, "No binary frame arrived within " + RECEIVE_TIMEOUT_MILLIS + " ms.");

    return frame;
  }

  boolean isOpen() {
    return !this.webSocket.isInputClosed() && !this.webSocket.isOutputClosed();
  }

  @Override
  public void close() {
    if (!this.webSocket.isOutputClosed()) {
      this.webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Test finished.").join();
    }
    this.webSocket.abort();
  }

  private void send(String text) {
    this.webSocket.sendText(text, true).join();
  }

  private final class MessageCollector implements WebSocket.Listener {

    private final StringBuilder pendingText = new StringBuilder();
    private final ByteArrayOutputStream pendingBinary = new ByteArrayOutputStream();

    @Override
    public void onOpen(WebSocket webSocket) {
      webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
      this.pendingText.append(data);
      if (last) {
        ClientWebSocket.this.receivedMessages.add(this.pendingText.toString());
        this.pendingText.setLength(0);
      }
      webSocket.request(1);

      return null;
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
      byte[] part = new byte[data.remaining()];
      data.get(part);
      this.pendingBinary.writeBytes(part);
      if (last) {
        ClientWebSocket.this.receivedBinaryFrames.add(this.pendingBinary.toByteArray());
        this.pendingBinary.reset();
      }
      webSocket.request(1);

      return null;
    }
  }
}
