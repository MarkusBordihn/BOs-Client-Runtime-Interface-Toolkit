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
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionRotateClientTest {

  private static final long REFUSAL_TIMEOUT_MILLIS = 1_000L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-014 A rotated secret replaces the old one everywhere at once")
  void rotatedSecretReplacesTheOldOneEverywhere() throws IOException, InterruptedException {
    String previousSecret = this.client.secret();

    try (ClientWebSocket webSocket = this.authenticated()) {
      webSocket.sendRequest("rotate", SessionRotateCommandHandler.COMMAND);
      JsonObject message = webSocket.receive();

      Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
      JsonObject result = message.getAsJsonObject("result");
      String rotatedSecret = result.get("secret").getAsString();

      Assertions.assertNotEquals(previousSecret, rotatedSecret);
      Assertions.assertFalse(result.get("rotatedAt").getAsString().isBlank());

      RunningClient rewritten = RunningClient.required();
      Assertions.assertEquals(rotatedSecret, rewritten.secret());
      Assertions.assertEquals(this.client.port(), rewritten.port());

      Assertions.assertEquals(401, this.statusStatusCode("Bearer " + previousSecret));
      Assertions.assertEquals(200, this.statusStatusCode(rewritten.bearerHeader()));

      webSocket.sendRequest("after-rotate", StatusCommandHandler.COMMAND);
      Assertions.assertEquals("response", webSocket.receive().get("type").getAsString());
    }
  }

  @Test
  @DisplayName("TC-014 A new session cannot authenticate with a secret that was rotated away")
  void newSessionCannotAuthenticateWithARotatedSecret() throws InterruptedException {
    String previousSecret = this.client.secret();

    try (ClientWebSocket webSocket = this.authenticated()) {
      webSocket.sendRequest("rotate", SessionRotateCommandHandler.COMMAND);
      Assertions.assertEquals("response", webSocket.receive().get("type").getAsString());
    }

    try (ClientWebSocket webSocket =
        ClientWebSocket.authenticatedByHeader(this.rotatedTo(previousSecret), this.httpClient)) {
      Assertions.assertNull(
          webSocket.receiveWithin(REFUSAL_TIMEOUT_MILLIS),
          "The rotated secret still authenticated a new session.");

      webSocket.sendAuthentication(previousSecret);
      JsonObject refusal = webSocket.receive();

      Assertions.assertEquals("error", refusal.get("type").getAsString(), refusal.toString());
      Assertions.assertEquals(
          ApiErrorCode.UNAUTHORIZED.name(),
          refusal.getAsJsonObject("error").get("code").getAsString());
    }
  }

  @Test
  @DisplayName("The rotated secret never leaves the session it was asked for")
  void rotatedSecretNeverLeavesTheAskingSession() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.authenticated()) {
      webSocket.sendRequest("rotate", SessionRotateCommandHandler.COMMAND);
      String rotatedSecret =
          webSocket.receive().getAsJsonObject("result").get("secret").getAsString();

      HttpResponse<String> status = this.sendStatusRequest("Bearer " + rotatedSecret);

      Assertions.assertEquals(200, status.statusCode());
      Assertions.assertFalse(status.body().contains(rotatedSecret));
    }
  }

  private RunningClient rotatedTo(String secret) {
    RunningClient current = RunningClient.required();
    return new RunningClient(
        current.port(),
        secret,
        current.processId(),
        current.loader(),
        current.schemaVersion(),
        current.apiVersion(),
        current.toolkitVersion(),
        current.minecraftVersion());
  }

  private ClientWebSocket authenticated() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private int statusStatusCode(String authorizationHeader)
      throws IOException, InterruptedException {
    return this.sendStatusRequest(authorizationHeader).statusCode();
  }

  private HttpResponse<String> sendStatusRequest(String authorizationHeader)
      throws IOException, InterruptedException {
    return this.httpClient.send(
        HttpRequest.newBuilder(this.client.statusUri())
            .header("Authorization", authorizationHeader)
            .GET()
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }
}
