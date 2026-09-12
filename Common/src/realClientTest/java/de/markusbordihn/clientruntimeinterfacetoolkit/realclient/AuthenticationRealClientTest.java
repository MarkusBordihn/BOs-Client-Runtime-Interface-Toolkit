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

package de.markusbordihn.clientruntimeinterfacetoolkit.realclient;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthenticationRealClientTest {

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
    try (RealClientWebSocket webSocket =
        RealClientWebSocket.authenticatedByHeader(this.client, this.httpClient)) {
      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame opens the session")
  void authenticationFrameOpensSession() throws InterruptedException {
    try (RealClientWebSocket webSocket =
        RealClientWebSocket.unauthenticated(this.client, this.httpClient)) {
      webSocket.sendAuthentication(this.client.secret());

      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame with a wrong secret is refused")
  void authenticationFrameWithWrongSecretIsRefused() throws InterruptedException {
    try (RealClientWebSocket webSocket =
        RealClientWebSocket.unauthenticated(this.client, this.httpClient)) {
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

  private HttpResponse<String> requestStatus(String authorizationHeader)
      throws IOException, InterruptedException {
    HttpRequest.Builder request = HttpRequest.newBuilder(this.client.statusUri()).GET();
    if (authorizationHeader != null) {
      request.header("Authorization", authorizationHeader);
    }

    return this.httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }
}
