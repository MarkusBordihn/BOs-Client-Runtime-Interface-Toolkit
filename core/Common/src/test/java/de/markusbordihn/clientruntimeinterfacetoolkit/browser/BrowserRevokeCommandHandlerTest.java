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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AdvancingClock;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BrowserRevokeCommandHandlerTest {

  private static final String ORIGIN = "https://overlay.example";
  private static final String OTHER_ORIGIN = "https://other.example";

  private final OriginGrantService grantService = new OriginGrantService(new AdvancingClock());
  private final BrowserRevokeCommandHandler handler =
      new BrowserRevokeCommandHandler(this.grantService);

  private void pair(String origin) {
    PairingRequest request = this.grantService.request(origin).orElseThrow();
    this.grantService.confirm(request.pairingId(), request.code(), origin).orElseThrow();
  }

  @Test
  @DisplayName("Revoking ends one grant and lists the origins still granted")
  void revokingEndsOneGrantAndListsTheRest() {
    this.pair(ORIGIN);
    this.pair(OTHER_ORIGIN);

    JsonObject result =
        CommandFixtures.resultOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("origin", ORIGIN)));

    Assertions.assertTrue(result.get("revoked").getAsBoolean());
    Assertions.assertEquals(ORIGIN, result.get("origin").getAsString());
    JsonArray grantedOrigins = result.getAsJsonArray("grantedOrigins");
    Assertions.assertEquals(1, grantedOrigins.size());
    JsonObject remaining = grantedOrigins.get(0).getAsJsonObject();
    Assertions.assertEquals(OTHER_ORIGIN, remaining.get("origin").getAsString());
    Assertions.assertTrue(remaining.has("expiresAt"));
    Assertions.assertFalse(this.grantService.granted(ORIGIN));
  }

  @Test
  @DisplayName("Revoking an origin without a grant reports nothing revoked")
  void revokingAnUngrantedOriginReportsNothingRevoked() {
    JsonObject result =
        CommandFixtures.resultOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("origin", ORIGIN)));

    Assertions.assertFalse(result.get("revoked").getAsBoolean());
    Assertions.assertEquals(0, result.getAsJsonArray("grantedOrigins").size());
  }

  @Test
  @DisplayName("A missing or malformed origin is refused as invalid")
  void missingOrMalformedOriginIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(CommandFixtures.handled(this.handler, new JsonObject())));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("origin", "overlay"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.handler, CommandFixtures.params("{\"origin\":[]}"))));
  }

  @Test
  @DisplayName("A granted browser page cannot end a grant, not even its own")
  void observingSessionCannotRevoke() {
    this.pair(ORIGIN);
    CommandContext observing = CommandFixtures.context();
    observing.session().markAuthenticated(SessionAccessScope.OBSERVING);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.handler, observing, CommandFixtures.params("origin", ORIGIN))));
    Assertions.assertTrue(this.grantService.granted(ORIGIN));
  }
}
