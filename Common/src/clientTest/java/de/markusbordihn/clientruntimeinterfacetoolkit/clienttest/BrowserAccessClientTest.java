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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.PairingAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.BrowserApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.StatusApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BrowserPairResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GrantedOrigin;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeProbe;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class BrowserAccessClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String OVERLAY_ORIGIN = "https://overlay.example";
  private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration CLOSE_POLL_INTERVAL = Duration.ofMillis(50);

  private static Parameters action(PairingAction pairingAction) {
    return Parameters.of().with("action", pairingAction.wireName());
  }

  private static void assertRefused(JsonValue message, ApiErrorCode code) {
    Assertions.assertEquals("error", message.string("type"), message.toString());
    Assertions.assertEquals(code.name(), message.get("error").string("code"), message.toString());
  }

  private static void assertClosesSoon(RuntimeProbe page) throws InterruptedException {
    long deadline = System.nanoTime() + CLOSE_TIMEOUT.toNanos();
    while (page.isOpen() && System.nanoTime() < deadline) {
      Thread.sleep(CLOSE_POLL_INTERVAL.toMillis());
    }

    Assertions.assertFalse(page.isOpen(), "The session of the ended grant is still open.");
  }

  private static RuntimeProbe overlayPage() {
    return RuntimeProbe.to(CLIENT.session()).withOrigin(OVERLAY_ORIGIN).open();
  }

  private static BrowserPairResult requestPairing(RuntimeProbe page) {
    page.sendRequest("pair", BrowserApi.COMMAND_PAIR, action(PairingAction.REQUEST));
    JsonValue message = page.receive();
    Assertions.assertEquals("response", message.string("type"), message.toString());

    return BrowserPairResult.from(message.get("result"));
  }

  private static String authenticateByGrant(RuntimeProbe page) {
    BrowserPairResult requested = requestPairing(page);
    BrowserPairResult allowed =
        CLIENT.browser().pair(action(PairingAction.ALLOW).with("pairingId", requested.pairingId()));

    Assertions.assertEquals(OVERLAY_ORIGIN, allowed.origin());
    Assertions.assertEquals(
        Optional.of(SessionAccessScope.OBSERVING.wireName()), allowed.accessScope());

    String token = allowed.token().orElseThrow();
    page.sendAuthentication(token);
    Assertions.assertEquals("auth.ok", page.receive().string("type"));

    return token;
  }

  private static boolean revokeOverlayGrant() {
    return CLIENT.browser().revoke(Parameters.of().with("origin", OVERLAY_ORIGIN)).revoked();
  }

  @AfterEach
  void endEveryGrant() {
    revokeOverlayGrant();
  }

  @Test
  @DisplayName("The client serves no page of its own, only its API")
  void noPageIsServed() throws IOException, InterruptedException {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(URI.create(CLIENT.session().origin() + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(ApiErrorCode.UNKNOWN_COMMAND.httpStatus(), response.statusCode());
  }

  @Test
  @DisplayName("A page with no grant may ask to be paired and read nothing until it is")
  void pageWithoutAGrantMayOnlyPair() {
    try (RuntimeProbe page = overlayPage()) {
      page.sendRequest("status", StatusApi.COMMAND_GET);
      assertRefused(page.receive(), ApiErrorCode.UNAUTHORIZED);

      BrowserPairResult requested = requestPairing(page);

      Assertions.assertEquals(OVERLAY_ORIGIN, requested.origin());
      Assertions.assertEquals(Optional.empty(), requested.token());
    }
  }

  @Test
  @DisplayName("A granted page reads the client and is refused every command that drives it")
  void grantedPageReadsButNeverDrives() {
    try (RuntimeProbe page = overlayPage()) {
      authenticateByGrant(page);

      page.sendRequest("status", StatusApi.COMMAND_GET);
      JsonValue status = page.receive();
      Assertions.assertEquals("response", status.string("type"), status.toString());
      Assertions.assertEquals(
          CLIENT.session().toolkitVersion(), status.get("result").string("toolkitVersion"));

      page.sendRequest("key", KeyInputAction.COMMAND);
      assertRefused(page.receive(), ApiErrorCode.POLICY_DENIED);
    }
  }

  @Test
  @DisplayName("A granted page is named in the status answer, its token never is")
  void grantedOriginIsNamedInStatus() {
    try (RuntimeProbe page = overlayPage()) {
      String token = authenticateByGrant(page);

      StatusGetResult status = CLIENT.api().status().get();
      GrantedOrigin granted = status.grantedOrigins().get(0);

      Assertions.assertEquals(OVERLAY_ORIGIN, granted.origin());
      Assertions.assertFalse(granted.expiresAt().isBlank());
      Assertions.assertFalse(
          status.toString().contains(token), "A grant token reached the status.");
    }
  }

  @Test
  @DisplayName("A revoked grant closes its session and its token opens no new one")
  void revokedGrantIsRefused() throws InterruptedException {
    try (RuntimeProbe page = overlayPage()) {
      String token = authenticateByGrant(page);

      Assertions.assertTrue(revokeOverlayGrant());
      assertClosesSoon(page);

      try (RuntimeProbe returning = overlayPage()) {
        returning.sendAuthentication(token);
        assertRefused(returning.receive(), ApiErrorCode.UNAUTHORIZED);
      }
    }
  }

  @Test
  @DisplayName("A token of a grant that ended is refused, even while the origin holds a new one")
  void tokenOfAnEndedGrantIsRefused() {
    String endedToken;
    try (RuntimeProbe page = overlayPage()) {
      endedToken = authenticateByGrant(page);
    }

    try (RuntimeProbe page = overlayPage()) {
      authenticateByGrant(page);
    }

    try (RuntimeProbe page = overlayPage()) {
      page.sendAuthentication(endedToken);
      assertRefused(page.receive(), ApiErrorCode.UNAUTHORIZED);
    }
  }
}
