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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import java.util.Locale;
import java.util.Set;

public final class LoopbackHostPolicy {

  private static final Set<String> LOOPBACK_NAMES =
      Set.of(ToolkitConfig.LOOPBACK_ADDRESS, "localhost", "[::1]");

  private final String expectedPortSuffix;

  public LoopbackHostPolicy(int port) {
    this.expectedPortSuffix = ":" + port;
  }

  public boolean allowed(String hostHeader) {
    if (hostHeader == null) {
      return false;
    }

    String authority = hostHeader.trim();
    if (authority.isEmpty()) {
      return false;
    }

    String hostName;
    String portSuffix;
    if (authority.charAt(0) == '[') {
      int closingBracket = authority.indexOf(']');
      if (closingBracket < 0) {
        return false;
      }

      hostName = authority.substring(0, closingBracket + 1);
      portSuffix = authority.substring(closingBracket + 1);
    } else {
      int separator = authority.indexOf(':');
      if (separator != authority.lastIndexOf(':')) {
        return false;
      }

      hostName = separator < 0 ? authority : authority.substring(0, separator);
      portSuffix = separator < 0 ? "" : authority.substring(separator);
    }

    if (!portSuffix.isEmpty() && !portSuffix.equals(this.expectedPortSuffix)) {
      return false;
    }

    return LOOPBACK_NAMES.contains(hostName.toLowerCase(Locale.ROOT));
  }
}
