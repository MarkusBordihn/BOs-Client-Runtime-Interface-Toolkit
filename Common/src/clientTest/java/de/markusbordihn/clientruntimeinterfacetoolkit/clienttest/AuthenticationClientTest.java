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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthenticationClientTest {

  private static final String WRONG_SECRET = "not-the-session-secret";

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-003 Status without an authorization header is refused with 401")
  void statusWithoutAuthorizationHeaderIsRefused() throws IOException, InterruptedException {
    Assertions.assertEquals(401, this.requestStatus(null).statusCode());
  }

  @Test
  @DisplayName("TC-003 Status with a wrong secret is refused with 401")
  void statusWithWrongSecretIsRefused() throws IOException, InterruptedException {
    Assertions.assertEquals(401, this.requestStatus("Bearer " + WRONG_SECRET).statusCode());
  }

  @Test
  @DisplayName("TC-003 Status with the session secret is answered")
  void statusWithSessionSecretIsAnswered() throws IOException, InterruptedException {
    Assertions.assertEquals(200, this.requestStatus(this.client.bearerHeader()).statusCode());
  }

  @Test
  @DisplayName("TC-003 An authorization header on the upgrade opens the session")
  void authorizationHeaderOpensSession() throws InterruptedException {
    try (ClientWebSocket webSocket =
        ClientWebSocket.authenticatedByHeader(this.client, this.httpClient)) {
      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame opens the session")
  void authenticationFrameOpensSession() throws InterruptedException {
    try (ClientWebSocket webSocket =
        ClientWebSocket.unauthenticated(this.client, this.httpClient)) {
      webSocket.sendAuthentication(this.client.secret());

      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame with a wrong secret is refused")
  void authenticationFrameWithWrongSecretIsRefused() throws InterruptedException {
    try (ClientWebSocket webSocket =
        ClientWebSocket.unauthenticated(this.client, this.httpClient)) {
      webSocket.sendAuthentication(WRONG_SECRET);

      JsonObject message = webSocket.receive();
      Assertions.assertEquals("error", message.get("type").getAsString());
      Assertions.assertEquals(
          ApiErrorCode.UNAUTHORIZED.name(),
          message.getAsJsonObject("error").get("code").getAsString());
    }
  }

  @Test
  @DisplayName("An upgrade from a foreign origin is refused with 403")
  void upgradeFromForeignOriginIsRefused() {
    CompletionException failure =
        Assertions.assertThrows(
            CompletionException.class,
            () ->
                this.httpClient
                    .newWebSocketBuilder()
                    .header("Origin", "http://evil.example")
                    .header("Authorization", this.client.bearerHeader())
                    .buildAsync(this.client.webSocketUri(), new WebSocket.Listener() {})
                    .join());

    WebSocketHandshakeException handshakeFailure =
        Assertions.assertInstanceOf(WebSocketHandshakeException.class, failure.getCause());
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED.httpStatus(), handshakeFailure.getResponse().statusCode());
  }

  @Test
  @DisplayName("A status request from a foreign origin is refused with 403")
  void statusFromForeignOriginIsRefused() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.statusUri())
                .GET()
                .header("Origin", "http://evil.example")
                .header("Authorization", this.client.bearerHeader())
                .build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED.httpStatus(), response.statusCode());
  }

  @Test
  @DisplayName("A status request naming a foreign host is refused before the secret is looked at")
  void statusForForeignHostIsRefused() throws IOException {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED.httpStatus(),
        this.rawStatusCode(
            this.client.statusUri().getPath(),
            "evil.example:" + this.client.port(),
            List.of("Authorization: " + this.client.bearerHeader())));
  }

  @Test
  @DisplayName("An upgrade naming a foreign host is refused with 403")
  void upgradeForForeignHostIsRefused() throws IOException {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED.httpStatus(),
        this.rawStatusCode(
            this.client.webSocketUri().getPath(),
            "evil.example:" + this.client.port(),
            List.of(
                "Upgrade: websocket",
                "Connection: Upgrade",
                "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==",
                "Sec-WebSocket-Version: 13",
                "Authorization: " + this.client.bearerHeader())));
  }

  @Test
  @DisplayName("A status request naming the loopback host is answered")
  void statusForLoopbackHostIsAnswered() throws IOException {
    Assertions.assertEquals(
        200,
        this.rawStatusCode(
            this.client.statusUri().getPath(),
            "127.0.0.1:" + this.client.port(),
            List.of("Authorization: " + this.client.bearerHeader())));
  }

  private int rawStatusCode(String requestTarget, String hostHeader, List<String> extraHeaders)
      throws IOException {
    StringBuilder request = new StringBuilder();
    request.append("GET ").append(requestTarget).append(" HTTP/1.1\r\n");
    request.append("Host: ").append(hostHeader).append("\r\n");
    extraHeaders.forEach(header -> request.append(header).append("\r\n"));
    request.append("\r\n");

    try (Socket socket = new Socket()) {
      socket.connect(
          new InetSocketAddress(InetAddress.getLoopbackAddress(), this.client.port()),
          RunningClient.CONNECT_TIMEOUT_MILLIS);
      socket.setSoTimeout(RunningClient.CONNECT_TIMEOUT_MILLIS);
      socket.getOutputStream().write(request.toString().getBytes(StandardCharsets.US_ASCII));
      socket.getOutputStream().flush();

      BufferedReader reader =
          new BufferedReader(
              new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
      String statusLine = reader.readLine();
      Assertions.assertNotNull(statusLine, "The runtime interface answered nothing.");
      return Integer.parseInt(statusLine.split(" ")[1]);
    }
  }

  private HttpResponse<String> requestStatus(String authorizationHeader)
      throws IOException, InterruptedException {
    HttpRequest.Builder request = HttpRequest.newBuilder(this.client.statusUri()).GET();
    if (authorizationHeader != null) {
      request.header("Authorization", authorizationHeader);
    }

    return this.httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }
}
