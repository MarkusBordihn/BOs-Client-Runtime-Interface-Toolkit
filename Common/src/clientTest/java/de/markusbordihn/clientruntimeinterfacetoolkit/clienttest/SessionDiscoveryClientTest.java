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
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionDiscoveryClientTest {

  private static final String EXPECTED_LOADER_PROPERTY = "clientruntime.expectedLoader";
  private static final String EXPECTED_MINECRAFT_VERSION_PROPERTY =
      "clientruntime.expectedMinecraftVersion";

  private RunningClient client;

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-001 The session file describes a live client process")
  void sessionFileDescribesLiveProcess() {
    Assertions.assertTrue(Files.isRegularFile(RunningClient.sessionFile().orElseThrow()));
    Assertions.assertEquals(SessionDiscoveryFile.SCHEMA_VERSION, this.client.schemaVersion());
    Assertions.assertTrue(ProcessHandle.of(this.client.processId()).orElseThrow().isAlive());
    Assertions.assertTrue(this.client.port() > 0);
    Assertions.assertFalse(this.client.secret().isBlank());
    Assertions.assertFalse(this.client.loader().isBlank());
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

    Assertions.assertEquals(expectedLoader, this.client.loader());
    Assertions.assertEquals(expectedMinecraftVersion, this.client.minecraftVersion());
    Assertions.assertFalse(this.client.toolkitVersion().isBlank());
    Assertions.assertNotEquals("unknown", this.client.toolkitVersion());
  }

  @Test
  @DisplayName("TC-002 The runtime interface accepts a loopback connection")
  void loopbackConnectionIsAccepted() throws IOException {
    try (Socket socket = new Socket()) {
      socket.connect(
          new InetSocketAddress(InetAddress.getLoopbackAddress(), this.client.port()),
          RunningClient.CONNECT_TIMEOUT_MILLIS);

      Assertions.assertTrue(socket.isConnected());
    }
  }

  @Test
  @DisplayName("TC-002 The runtime interface refuses a connection to the machine address")
  void connectionToMachineAddressIsRefused() throws IOException {
    InetAddress machineAddress = RunningClient.nonLoopbackAddress().orElse(null);
    Assumptions.assumeTrue(
        machineAddress != null,
        "This machine has no non-loopback IPv4 address to verify the loopback bind against.");

    try (Socket socket = new Socket()) {
      Assertions.assertThrows(
          IOException.class,
          () ->
              socket.connect(
                  new InetSocketAddress(machineAddress, this.client.port()),
                  RunningClient.CONNECT_TIMEOUT_MILLIS));
    }
  }
}
