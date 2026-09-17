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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Assumptions;

record RunningClient(
    int port,
    String secret,
    long processId,
    String loader,
    int schemaVersion,
    String apiVersion,
    String toolkitVersion,
    String minecraftVersion) {

  static final String SESSION_FILE_PROPERTY = "clientruntime.sessionFile";
  static final int CONNECT_TIMEOUT_MILLIS = 2000;

  private static final String STATUS_PATH = "/api/v1/status";
  private static final String CONTRACT_PATH = "/api/v1/contract";
  private static final String WEBSOCKET_PATH = "/api/v1/ws";
  private static final String ROOT_PATH = "/";

  static RunningClient required() {
    Optional<RunningClient> discovered = discover();
    Assumptions.assumeTrue(
        discovered.isPresent(),
        "Start a Minecraft client and point -D"
            + SESSION_FILE_PROPERTY
            + " at its config/client_runtime_interface_toolkit/session.json.");

    return discovered.orElseThrow();
  }

  static Optional<RunningClient> discover() {
    return sessionFile()
        .filter(Files::isRegularFile)
        .map(
            file -> {
              JsonObject session = read(file);
              return new RunningClient(
                  session.get("port").getAsInt(),
                  session.get("secret").getAsString(),
                  session.get("pid").getAsLong(),
                  session.get("loader").getAsString(),
                  session.get("schemaVersion").getAsInt(),
                  session.get("apiVersion").getAsString(),
                  session.get("toolkitVersion").getAsString(),
                  session.get("minecraftVersion").getAsString());
            });
  }

  static Optional<Path> sessionFile() {
    String configuredPath = System.getProperty(SESSION_FILE_PROPERTY, "").trim();
    if (configuredPath.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(Path.of(configuredPath));
  }

  static Optional<InetAddress> nonLoopbackAddress() {
    try {
      return Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
          .filter(RunningClient::isUsable)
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

  private static JsonObject read(Path file) {
    try {
      return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read the session file " + file, e);
    }
  }

  String localOrigin() {
    return "http://127.0.0.1:" + this.port;
  }

  URI rootUri() {
    return URI.create(this.localOrigin() + ROOT_PATH);
  }

  URI statusUri() {
    return URI.create(this.localOrigin() + STATUS_PATH);
  }

  URI contractUri() {
    return URI.create(this.localOrigin() + CONTRACT_PATH);
  }

  URI webSocketUri() {
    return URI.create("ws://127.0.0.1:" + this.port + WEBSOCKET_PATH);
  }

  String bearerHeader() {
    return "Bearer " + this.secret;
  }
}
