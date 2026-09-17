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
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.PairingAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BrowserAccessClientTest {

  private static final String OVERLAY_ORIGIN = "https://overlay.example";
  private static final long CLOSE_TIMEOUT_MILLIS = 5_000L;
  private static final long CLOSE_POLL_MILLIS = 50L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static JsonObject action(PairingAction pairingAction) {
    JsonObject params = new JsonObject();
    params.addProperty("action", pairingAction.wireName());
    return params;
  }

  private static JsonObject result(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
    return message.getAsJsonObject("result");
  }

  private static void assertRefused(JsonObject message, ApiErrorCode code) {
    Assertions.assertEquals("error", message.get("type").getAsString(), message.toString());
    Assertions.assertEquals(
        code.name(),
        message.getAsJsonObject("error").get("code").getAsString(),
        message.toString());
  }

  private static void assertClosesSoon(ClientWebSocket webSocket) throws InterruptedException {
    long deadline = System.currentTimeMillis() + CLOSE_TIMEOUT_MILLIS;
    while (webSocket.isOpen() && System.currentTimeMillis() < deadline) {
      Thread.sleep(CLOSE_POLL_MILLIS);
    }

    Assertions.assertFalse(webSocket.isOpen(), "The session of the ended grant is still open.");
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @AfterEach
  void endEveryGrant() throws InterruptedException {
    try (ClientWebSocket owner = this.owner()) {
      this.revoke(owner, OVERLAY_ORIGIN);
    }
  }

  @Test
  @DisplayName("The client serves no page of its own, only its API")
  void noPageIsServed() throws IOException, InterruptedException {
    Assertions.assertEquals(
        ApiErrorCode.UNKNOWN_COMMAND.httpStatus(), this.get(this.client.rootUri()).statusCode());
  }

  @Test
  @DisplayName("A page with no grant may ask to be paired and read nothing until it is")
  void pageWithoutAGrantMayOnlyPair() throws InterruptedException {
    try (ClientWebSocket page = this.overlayPage()) {
      page.sendRequest("status", StatusCommandHandler.COMMAND);
      assertRefused(page.receive(), ApiErrorCode.UNAUTHORIZED);

      page.sendRequest("pair", BrowserPairCommandHandler.COMMAND, action(PairingAction.REQUEST));
      JsonObject requested = result(page.receive());

      Assertions.assertEquals(OVERLAY_ORIGIN, requested.get("origin").getAsString());
      Assertions.assertTrue(requested.get("token").isJsonNull(), requested.toString());
    }
  }

  @Test
  @DisplayName("A granted page reads the client and is refused every command that drives it")
  void grantedPageReadsButNeverDrives() throws InterruptedException {
    try (ClientWebSocket owner = this.owner();
        ClientWebSocket page = this.overlayPage()) {
      this.authenticateByGrant(page, owner);

      page.sendRequest("status", StatusCommandHandler.COMMAND);
      Assertions.assertEquals(
          this.client.toolkitVersion(), result(page.receive()).get("toolkitVersion").getAsString());

      page.sendRequest("key", KeyInputAction.COMMAND);
      assertRefused(page.receive(), ApiErrorCode.POLICY_DENIED);
    }
  }

  @Test
  @DisplayName("A granted page is named in the status answer, its token never is")
  void grantedOriginIsNamedInStatus() throws InterruptedException {
    try (ClientWebSocket owner = this.owner();
        ClientWebSocket page = this.overlayPage()) {
      String token = this.authenticateByGrant(page, owner);

      owner.sendRequest("status", StatusCommandHandler.COMMAND);
      JsonObject status = result(owner.receive());
      JsonObject granted = status.getAsJsonArray("grantedOrigins").get(0).getAsJsonObject();

      Assertions.assertEquals(OVERLAY_ORIGIN, granted.get("origin").getAsString());
      Assertions.assertFalse(granted.get("expiresAt").getAsString().isBlank());
      Assertions.assertFalse(
          status.toString().contains(token), "A grant token reached the status.");
    }
  }

  @Test
  @DisplayName("A revoked grant closes its session and its token opens no new one")
  void revokedGrantIsRefused() throws InterruptedException {
    try (ClientWebSocket owner = this.owner();
        ClientWebSocket page = this.overlayPage()) {
      String token = this.authenticateByGrant(page, owner);

      Assertions.assertTrue(this.revoke(owner, OVERLAY_ORIGIN));
      assertClosesSoon(page);

      try (ClientWebSocket returning = this.overlayPage()) {
        returning.sendAuthentication(token);
        assertRefused(returning.receive(), ApiErrorCode.UNAUTHORIZED);
      }
    }
  }

  @Test
  @DisplayName("A token of a grant that ended is refused, even while the origin holds a new one")
  void tokenOfAnEndedGrantIsRefused() throws InterruptedException {
    try (ClientWebSocket owner = this.owner()) {
      String endedToken;
      try (ClientWebSocket page = this.overlayPage()) {
        endedToken = this.authenticateByGrant(page, owner);
      }

      try (ClientWebSocket page = this.overlayPage()) {
        this.authenticateByGrant(page, owner);
      }

      try (ClientWebSocket page = this.overlayPage()) {
        page.sendAuthentication(endedToken);
        assertRefused(page.receive(), ApiErrorCode.UNAUTHORIZED);
      }
    }
  }

  private String authenticateByGrant(ClientWebSocket page, ClientWebSocket owner)
      throws InterruptedException {
    page.sendRequest("pair", BrowserPairCommandHandler.COMMAND, action(PairingAction.REQUEST));
    JsonObject requested = result(page.receive());

    JsonObject allowParams = action(PairingAction.ALLOW);
    allowParams.addProperty("pairingId", requested.get("pairingId").getAsString());
    owner.sendRequest("allow", BrowserPairCommandHandler.COMMAND, allowParams);
    JsonObject allowed = result(owner.receive());

    Assertions.assertEquals(OVERLAY_ORIGIN, allowed.get("origin").getAsString());
    Assertions.assertEquals(
        SessionAccessScope.OBSERVING.wireName(), allowed.get("accessScope").getAsString());

    page.sendAuthentication(allowed.get("token").getAsString());
    Assertions.assertEquals("auth.ok", page.receive().get("type").getAsString());

    return allowed.get("token").getAsString();
  }

  private boolean revoke(ClientWebSocket owner, String origin) throws InterruptedException {
    JsonObject params = new JsonObject();
    params.addProperty("origin", origin);
    owner.sendRequest("revoke", BrowserRevokeCommandHandler.COMMAND, params);

    return result(owner.receive()).get("revoked").getAsBoolean();
  }

  private ClientWebSocket owner() throws InterruptedException {
    ClientWebSocket owner = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", owner.receive().get("type").getAsString());

    return owner;
  }

  private ClientWebSocket overlayPage() {
    return ClientWebSocket.fromOrigin(this.client, this.httpClient, OVERLAY_ORIGIN);
  }

  private HttpResponse<String> get(URI uri) throws IOException, InterruptedException {
    return this.httpClient.send(
        HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
  }
}
