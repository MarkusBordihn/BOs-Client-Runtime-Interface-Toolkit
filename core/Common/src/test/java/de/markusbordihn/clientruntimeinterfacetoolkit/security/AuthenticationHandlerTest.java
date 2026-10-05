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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthenticationHandlerTest {

  private static final String SECRET = "correct-horse-battery-staple";

  private final AuthenticationHandler authenticationHandler =
      new AuthenticationHandler(new SessionSecretService(SessionSecret.of(SECRET)));

  @Test
  @DisplayName("Bearer header is accepted regardless of the scheme casing")
  void bearerHeaderIsCaseInsensitive() {
    Assertions.assertTrue(this.authenticationHandler.matchesBearerHeader("Bearer " + SECRET));
    Assertions.assertTrue(this.authenticationHandler.matchesBearerHeader("bearer " + SECRET));
    Assertions.assertTrue(this.authenticationHandler.matchesBearerHeader("BEARER " + SECRET));
    Assertions.assertTrue(
        this.authenticationHandler.matchesBearerHeader("  Bearer " + SECRET + " "));
  }

  @Test
  @DisplayName("Bearer header is rejected when the scheme or the secret is wrong")
  void bearerHeaderIsRejectedForWrongSchemeOrSecret() {
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader("Basic " + SECRET));
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader("Bearer wrong"));
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader(SECRET));
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader("Bearer "));
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader(""));
    Assertions.assertFalse(this.authenticationHandler.matchesBearerHeader(null));
  }

  @Test
  @DisplayName("Empty and missing secrets never authenticate")
  void emptySecretNeverAuthenticates() {
    Assertions.assertTrue(this.authenticationHandler.matchesSecret(SECRET));
    Assertions.assertFalse(this.authenticationHandler.matchesSecret(""));
    Assertions.assertFalse(this.authenticationHandler.matchesSecret(null));
  }

  @Test
  @DisplayName("Failure limit is reached after three failed attempts")
  void failureLimitIsReachedAfterThreeAttempts() {
    Assertions.assertFalse(this.authenticationHandler.failureLimitReached(2));
    Assertions.assertTrue(
        this.authenticationHandler.failureLimitReached(AuthenticationHandler.MAX_FAILURES));
    Assertions.assertTrue(this.authenticationHandler.failureLimitReached(4));
  }

  @Test
  @DisplayName("String representation never exposes the secret")
  void stringRepresentationHidesSecret() {
    Assertions.assertFalse(this.authenticationHandler.toString().contains(SECRET));
  }
}
