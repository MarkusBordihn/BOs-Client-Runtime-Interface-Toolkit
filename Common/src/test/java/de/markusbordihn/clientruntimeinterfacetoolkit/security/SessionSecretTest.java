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

import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionSecretTest {

  @Test
  @DisplayName("Generated secret carries 32 bytes of entropy")
  void generatedSecretCarries32Bytes() {
    SessionSecret secret = SessionSecret.generate();

    byte[] decoded = Base64.getUrlDecoder().decode(secret.value());
    Assertions.assertEquals(SessionSecret.BYTE_LENGTH, decoded.length);
  }

  @Test
  @DisplayName("Generated secret is URL safe and unpadded")
  void generatedSecretIsUrlSafe() {
    Assertions.assertTrue(SessionSecret.generate().value().matches("[A-Za-z0-9_-]+"));
  }

  @Test
  @DisplayName("Every generated secret differs from the previous ones")
  void everyGeneratedSecretDiffers() {
    Set<String> values = new HashSet<>();
    for (int i = 0; i < 256; i++) {
      Assertions.assertTrue(values.add(SessionSecret.generate().value()));
    }
  }

  @Test
  @DisplayName("Matching accepts the exact value only")
  void matchingAcceptsExactValueOnly() {
    SessionSecret secret = SessionSecret.of("expected-secret");

    Assertions.assertTrue(secret.matches("expected-secret"));
    Assertions.assertFalse(secret.matches("expected-secre"));
    Assertions.assertFalse(secret.matches("expected-secrets"));
    Assertions.assertFalse(secret.matches("Expected-Secret"));
    Assertions.assertFalse(secret.matches(""));
    Assertions.assertFalse(secret.matches(null));
  }

  @Test
  @DisplayName("String representation never exposes the secret")
  void stringRepresentationHidesSecret() {
    SessionSecret secret = SessionSecret.of("expected-secret");

    Assertions.assertEquals("SessionSecret[hidden]", secret.toString());
    Assertions.assertFalse(secret.toString().contains("expected-secret"));
  }
}
