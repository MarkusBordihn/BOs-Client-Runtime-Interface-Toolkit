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
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class SessionDiscoveryFile {

  public static final String FILE_NAME = "session.json";
  public static final int SCHEMA_VERSION = 1;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Path file;
  private final SessionPaths paths;

  public SessionDiscoveryFile(Path toolkitDirectory, SessionPaths paths) {
    this.file = Objects.requireNonNull(toolkitDirectory, "toolkitDirectory").resolve(FILE_NAME);
    this.paths = Objects.requireNonNull(paths, "paths");
  }

  public Path path() {
    return this.file;
  }

  public void write(int port, SessionSecret sessionSecret) {
    JsonObject discovery = new JsonObject();
    discovery.addProperty("schemaVersion", SCHEMA_VERSION);
    discovery.addProperty("apiVersion", ApiVersion.CURRENT);
    discovery.addProperty("toolkitVersion", Constants.MOD_VERSION);
    discovery.addProperty("minecraftVersion", Constants.MINECRAFT_VERSION);
    discovery.addProperty("port", port);
    discovery.addProperty("secret", sessionSecret.value());
    discovery.addProperty("pid", ProcessHandle.current().pid());
    discovery.addProperty("loader", Constants.LOADER_NAME);
    discovery.addProperty("startedAt", Instant.now().toString());

    JsonObject directories = new JsonObject();
    this.paths.asAbsoluteStrings().forEach(directories::addProperty);
    discovery.add("paths", directories);

    Path pendingFile = this.file.resolveSibling(FILE_NAME + ".tmp");
    try {
      OwnerOnlyFile.createEmpty(pendingFile);
      Files.writeString(pendingFile, MessageCodec.toJson(discovery), StandardCharsets.UTF_8);
      Files.move(
          pendingFile,
          this.file,
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE);
      log.info("Session discovery file written to {}.", this.file);
    } catch (IOException e) {
      log.error("Unable to write {}: {}", this.file, e.getMessage());
    }
  }

  public boolean removeIfStale() {
    if (!Files.exists(this.file)) {
      return false;
    }

    try {
      JsonObject discovery =
          JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8))
              .getAsJsonObject();
      long pid = discovery.has("pid") ? discovery.get("pid").getAsLong() : -1L;
      if (pid == ProcessHandle.current().pid()
          || ProcessHandle.of(pid).filter(ProcessHandle::isAlive).isPresent()) {
        return false;
      }

      log.info("Session discovery file {} belongs to the ended process {}.", this.file, pid);
    } catch (IOException | RuntimeException e) {
      log.warn("Session discovery file {} is unreadable: {}", this.file, e.getMessage());
    }

    this.delete();
    return true;
  }

  public void delete() {
    try {
      if (Files.deleteIfExists(this.file)) {
        log.info("Session discovery file {} removed.", this.file);
      }
    } catch (IOException e) {
      log.error("Unable to delete {}: {}", this.file, e.getMessage());
    }
  }
}
