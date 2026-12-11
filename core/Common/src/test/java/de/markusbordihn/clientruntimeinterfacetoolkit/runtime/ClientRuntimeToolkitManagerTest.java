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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

class ClientRuntimeToolkitManagerTest {

  @TempDir Path configDirectory;

  private Path gameConfigDirectory;
  private Path toolkitDirectory;

  @BeforeEach
  void redirectConfigDirectory() throws IOException {
    this.gameConfigDirectory = Constants.CONFIG_DIR;
    Constants.CONFIG_DIR = this.configDirectory;
    this.toolkitDirectory = ConfigLoader.configDirectory();
    Files.createDirectories(this.toolkitDirectory);
  }

  @AfterEach
  void restoreConfigDirectory() {
    ClientRuntimeToolkitManager.stop();
    Constants.CONFIG_DIR = this.gameConfigDirectory;
  }

  @Test
  @DisplayName("A disabled runtime interface builds nothing and touches no policy")
  void aDisabledRuntimeInterfaceStaysOut() throws IOException {
    Files.writeString(
        this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
        """
        enabled=false
        runtime_profile=test
        """,
        StandardCharsets.UTF_8);

    boolean started =
        ClientRuntimeToolkitManager.start(
            new PlatformBindings(
                () -> {
                  throw new AssertionError("A disabled runtime interface captured a frame.");
                },
                null,
                query -> {
                  throw new AssertionError("A disabled runtime interface inspected a screen.");
                },
                position -> {
                  throw new AssertionError("A disabled runtime interface inspected a block.");
                },
                query -> {
                  throw new AssertionError("A disabled runtime interface inspected entities.");
                },
                item -> {
                  throw new AssertionError("A disabled runtime interface inspected an item model.");
                },
                config -> {
                  throw new AssertionError("A disabled runtime interface built an input gateway.");
                },
                command -> {
                  throw new AssertionError("A disabled runtime interface sent a game command.");
                },
                () -> {
                  throw new AssertionError("A disabled runtime interface stopped the client.");
                },
                creation -> {
                  throw new AssertionError("A disabled runtime interface created a world.");
                },
                () -> {
                  throw new AssertionError("A disabled runtime interface left a world.");
                },
                null,
                address -> {
                  throw new AssertionError("A disabled runtime interface joined a server.");
                },
                null,
                null,
                null,
                null));

    Assertions.assertFalse(started);
    Assertions.assertEquals(MouseGrabPolicy.VANILLA, ClientRuntimeToolkitManager.mouseGrabPolicy());
  }

  @Test
  @DisplayName("A port another program holds leaves the toolkit off instead of failing the client")
  void aHeldPortLeavesTheToolkitOff() throws IOException {
    try (ServerSocket heldPort =
        new ServerSocket(0, 1, InetAddress.getByName(ToolkitConfig.LOOPBACK_ADDRESS))) {
      Files.writeString(
          this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
          """
          runtime_profile=test
          port=%d
          """
              .formatted(heldPort.getLocalPort()),
          StandardCharsets.UTF_8);

      boolean started =
          ClientRuntimeToolkitManager.start(
              new PlatformBindings(
                  () -> {
                    throw new AssertionError("An unbound runtime interface captured a frame.");
                  },
                  null,
                  query -> {
                    throw new AssertionError("An unbound runtime interface inspected a screen.");
                  },
                  position -> {
                    throw new AssertionError("An unbound runtime interface inspected a block.");
                  },
                  query -> {
                    throw new AssertionError("An unbound runtime interface inspected entities.");
                  },
                  item -> {
                    throw new AssertionError(
                        "An unbound runtime interface inspected an item model.");
                  },
                  config -> Mockito.mock(InputGateway.class),
                  command -> {
                    throw new AssertionError("An unbound runtime interface sent a game command.");
                  },
                  () -> {
                    throw new AssertionError("An unbound runtime interface stopped the client.");
                  },
                  creation -> {
                    throw new AssertionError("An unbound runtime interface created a world.");
                  },
                  () -> {
                    throw new AssertionError("An unbound runtime interface left a world.");
                  },
                  null,
                  address -> {
                    throw new AssertionError("An unbound runtime interface joined a server.");
                  },
                  null,
                  null,
                  null,
                  null));

      Assertions.assertFalse(started);
      Assertions.assertFalse(Files.exists(this.toolkitDirectory.resolve("session.json")));
    }
  }
}
