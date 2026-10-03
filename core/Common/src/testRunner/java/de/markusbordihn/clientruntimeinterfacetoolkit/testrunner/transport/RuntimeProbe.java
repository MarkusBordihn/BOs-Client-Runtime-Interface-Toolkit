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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class RuntimeProbe implements AutoCloseable {

  public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(10);
  public static final Duration DEFAULT_RECEIVE_TIMEOUT = Duration.ofSeconds(10);

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String ORIGIN_HEADER = "Origin";
  private static final String BEARER_PREFIX = "Bearer ";

  private final BlockingQueue<String> textFrames = new LinkedBlockingQueue<>();
  private final BlockingQueue<byte[]> binaryFrames = new LinkedBlockingQueue<>();
  private final Duration receiveTimeout;

  private WebSocket webSocket;

  private RuntimeProbe(Duration receiveTimeout) {
    this.receiveTimeout = receiveTimeout;
  }

  public static Builder to(SessionFile session) {
    return new Builder(session.webSocketUri());
  }

  public static Builder to(URI webSocketUri) {
    return new Builder(webSocketUri);
  }

  public static RuntimeProbe authenticated(SessionFile session) {
    return to(session).withSecret(session.secret()).open();
  }

  public boolean isOpen() {
    return !this.webSocket.isInputClosed() && !this.webSocket.isOutputClosed();
  }

  public void send(String frame) {
    try {
      this.webSocket.sendText(frame, true).join();
    } catch (CompletionException e) {
      throw new ConnectionClosedException("Unable to send " + frame + ".", e.getCause());
    }
  }

  public void sendAuthentication(String secret) {
    this.send(Parameters.of().with("type", "auth").with("secret", secret).toJson());
  }

  public void sendRequest(String id, String command) {
    this.sendRequest(id, command, Parameters.EMPTY);
  }

  public void sendRequest(String id, String command, Parameters parameters) {
    Parameters frame =
        Parameters.of().with("id", id).with("type", "request").with("command", command);

    this.send(parameters.isEmpty() ? frame.toJson() : frame.with("params", parameters).toJson());
  }

  public JsonValue receive() {
    return this.receiveWithin(this.receiveTimeout)
        .orElseThrow(() -> new ConnectionClosedException(this.timedOutWaitingFor("message")));
  }

  public Optional<JsonValue> receiveWithin(Duration timeout) {
    return this.poll(this.textFrames, timeout).map(JsonValue::parse);
  }

  public byte[] receiveBinary() {
    return this.receiveBinaryWithin(this.receiveTimeout)
        .orElseThrow(() -> new ConnectionClosedException(this.timedOutWaitingFor("binary frame")));
  }

  public Optional<byte[]> receiveBinaryWithin(Duration timeout) {
    return this.poll(this.binaryFrames, timeout);
  }

  @Override
  public void close() {
    FrameListener.closeNormally(this.webSocket);
  }

  private String timedOutWaitingFor(String expected) {
    return "No " + expected + " arrived within " + this.receiveTimeout.toMillis() + " ms.";
  }

  private <T> Optional<T> poll(BlockingQueue<T> frames, Duration timeout) {
    try {
      return Optional.ofNullable(frames.poll(timeout.toMillis(), TimeUnit.MILLISECONDS));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ConnectionClosedException("Interrupted while waiting for a frame.", e);
    }
  }

  public static final class Builder {

    private final URI webSocketUri;
    private final Map<String, String> headers = new LinkedHashMap<>();

    private Duration connectTimeout = DEFAULT_CONNECT_TIMEOUT;
    private Duration receiveTimeout = DEFAULT_RECEIVE_TIMEOUT;

    private Builder(URI webSocketUri) {
      this.webSocketUri = webSocketUri;
    }

    public Builder withSecret(String secret) {
      return this.withHeader(AUTHORIZATION_HEADER, BEARER_PREFIX + secret);
    }

    public Builder withOrigin(String origin) {
      return this.withHeader(ORIGIN_HEADER, origin);
    }

    public Builder withHeader(String name, String value) {
      this.headers.put(name, value);

      return this;
    }

    public Builder withConnectTimeout(Duration connectTimeout) {
      this.connectTimeout = connectTimeout;

      return this;
    }

    public Builder withReceiveTimeout(Duration receiveTimeout) {
      this.receiveTimeout = receiveTimeout;

      return this;
    }

    public RuntimeProbe open() {
      RuntimeProbe probe = new RuntimeProbe(this.receiveTimeout);
      WebSocket.Builder builder =
          HttpClient.newHttpClient().newWebSocketBuilder().connectTimeout(this.connectTimeout);
      for (Map.Entry<String, String> header : this.headers.entrySet()) {
        builder.header(header.getKey(), header.getValue());
      }

      try {
        FrameListener listener =
            new FrameListener(probe.textFrames::add, probe.binaryFrames::add, closed -> {});
        probe.webSocket = builder.buildAsync(this.webSocketUri, listener).join();
      } catch (CompletionException e) {
        throw new ConnectionClosedException(
            "Unable to connect to " + this.webSocketUri + ".", e.getCause());
      }

      return probe;
    }
  }
}
