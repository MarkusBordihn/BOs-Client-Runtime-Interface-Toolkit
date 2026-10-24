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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionPaths;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SessionDiscoveryFileTest {

  private static final String TOOLKIT_VERSION = "0.1.0";
  private static final String MINECRAFT_VERSION = "1.21.11";
  private static final String LOADER_NAME = "fabric";
  private static final int PORT = 25576;
  private static final long ENDED_PROCESS_ID = Integer.MAX_VALUE;

  @TempDir private Path gameDirectory;
  @TempDir private Path toolkitDirectory;

  private String modVersion;
  private String minecraftVersion;
  private String loaderName;

  @BeforeEach
  void setUp() {
    this.modVersion = Constants.MOD_VERSION;
    this.minecraftVersion = Constants.MINECRAFT_VERSION;
    this.loaderName = Constants.LOADER_NAME;
    Constants.MOD_VERSION = TOOLKIT_VERSION;
    Constants.MINECRAFT_VERSION = MINECRAFT_VERSION;
    Constants.LOADER_NAME = LOADER_NAME;
  }

  @AfterEach
  void restoreConstants() {
    Constants.MOD_VERSION = this.modVersion;
    Constants.MINECRAFT_VERSION = this.minecraftVersion;
    Constants.LOADER_NAME = this.loaderName;
  }

  @Test
  @DisplayName("Discovery file describes the runtime a client has to connect to")
  void discoveryFileDescribesRuntime() throws IOException {
    JsonObject discovery = this.writeAndRead(SessionSecret.of("session-secret"));

    Assertions.assertEquals(
        SessionDiscoveryFile.SCHEMA_VERSION, discovery.get("schemaVersion").getAsInt());
    Assertions.assertEquals(ApiVersion.CURRENT, discovery.get("apiVersion").getAsString());
    Assertions.assertEquals(TOOLKIT_VERSION, discovery.get("toolkitVersion").getAsString());
    Assertions.assertEquals(MINECRAFT_VERSION, discovery.get("minecraftVersion").getAsString());
    Assertions.assertEquals(LOADER_NAME, discovery.get("loader").getAsString());
    Assertions.assertEquals(PORT, discovery.get("port").getAsInt());
  }

  @Test
  @DisplayName("Discovery file identifies the live client process")
  void discoveryFileIdentifiesProcess() throws IOException {
    JsonObject discovery = this.writeAndRead(SessionSecret.of("session-secret"));

    Assertions.assertEquals(ProcessHandle.current().pid(), discovery.get("pid").getAsLong());
    Assertions.assertTrue(
        Instant.parse(discovery.get("startedAt").getAsString())
            .isAfter(Instant.now().minusSeconds(60)));
  }

  @Test
  @DisplayName("Discovery file names the directories a runner reads a bundle from")
  void discoveryFileNamesDirectories() throws IOException {
    JsonObject paths =
        this.writeAndRead(SessionSecret.of("session-secret")).getAsJsonObject("paths");

    Assertions.assertEquals(
        this.gameDirectory.toAbsolutePath().toString(),
        paths.get(SessionPaths.KEY_GAME).getAsString());
    Assertions.assertEquals(
        this.toolkitDirectory.toAbsolutePath().toString(),
        paths.get(SessionPaths.KEY_CONFIG).getAsString());
    Assertions.assertEquals(
        this.toolkitDirectory.resolve("evidence").toAbsolutePath().toString(),
        paths.get(SessionPaths.KEY_EVIDENCE).getAsString());
  }

  @Test
  @DisplayName("Discovery file carries the secret so only its owner can connect")
  void discoveryFileCarriesSecret() throws IOException {
    JsonObject discovery = this.writeAndRead(SessionSecret.of("session-secret"));

    Assertions.assertEquals("session-secret", discovery.get("secret").getAsString());
  }

  @Test
  @DisplayName("Discovery file is restricted to its owner before the secret reaches the disk")
  void discoveryFileIsRestrictedToOwner() throws IOException {
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    discoveryFile.write(PORT, SessionSecret.of("session-secret"));

    Set<String> attributeViews =
        this.toolkitDirectory.getFileSystem().supportedFileAttributeViews();
    Assumptions.assumeTrue(
        attributeViews.contains("posix") || attributeViews.contains("acl"),
        "File system supports neither POSIX permissions nor access control lists");

    if (attributeViews.contains("posix")) {
      Assertions.assertEquals(
          PosixFilePermissions.fromString(OwnerOnlyFile.OWNER_ONLY_PERMISSIONS),
          Files.getPosixFilePermissions(discoveryFile.path()));
      return;
    }

    AclFileAttributeView attributeView =
        Files.getFileAttributeView(discoveryFile.path(), AclFileAttributeView.class);
    Assertions.assertEquals(1, attributeView.getAcl().size());
    Assertions.assertEquals(attributeView.getOwner(), attributeView.getAcl().get(0).principal());
  }

  @Test
  @DisplayName("Deleting removes the discovery file and stays quiet when it is already gone")
  void deletingRemovesDiscoveryFile() {
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    discoveryFile.write(PORT, SessionSecret.of("session-secret"));

    discoveryFile.delete();
    Assertions.assertFalse(Files.exists(discoveryFile.path()));

    Assertions.assertDoesNotThrow(discoveryFile::delete);
  }

  @Test
  @DisplayName("A discovery file of the running client survives the stale check")
  void liveDiscoveryFileSurvivesStaleCheck() {
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    discoveryFile.write(PORT, SessionSecret.of("session-secret"));

    Assertions.assertFalse(discoveryFile.removeIfStale());
    Assertions.assertTrue(Files.exists(discoveryFile.path()));
  }

  @Test
  @DisplayName("A discovery file of an ended client is removed")
  void endedClientDiscoveryFileIsRemoved() throws IOException {
    Assumptions.assumeTrue(
        ProcessHandle.of(ENDED_PROCESS_ID).isEmpty(), "Process " + ENDED_PROCESS_ID + " is alive");
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    discoveryFile.write(PORT, SessionSecret.of("session-secret"));
    this.replaceProcessId(discoveryFile.path());

    Assertions.assertTrue(discoveryFile.removeIfStale());
    Assertions.assertFalse(Files.exists(discoveryFile.path()));
  }

  @Test
  @DisplayName("An unreadable discovery file is removed instead of blocking the start")
  void unreadableDiscoveryFileIsRemoved() throws IOException {
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    Files.writeString(discoveryFile.path(), "not json", StandardCharsets.UTF_8);

    Assertions.assertTrue(discoveryFile.removeIfStale());
    Assertions.assertFalse(Files.exists(discoveryFile.path()));
  }

  @Test
  @DisplayName("A missing discovery file is nothing to clean up")
  void missingDiscoveryFileIsNothingToCleanUp() {
    Assertions.assertFalse(this.discoveryFile().removeIfStale());
  }

  private SessionDiscoveryFile discoveryFile() {
    return new SessionDiscoveryFile(
        this.toolkitDirectory,
        new SessionPaths(
            this.gameDirectory, this.toolkitDirectory, this.toolkitDirectory.resolve("evidence")));
  }

  private void replaceProcessId(Path file) throws IOException {
    JsonObject discovery =
        JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    discovery.addProperty("pid", ENDED_PROCESS_ID);
    Files.writeString(file, discovery.toString(), StandardCharsets.UTF_8);
  }

  private JsonObject writeAndRead(SessionSecret sessionSecret) throws IOException {
    SessionDiscoveryFile discoveryFile = this.discoveryFile();
    discoveryFile.write(PORT, sessionSecret);

    Assertions.assertEquals(
        this.toolkitDirectory.resolve(SessionDiscoveryFile.FILE_NAME), discoveryFile.path());
    return JsonParser.parseString(Files.readString(discoveryFile.path(), StandardCharsets.UTF_8))
        .getAsJsonObject();
  }
}
