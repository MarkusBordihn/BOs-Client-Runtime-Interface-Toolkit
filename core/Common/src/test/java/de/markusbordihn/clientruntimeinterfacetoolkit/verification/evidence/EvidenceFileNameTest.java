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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EvidenceFileNameTest {

  @Test
  @DisplayName("A screenshot name carries the prefix, a two digit number and the label")
  void screenshotNameCarriesPrefixNumberAndLabel() {
    Assertions.assertEquals(
        "checkpoint-01-world-loaded.png",
        EvidenceFileName.screenshot("checkpoint", 1, "World loaded"));
    Assertions.assertEquals(
        "marker-42-start.png", EvidenceFileName.screenshot("marker", 42, "start"));
    Assertions.assertEquals(
        "marker-100-start.png", EvidenceFileName.screenshot("marker", 100, "start"));
  }

  @Test
  @DisplayName("A path separator or a traversal in a label never reaches the file name")
  void pathsAndTraversalsAreSanitized() {
    Assertions.assertEquals(
        "checkpoint-01-etc-passwd.png",
        EvidenceFileName.screenshot("checkpoint", 1, "../../etc/passwd"));
    Assertions.assertEquals(
        "checkpoint-02-c-windows.png",
        EvidenceFileName.screenshot("checkpoint", 2, "C:\\Windows\\"));
  }

  @Test
  @DisplayName("A label is cut to the maximum length without a trailing separator")
  void longLabelIsCutWithoutTrailingSeparator() {
    String sanitized = EvidenceFileName.sanitize("a".repeat(60), "fallback");

    Assertions.assertEquals(EvidenceFileName.MAXIMUM_LABEL_LENGTH, sanitized.length());
    Assertions.assertEquals("a".repeat(EvidenceFileName.MAXIMUM_LABEL_LENGTH), sanitized);
    Assertions.assertFalse(EvidenceFileName.sanitize("abc   ", "fallback").endsWith("-"));
  }

  @Test
  @DisplayName("A label without letters or digits falls back to the prefix")
  void labelWithoutLettersFallsBackToThePrefix() {
    Assertions.assertEquals(
        "checkpoint-03-checkpoint.png", EvidenceFileName.screenshot("checkpoint", 3, "***"));
    Assertions.assertEquals("fallback", EvidenceFileName.sanitize("", "fallback"));
  }

  @Test
  @DisplayName("A label is lower cased and its separators are collapsed")
  void labelIsLowerCasedAndCollapsed() {
    Assertions.assertEquals(
        "after-the-first-click", EvidenceFileName.sanitize("After  the__first / click", "run"));
  }
}
