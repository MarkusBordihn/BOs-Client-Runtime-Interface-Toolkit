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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObsEndpointTest {

  @Test
  @DisplayName("A plain ws host and port is parsed")
  void plainHostAndPortIsParsed() {
    ObsEndpoint endpoint = ObsEndpoint.parse("ws://127.0.0.1:4455");

    Assertions.assertNotNull(endpoint);
    Assertions.assertEquals("127.0.0.1", endpoint.host());
    Assertions.assertEquals(4455, endpoint.port());
  }

  @Test
  @DisplayName("A bracketed IPv6 host keeps its brackets out of the host")
  void bracketedHostIsUnwrapped() {
    ObsEndpoint endpoint = ObsEndpoint.parse("ws://[::1]:4455");

    Assertions.assertNotNull(endpoint);
    Assertions.assertEquals("::1", endpoint.host());
    Assertions.assertEquals(4455, endpoint.port());
  }

  @Test
  @DisplayName("Surrounding whitespace is ignored")
  void whitespaceIsIgnored() {
    Assertions.assertEquals(
        new ObsEndpoint("localhost", 4455), ObsEndpoint.parse("  ws://localhost:4455  "));
  }

  @ParameterizedTest
  @DisplayName("Anything but a bare ws host and port is refused")
  @ValueSource(
      strings = {
        "wss://127.0.0.1:4455",
        "http://127.0.0.1:4455",
        "127.0.0.1:4455",
        "ws://127.0.0.1",
        "ws://127.0.0.1:4455/ws",
        "ws://127.0.0.1:4455?token=1",
        "ws://user:secret@127.0.0.1:4455",
        "ws://127.0.0.1:0",
        "ws://127.0.0.1:70000",
        "ws://127.0.0.1:port",
        "ws://:4455",
        "ws://[::1:4455",
        "ws://[::1]4455",
        ""
      })
  void malformedEndpointsAreRefused(String url) {
    Assertions.assertNull(ObsEndpoint.parse(url));
  }

  @Test
  @DisplayName("A missing value is refused")
  void missingValueIsRefused() {
    Assertions.assertNull(ObsEndpoint.parse(null));
  }

  @ParameterizedTest
  @DisplayName("Only a loopback host counts as loopback")
  @ValueSource(strings = {"ws://127.0.0.1:4455", "ws://localhost:4455", "ws://[::1]:4455"})
  void loopbackHostsAreRecognized(String url) {
    Assertions.assertTrue(ObsEndpoint.parse(url).isLoopback());
  }

  @ParameterizedTest
  @DisplayName("A routable host is not loopback")
  @ValueSource(
      strings = {"ws://192.168.1.5:4455", "ws://obs.example.com:4455", "ws://0.0.0.0:4455"})
  void routableHostsAreNotLoopback(String url) {
    Assertions.assertFalse(ObsEndpoint.parse(url).isLoopback());
  }

  @Test
  @DisplayName("An IPv6 endpoint prints its host in brackets again")
  void ipv6EndpointPrintsBracketsAgain() {
    Assertions.assertEquals("ws://[::1]:4455", ObsEndpoint.parse("ws://[::1]:4455").url());
    Assertions.assertEquals("ws://127.0.0.1:4455", ObsEndpoint.parse("ws://127.0.0.1:4455").url());
  }
}
