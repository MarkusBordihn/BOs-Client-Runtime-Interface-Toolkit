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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.OriginAdmission;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OriginPolicyTest {

  private static final String FOREIGN_ORIGIN = "https://overlay.example";

  private final AdvancingClock clock = new AdvancingClock();
  private final OriginGrantService grantService = new OriginGrantService(this.clock);

  private OriginPolicy policyWith(ToolkitConfig config) {
    return new OriginPolicy(config, this.grantService);
  }

  private void grant(String origin) {
    PairingRequest request = this.grantService.request(origin).orElseThrow();
    this.grantService.confirm(request.pairingId(), request.code(), origin).orElseThrow();
  }

  @Test
  @DisplayName("A request without an origin header stays allowed")
  void missingOriginIsAllowed() {
    Assertions.assertEquals(
        OriginAdmission.ALLOWED, this.policyWith(ToolkitConfig.DEFAULT).admit(null, true));
  }

  @Test
  @DisplayName("A malformed origin is refused on every route")
  void malformedOriginIsRefused() {
    OriginPolicy policy = this.policyWith(ToolkitConfig.DEFAULT);

    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit("null", true));
    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit("*", true));
    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit("javascript:alert(1)", true));
  }

  @Test
  @DisplayName("An origin listed in allowed_origins is admitted")
  void listedOriginIsAllowed() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.ALLOWED_ORIGINS, FOREIGN_ORIGIN);

    Assertions.assertEquals(
        OriginAdmission.ALLOWED, this.policyWith(config).admit(FOREIGN_ORIGIN, false));
  }

  @Test
  @DisplayName("An origin with no grant may only reach the pairing route")
  void unknownOriginMayOnlyPair() {
    OriginPolicy policy = this.policyWith(ToolkitConfig.DEFAULT);

    Assertions.assertEquals(OriginAdmission.PAIRING_ONLY, policy.admit(FOREIGN_ORIGIN, true));
    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit(FOREIGN_ORIGIN, false));
  }

  @Test
  @DisplayName("A granted origin is admitted until its grant ends")
  void grantedOriginIsAllowedWhileTheGrantLives() {
    OriginPolicy policy = this.policyWith(ToolkitConfig.DEFAULT);
    this.grant(FOREIGN_ORIGIN);

    Assertions.assertEquals(OriginAdmission.ALLOWED, policy.admit(FOREIGN_ORIGIN, false));

    this.grantService.revoke(FOREIGN_ORIGIN);
    Assertions.assertEquals(OriginAdmission.PAIRING_ONLY, policy.admit(FOREIGN_ORIGIN, true));

    this.grant(FOREIGN_ORIGIN);
    this.clock.advance(OriginGrantService.GRANT_LIFETIME.plusSeconds(1));
    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit(FOREIGN_ORIGIN, false));
  }

  @Test
  @DisplayName("A grant for one origin admits no neighbour of it")
  void grantDoesNotSpreadToNeighbouringOrigins() {
    OriginPolicy policy = this.policyWith(ToolkitConfig.DEFAULT);
    this.grant(FOREIGN_ORIGIN);

    Assertions.assertEquals(
        OriginAdmission.REFUSED, policy.admit("https://overlay.example.evil", false));
    Assertions.assertEquals(OriginAdmission.REFUSED, policy.admit("http://overlay.example", false));
    Assertions.assertEquals(
        OriginAdmission.REFUSED, policy.admit("https://overlay.example:443", false));
  }
}
