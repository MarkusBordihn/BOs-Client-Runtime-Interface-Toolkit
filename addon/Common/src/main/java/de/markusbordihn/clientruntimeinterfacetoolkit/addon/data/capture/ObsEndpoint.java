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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture;

import java.util.Locale;
import java.util.Set;

public record ObsEndpoint(String host, int port) {

  public static final String SCHEME = "ws://";

  private static final int MINIMUM_PORT = 1;
  private static final int MAXIMUM_PORT = 65535;
  private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "::1");

  public ObsEndpoint {
    if (host == null || host.isBlank()) {
      throw new IllegalArgumentException("An OBS endpoint needs a host.");
    }
    if (port < MINIMUM_PORT || port > MAXIMUM_PORT) {
      throw new IllegalArgumentException("An OBS endpoint needs a port of 1 to 65535.");
    }
  }

  public static ObsEndpoint parse(String url) {
    if (url == null) {
      return null;
    }

    String trimmed = url.trim();
    if (!trimmed.toLowerCase(Locale.ROOT).startsWith(SCHEME)) {
      return null;
    }

    String authority = trimmed.substring(SCHEME.length());
    if (authority.indexOf('/') >= 0 || authority.indexOf('?') >= 0 || authority.indexOf('#') >= 0) {
      return null;
    }
    if (authority.indexOf('@') >= 0) {
      return null;
    }

    String host;
    String portText;
    if (authority.startsWith("[")) {
      int closingBracket = authority.indexOf(']');
      if (closingBracket < 0
          || closingBracket + 1 >= authority.length()
          || authority.charAt(closingBracket + 1) != ':') {
        return null;
      }

      host = authority.substring(1, closingBracket);
      portText = authority.substring(closingBracket + 2);
    } else {
      int separator = authority.indexOf(':');
      if (separator < 0 || separator != authority.lastIndexOf(':')) {
        return null;
      }

      host = authority.substring(0, separator);
      portText = authority.substring(separator + 1);
    }

    if (host.isBlank()) {
      return null;
    }

    try {
      int port = Integer.parseInt(portText);
      if (port < MINIMUM_PORT || port > MAXIMUM_PORT) {
        return null;
      }

      return new ObsEndpoint(host, port);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  public boolean isLoopback() {
    return LOOPBACK_HOSTS.contains(this.host.toLowerCase(Locale.ROOT));
  }

  public String url() {
    if (this.host.indexOf(':') >= 0 && !this.host.startsWith("[")) {
      return SCHEME + "[" + this.host + "]:" + this.port;
    }

    return SCHEME + this.host + ":" + this.port;
  }
}
