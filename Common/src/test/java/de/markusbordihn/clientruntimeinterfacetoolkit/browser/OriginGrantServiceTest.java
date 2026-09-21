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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.BrowserAccessNotice;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.OriginGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AdvancingClock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OriginGrantServiceTest {

  private static final String ORIGIN = "https://overlay.example";
  private static final String OTHER_ORIGIN = "https://other.example";

  private final AdvancingClock clock = new AdvancingClock();
  private final OriginGrantService service = new OriginGrantService(this.clock);

  private OriginGrant pair(String origin) {
    PairingRequest request = this.service.request(origin).orElseThrow();
    return this.service.confirm(request.pairingId(), request.code(), origin).orElseThrow();
  }

  @Test
  @DisplayName("A pairing code is six digits and a fresh request replaces the pending one")
  void pairingCodeIsSixDigitsAndFresh() {
    PairingRequest first = this.service.request(ORIGIN).orElseThrow();
    Assertions.assertTrue(
        first.code().matches("\\d{" + OriginGrantService.PAIRING_CODE_DIGITS + "}"), first.code());

    PairingRequest second = this.service.request(ORIGIN).orElseThrow();

    Assertions.assertNotEquals(first.pairingId(), second.pairingId());
    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(first.pairingId(), first.code(), ORIGIN));
  }

  @Test
  @DisplayName("A pairing request never hands the code to the requesting page")
  void pairingRequestKeepsTheCodeOutOfItsOwnDescription() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();

    Assertions.assertFalse(request.toString().contains(request.code()));
  }

  @Test
  @DisplayName("A confirmed code grants a token bound to the requesting origin")
  void confirmedCodeGrantsATokenForTheOrigin() {
    OriginGrant grant = this.pair(ORIGIN);

    Assertions.assertEquals(ORIGIN, grant.origin());
    Assertions.assertTrue(this.service.granted(ORIGIN));
    Assertions.assertEquals(Optional.of(grant), this.service.find(grant.token(), ORIGIN));
  }

  @Test
  @DisplayName("A grant admits no other origin, whatever token is presented")
  void grantIsBoundToOneOrigin() {
    OriginGrant grant = this.pair(ORIGIN);

    Assertions.assertFalse(grant.admits(OTHER_ORIGIN));
    Assertions.assertEquals(Optional.empty(), this.service.find(grant.token(), OTHER_ORIGIN));
    Assertions.assertFalse(this.service.granted(OTHER_ORIGIN));
  }

  @Test
  @DisplayName("A grant lives for its lifetime and is refused after it")
  void grantExpiresOnItsOwn() {
    OriginGrant grant = this.pair(ORIGIN);

    this.clock.advance(OriginGrantService.GRANT_LIFETIME.minusSeconds(1));
    Assertions.assertTrue(this.service.granted(ORIGIN));

    this.clock.advance(Duration.ofSeconds(2));
    Assertions.assertFalse(this.service.granted(ORIGIN));
    Assertions.assertEquals(Optional.empty(), this.service.find(grant.token(), ORIGIN));
    Assertions.assertEquals(List.of(), this.service.grants());
  }

  @Test
  @DisplayName("An expired grant is reported once so its sessions can be closed")
  void expiredGrantIsReportedOnce() {
    List<OriginGrant> ended = new ArrayList<>();
    this.service.onGrantEnded(ended::add);
    this.pair(ORIGIN);

    this.service.expireOverdue();
    Assertions.assertEquals(List.of(), ended);

    this.clock.advance(OriginGrantService.GRANT_LIFETIME.plusSeconds(1));
    this.service.expireOverdue();
    this.service.expireOverdue();

    Assertions.assertEquals(1, ended.size());
    Assertions.assertEquals(ORIGIN, ended.get(0).origin());
  }

  @Test
  @DisplayName("Revoking a grant reports it and refuses its token right away")
  void revocationEndsTheGrant() {
    List<OriginGrant> ended = new ArrayList<>();
    this.service.onGrantEnded(ended::add);
    OriginGrant grant = this.pair(ORIGIN);

    Assertions.assertTrue(this.service.revoke(ORIGIN));
    Assertions.assertFalse(this.service.revoke(ORIGIN));
    Assertions.assertEquals(1, ended.size());
    Assertions.assertEquals(Optional.empty(), this.service.find(grant.token(), ORIGIN));
  }

  @Test
  @DisplayName("A wrong code burns the attempt")
  void wrongCodeBurnsTheAttempt() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();

    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(request.pairingId(), "000000", ORIGIN));
    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(request.pairingId(), request.code(), ORIGIN));
    Assertions.assertFalse(this.service.granted(ORIGIN));
  }

  @Test
  @DisplayName("A code confirmed from another origin is refused and burnt")
  void codeFromAnotherOriginIsRefused() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();

    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(request.pairingId(), request.code(), OTHER_ORIGIN));
    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(request.pairingId(), request.code(), ORIGIN));
  }

  @Test
  @DisplayName("A pairing code expires on its own")
  void pairingCodeExpires() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();

    this.clock.advance(OriginGrantService.PAIRING_CODE_LIFETIME.plusSeconds(1));

    Assertions.assertEquals(
        Optional.empty(), this.service.confirm(request.pairingId(), request.code(), ORIGIN));
  }

  @Test
  @DisplayName("The pending request store is bounded")
  void pendingRequestStoreIsBounded() {
    for (int i = 0; i < OriginGrantService.MAX_PENDING_REQUESTS; i++) {
      Assertions.assertTrue(this.service.request("https://overlay" + i + ".example").isPresent());
    }

    Assertions.assertEquals(Optional.empty(), this.service.request("https://one-too-many.example"));
  }

  @Test
  @DisplayName("The grant store is bounded and refuses one origin too many")
  void grantStoreIsBounded() {
    for (int i = 0; i < OriginGrantService.MAX_GRANTS; i++) {
      this.pair("https://overlay" + i + ".example");
    }

    Assertions.assertEquals(OriginGrantService.MAX_GRANTS, this.service.grants().size());
    Assertions.assertEquals(Optional.empty(), this.service.request("https://one-too-many.example"));
  }

  @Test
  @DisplayName("Pairing the same origin again replaces its grant instead of filling the store")
  void pairingTheSameOriginAgainReplacesItsGrant() {
    OriginGrant first = this.pair(ORIGIN);
    OriginGrant second = this.pair(ORIGIN);

    Assertions.assertEquals(1, this.service.grants().size());
    Assertions.assertEquals(Optional.empty(), this.service.find(first.token(), ORIGIN));
    Assertions.assertEquals(Optional.of(second), this.service.find(second.token(), ORIGIN));
  }

  @Test
  @DisplayName("A malformed origin never reaches the grant store")
  void malformedOriginIsRefused() {
    Assertions.assertEquals(Optional.empty(), this.service.request("*"));
    Assertions.assertEquals(Optional.empty(), this.service.request("null"));
    Assertions.assertEquals(Optional.empty(), this.service.request("https://over lay.example"));
    Assertions.assertEquals(Optional.empty(), this.service.request("https://" + "x".repeat(200)));
  }

  @Test
  @DisplayName("Allowing a waiting pairing grants its origin without the code")
  void allowingAWaitingPairingGrantsItsOrigin() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();

    OriginGrant grant = this.service.allow(request.pairingId()).orElseThrow();

    Assertions.assertEquals(ORIGIN, grant.origin());
    Assertions.assertEquals(Optional.of(grant), this.service.find(grant.token(), ORIGIN));
  }

  @Test
  @DisplayName("Allowing a pairing consumes it, so no unknown or expired id grants anything")
  void allowingConsumesThePairing() {
    PairingRequest request = this.service.request(ORIGIN).orElseThrow();
    this.service.allow(request.pairingId()).orElseThrow();

    Assertions.assertEquals(Optional.empty(), this.service.allow(request.pairingId()));
    Assertions.assertEquals(Optional.empty(), this.service.allow("p999"));
    Assertions.assertEquals(Optional.empty(), this.service.allow(null));

    PairingRequest overdue = this.service.request(OTHER_ORIGIN).orElseThrow();
    this.clock.advance(OriginGrantService.PAIRING_CODE_LIFETIME.plusSeconds(1));

    Assertions.assertEquals(Optional.empty(), this.service.allow(overdue.pairingId()));
  }

  @Test
  @DisplayName("The overlay notice names the pending code and every granted origin")
  void noticeNamesPendingCodeAndGrantedOrigins() {
    Assertions.assertEquals(BrowserAccessNotice.NONE, this.service.notice());

    this.pair(ORIGIN);
    PairingRequest pending = this.service.request(OTHER_ORIGIN).orElseThrow();
    BrowserAccessNotice notice = this.service.notice();

    Assertions.assertEquals(OTHER_ORIGIN, notice.pairingOrigin());
    Assertions.assertEquals(pending.code(), notice.pairingCode());
    Assertions.assertEquals(List.of(ORIGIN), notice.grantedOrigins());
  }
}
