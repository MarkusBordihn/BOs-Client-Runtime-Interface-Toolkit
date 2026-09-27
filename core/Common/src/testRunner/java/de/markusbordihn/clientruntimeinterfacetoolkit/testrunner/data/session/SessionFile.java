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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.net.URI;
import java.util.Objects;

public record SessionFile(
    int schemaVersion,
    String apiVersion,
    String toolkitVersion,
    String minecraftVersion,
    String loader,
    int port,
    String secret,
    long processId,
    String startedAt,
    SessionDirectories directories) {

  public static final String FILE_NAME = "session.json";
  public static final int SUPPORTED_SCHEMA_VERSION = 1;

  private static final String WEBSOCKET_PATH = "/api/v1/ws";
  private static final String STATUS_PATH = "/api/v1/status";
  private static final String CONTRACT_PATH = "/api/v1/contract";
  private static final String EVIDENCE_PATH_PREFIX = "/api/v1/evidence/";

  public SessionFile {
    Objects.requireNonNull(secret, "secret");
    Objects.requireNonNull(loader, "loader");
    if (schemaVersion != SUPPORTED_SCHEMA_VERSION) {
      throw new IllegalArgumentException(
          "Session file schema "
              + schemaVersion
              + " is unknown, this test runner reads "
              + SUPPORTED_SCHEMA_VERSION
              + ".");
    }
  }

  public static SessionFile parse(String json) {
    JsonValue session = JsonValue.parse(json);

    return new SessionFile(
        (int) session.integer("schemaVersion"),
        session.string("apiVersion"),
        session.string("toolkitVersion"),
        session.string("minecraftVersion"),
        session.string("loader"),
        (int) session.integer("port"),
        session.string("secret"),
        session.integer("pid"),
        session.optionalString("startedAt").orElse(null),
        session.find("paths").map(SessionDirectories::parse).orElse(SessionDirectories.UNKNOWN));
  }

  public String origin() {
    return "http://127.0.0.1:" + this.port;
  }

  public URI webSocketUri() {
    return URI.create("ws://127.0.0.1:" + this.port + WEBSOCKET_PATH);
  }

  public URI statusUri() {
    return URI.create(this.origin() + STATUS_PATH);
  }

  public URI contractUri() {
    return URI.create(this.origin() + CONTRACT_PATH);
  }

  public URI evidenceUri(String relativePath) {
    return URI.create(this.origin() + EVIDENCE_PATH_PREFIX + relativePath);
  }

  public String authorizationHeader() {
    return "Bearer " + this.secret;
  }

  @Override
  public String toString() {
    return "SessionFile[loader="
        + this.loader
        + ", port="
        + this.port
        + ", processId="
        + this.processId
        + ", toolkitVersion="
        + this.toolkitVersion
        + ", minecraftVersion="
        + this.minecraftVersion
        + "]";
  }
}
