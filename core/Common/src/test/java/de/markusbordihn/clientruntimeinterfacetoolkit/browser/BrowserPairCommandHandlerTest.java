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

package de.markusbordihn.clientruntimeinterfacetoolkit.browser;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AdvancingClock;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class BrowserPairCommandHandlerTest {

  private static final String ORIGIN = "https://overlay.example";

  private final OriginGrantService grantService = new OriginGrantService(new AdvancingClock());
  private final BrowserPairCommandHandler handler =
      new BrowserPairCommandHandler(this.grantService);

  private static CommandContext browserContext() {
    Session session =
        new Session(
            "browser",
            Mockito.mock(Session.Channel.class),
            ORIGIN,
            new RequestRateLimiter(100, 200, () -> 0L));
    return new CommandContext(session, ConnectionMode.SINGLEPLAYER, "r1");
  }

  private static JsonObject confirmParams(String pairingId, String code) {
    JsonObject params = CommandFixtures.params("action", "confirm");
    params.addProperty("pairingId", pairingId);
    params.addProperty("code", code);

    return params;
  }

  @Test
  @DisplayName("Pairing is the one browser command a session may send before it authenticated")
  void pairingIsAllowedBeforeAuthentication() {
    Assertions.assertTrue(this.handler.allowsUnauthenticatedSession());
  }

  @Test
  @DisplayName("A missing or unknown action is refused as invalid")
  void missingOrUnknownActionIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, browserContext(), new JsonObject())));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.handler, browserContext(), CommandFixtures.params("action", "grant"))));
  }

  @Test
  @DisplayName("A request names the pairing and hands out neither the code nor a token")
  void requestNamesThePairingWithoutCodeOrToken() {
    JsonObject result =
        CommandFixtures.resultOf(
            CommandFixtures.handled(
                this.handler, browserContext(), CommandFixtures.params("action", "request")));

    Assertions.assertEquals("request", result.get("action").getAsString());
    Assertions.assertEquals(ORIGIN, result.get("origin").getAsString());
    Assertions.assertFalse(result.get("pairingId").getAsString().isEmpty());
    Assertions.assertTrue(result.get("token").isJsonNull());
    Assertions.assertTrue(result.get("accessScope").isJsonNull());
    Assertions.assertFalse(result.has("code"));
  }

  @Test
  @DisplayName("A request or a confirmation without a browser origin is denied")
  void pairingWithoutAnOriginIsDenied() {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("action", "request"))));
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, confirmParams("p1", "123456"))));
  }

  @Test
  @DisplayName("The right code grants an observing token and downgrades the session to observing")
  void rightCodeGrantsAnObservingToken() {
    CommandContext context = browserContext();
    PairingRequest request = this.grantService.request(ORIGIN).orElseThrow();

    JsonObject result =
        CommandFixtures.resultOf(
            CommandFixtures.handled(
                this.handler, context, confirmParams(request.pairingId(), request.code())));

    Assertions.assertEquals("confirm", result.get("action").getAsString());
    Assertions.assertEquals(request.pairingId(), result.get("pairingId").getAsString());
    Assertions.assertFalse(result.get("token").getAsString().isEmpty());
    Assertions.assertEquals("observing", result.get("accessScope").getAsString());
    Assertions.assertEquals(SessionAccessScope.OBSERVING, context.session().accessScope());
    Assertions.assertTrue(this.grantService.granted(ORIGIN));
  }

  @Test
  @DisplayName("A wrong code is denied and a confirmation without id or code is invalid")
  void wrongOrIncompleteConfirmationIsRefused() {
    PairingRequest request = this.grantService.request(ORIGIN).orElseThrow();
    String wrongCode = request.code().equals("000000") ? "111111" : "000000";

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.handler, browserContext(), confirmParams(request.pairingId(), wrongCode))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.handler, browserContext(), CommandFixtures.params("action", "confirm"))));
    Assertions.assertFalse(this.grantService.granted(ORIGIN));
  }

  @Test
  @DisplayName("A driver holding the secret allows a waiting pairing without the code")
  void driverAllowsAWaitingPairing() {
    PairingRequest request = this.grantService.request(ORIGIN).orElseThrow();
    JsonObject params = CommandFixtures.params("action", "allow");
    params.addProperty("pairingId", request.pairingId());

    JsonObject result = CommandFixtures.resultOf(CommandFixtures.handled(this.handler, params));

    Assertions.assertEquals("allow", result.get("action").getAsString());
    Assertions.assertEquals(ORIGIN, result.get("origin").getAsString());
    Assertions.assertEquals("observing", result.get("accessScope").getAsString());
    Assertions.assertTrue(this.grantService.granted(ORIGIN));
  }

  @Test
  @DisplayName("Allowing needs the session secret, a pairing id and a waiting pairing")
  void allowingIsGuarded() {
    PairingRequest request = this.grantService.request(ORIGIN).orElseThrow();
    JsonObject params = CommandFixtures.params("action", "allow");
    params.addProperty("pairingId", request.pairingId());
    CommandContext observing = browserContext();
    observing.session().markAuthenticated(SessionAccessScope.OBSERVING);
    JsonObject unknown = CommandFixtures.params("action", "allow");
    unknown.addProperty("pairingId", "missing");

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(CommandFixtures.handled(this.handler, observing, params)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("action", "allow"))));
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(CommandFixtures.handled(this.handler, unknown)));
    Assertions.assertFalse(this.grantService.granted(ORIGIN));
  }
}
