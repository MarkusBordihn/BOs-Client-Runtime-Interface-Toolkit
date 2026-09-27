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

package de.markusbordihn.clientruntimeinterfacetoolkit.network;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SessionRegistryTest {

  private static final String ORIGIN = "https://example.com";

  private final SessionRegistry registry = new SessionRegistry();

  private Session session(String origin) {
    return new Session(
        this.registry.nextSessionId(),
        Mockito.mock(Session.Channel.class),
        origin,
        new RequestRateLimiter(10, 10, () -> 0L));
  }

  private void registerUnauthenticatedBrowserSessions() {
    for (int i = 0; i < SessionRegistry.MAX_UNAUTHENTICATED_BROWSER_SESSIONS; i++) {
      Assertions.assertTrue(this.registry.register(this.session(ORIGIN)));
    }
  }

  @Test
  @DisplayName("Refuses another unauthenticated browser session once the browser slots are taken")
  void refusesAnotherUnauthenticatedBrowserSession() {
    this.registerUnauthenticatedBrowserSessions();

    Assertions.assertFalse(this.registry.register(this.session(ORIGIN)));
  }

  @Test
  @DisplayName("Keeps the remaining slots for a client without an origin")
  void keepsTheRemainingSlotsForAClientWithoutAnOrigin() {
    this.registerUnauthenticatedBrowserSessions();

    Assertions.assertTrue(this.registry.register(this.session(null)));
  }

  @Test
  @DisplayName("An authenticated browser session frees its browser slot")
  void anAuthenticatedBrowserSessionFreesItsSlot() {
    Session first = this.session(ORIGIN);
    this.registry.register(first);
    this.registry.register(this.session(ORIGIN));
    first.markAuthenticated(SessionAccessScope.OBSERVING);

    Assertions.assertTrue(this.registry.register(this.session(ORIGIN)));
  }

  @Test
  @DisplayName("Refuses any session beyond the session limit")
  void refusesAnySessionBeyondTheLimit() {
    for (int i = 0; i < SessionRegistry.MAX_SESSIONS; i++) {
      Assertions.assertTrue(this.registry.register(this.session(null)));
    }

    Assertions.assertFalse(this.registry.register(this.session(null)));
  }
}
