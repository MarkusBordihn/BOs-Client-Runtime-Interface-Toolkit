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

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class EvidenceFileName {

  public static final int MAXIMUM_LABEL_LENGTH = 40;

  private static final DateTimeFormatter CAPTURE_TIME =
      DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.systemDefault());

  private EvidenceFileName() {}

  public static String screenshot(String prefix, int number, String label) {
    return String.format(Locale.ROOT, "%s-%02d-%s.png", prefix, number, sanitize(label, prefix));
  }

  public static String capture(Instant at, long sequence, String extension) {
    return String.format(
        Locale.ROOT,
        "capture-%s-%04d.%s",
        CAPTURE_TIME.format(at),
        sequence,
        sanitize(extension, "png"));
  }

  public static String sanitize(String label, String fallback) {
    StringBuilder sanitized = new StringBuilder(MAXIMUM_LABEL_LENGTH);
    for (char character : label.toLowerCase(Locale.ROOT).toCharArray()) {
      if (sanitized.length() >= MAXIMUM_LABEL_LENGTH) {
        break;
      }
      if (Character.isLetterOrDigit(character)) {
        sanitized.append(character);
      } else if (!sanitized.isEmpty() && sanitized.charAt(sanitized.length() - 1) != '-') {
        sanitized.append('-');
      }
    }
    while (!sanitized.isEmpty() && sanitized.charAt(sanitized.length() - 1) == '-') {
      sanitized.setLength(sanitized.length() - 1);
    }

    return sanitized.isEmpty() ? fallback : sanitized.toString();
  }
}
