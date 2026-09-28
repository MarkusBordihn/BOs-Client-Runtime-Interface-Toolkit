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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionLabelService {

  public static final int MAXIMUM_LENGTH = 128;

  private final Map<String, String> labels = new ConcurrentHashMap<>();
  private volatile String labelledSessionId = "";

  public static String sanitize(String text) {
    return text.codePoints()
        .filter(SessionLabelService::isPrintable)
        .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
        .toString()
        .strip();
  }

  // A section sign starts a Minecraft formatting code and a bidirectional control reorders the
  // text, so either would let a label restyle or fake a banner.
  private static boolean isPrintable(int codePoint) {
    int type = Character.getType(codePoint);
    return codePoint != '\u00a7'
        && type != Character.CONTROL
        && type != Character.FORMAT
        && type != Character.SURROGATE
        && type != Character.LINE_SEPARATOR
        && type != Character.PARAGRAPH_SEPARATOR;
  }

  public void label(String sessionId, String label) {
    this.labels.put(sessionId, label);
    this.labelledSessionId = sessionId;
  }

  public Optional<String> label(String sessionId) {
    return Optional.ofNullable(this.labels.get(sessionId));
  }

  public Optional<String> latest() {
    return this.label(this.labelledSessionId);
  }

  public void sessionClosed(String sessionId) {
    this.labels.remove(sessionId);
  }
}
