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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionDiscoveryFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SessionDiscoveryClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String EXPECTED_LOADER_PROPERTY = "clientruntime.expectedLoader";
  private static final String EXPECTED_MINECRAFT_VERSION_PROPERTY =
      "clientruntime.expectedMinecraftVersion";
  private static final int CONNECT_TIMEOUT_MILLIS = 2000;

  private static Optional<InetAddress> nonLoopbackAddress() {
    try {
      return Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
          .filter(SessionDiscoveryClientTest::isUsable)
          .flatMap(
              networkInterface -> Collections.list(networkInterface.getInetAddresses()).stream())
          .filter(address -> !address.isLoopbackAddress() && address.getAddress().length == 4)
          .findFirst();
    } catch (SocketException e) {
      return Optional.empty();
    }
  }

  private static boolean isUsable(NetworkInterface networkInterface) {
    try {
      return networkInterface.isUp() && !networkInterface.isLoopback();
    } catch (SocketException e) {
      return false;
    }
  }

  @Test
  @DisplayName("TC-001 The session file describes a live client process")
  void sessionFileDescribesLiveProcess() {
    SessionFile session = CLIENT.session();

    Assertions.assertTrue(
        Files.isRegularFile(SessionDiscovery.fromSystemProperty().orElseThrow().sessionFile()));
    Assertions.assertEquals(SessionDiscoveryFile.SCHEMA_VERSION, session.schemaVersion());
    Assertions.assertTrue(ProcessHandle.of(session.processId()).orElseThrow().isAlive());
    Assertions.assertTrue(session.port() > 0);
    Assertions.assertFalse(session.secret().isBlank());
    Assertions.assertFalse(session.loader().isBlank());
  }

  @Test
  @DisplayName("TC-001 The session file announces the loader and Minecraft version that were built")
  void sessionFileAnnouncesBuiltRuntime() {
    String expectedLoader = System.getProperty(EXPECTED_LOADER_PROPERTY, "").trim();
    String expectedMinecraftVersion =
        System.getProperty(EXPECTED_MINECRAFT_VERSION_PROPERTY, "").trim();
    Assumptions.assumeFalse(
        expectedLoader.isEmpty() || expectedMinecraftVersion.isEmpty(),
        "Only the Gradle client smoke test knows which loader and Minecraft version it started.");

    SessionFile session = CLIENT.session();

    Assertions.assertEquals(expectedLoader, session.loader());
    Assertions.assertEquals(expectedMinecraftVersion, session.minecraftVersion());
    Assertions.assertFalse(session.toolkitVersion().isBlank());
    Assertions.assertNotEquals("unknown", session.toolkitVersion());
  }

  @Test
  @DisplayName("TC-002 The runtime interface accepts a loopback connection")
  void loopbackConnectionIsAccepted() throws IOException {
    try (Socket socket = new Socket()) {
      socket.connect(
          new InetSocketAddress(InetAddress.getLoopbackAddress(), CLIENT.session().port()),
          CONNECT_TIMEOUT_MILLIS);

      Assertions.assertTrue(socket.isConnected());
    }
  }

  @Test
  @DisplayName("TC-002 The runtime interface refuses a connection to the machine address")
  void connectionToMachineAddressIsRefused() throws IOException {
    InetAddress machineAddress = nonLoopbackAddress().orElse(null);
    Assumptions.assumeTrue(
        machineAddress != null,
        "This machine has no non-loopback IPv4 address to verify the loopback bind against.");

    try (Socket socket = new Socket()) {
      Assertions.assertThrows(
          IOException.class,
          () ->
              socket.connect(
                  new InetSocketAddress(machineAddress, CLIENT.session().port()),
                  CONNECT_TIMEOUT_MILLIS));
    }
  }
}
