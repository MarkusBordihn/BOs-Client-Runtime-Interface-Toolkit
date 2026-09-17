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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence;

import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecret;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SecretRedactorTest {

  private static final String SECRET = "QU5yNHNwSGdhVzB6dFhlNkxvSmJDZlBrTXlWZDdJcw";

  @Test
  @DisplayName("A generated session secret never survives the redaction")
  void generatedSecretIsRedacted() {
    for (int attempt = 0; attempt < 100; attempt++) {
      String secret = SessionSecret.generate().value();

      Assertions.assertEquals(
          "token=" + SecretRedactor.REPLACEMENT, SecretRedactor.redact("token=" + secret));
    }
  }

  @Test
  @DisplayName("The secret shape is redacted wherever it stands in a line")
  void secretShapeIsRedactedAnywhere() {
    String secret = SECRET + "x";

    Assertions.assertEquals(
        "[12:00:00] secret " + SecretRedactor.REPLACEMENT + " was rotated.",
        SecretRedactor.redact("[12:00:00] secret " + secret + " was rotated."));
    Assertions.assertEquals(SecretRedactor.REPLACEMENT, SecretRedactor.redact(secret));
  }

  @Test
  @DisplayName("Text of another length keeps its value")
  void textOfAnotherLengthIsKept() {
    Assertions.assertEquals("short", SecretRedactor.redact("short"));
    Assertions.assertEquals(SECRET, SecretRedactor.redact(SECRET));
    Assertions.assertEquals(SECRET + "xy", SecretRedactor.redact(SECRET + "xy"));
  }

  @Test
  @DisplayName("A known secret is redacted even when it does not match the shape")
  void knownSecretIsRedactedRegardlessOfShape() {
    Assertions.assertEquals(
        "token=" + SecretRedactor.REPLACEMENT, SecretRedactor.redact("token=abc", "abc"));
  }

  @Test
  @DisplayName("Empty text and an empty secret are handled without a match")
  void emptyTextAndSecretAreHandled() {
    Assertions.assertEquals("", SecretRedactor.redact(""));
    Assertions.assertNull(SecretRedactor.redact(null));
    Assertions.assertEquals("plain", SecretRedactor.redact("plain", null));
    Assertions.assertEquals("plain", SecretRedactor.redact("plain", ""));
  }
}
