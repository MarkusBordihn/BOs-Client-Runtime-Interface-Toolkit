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
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionShutdownReason;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class SessionShutdownFile {

  public static final String FILE_NAME = "shutdown.json";
  public static final int SCHEMA_VERSION = 1;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Path file;

  public SessionShutdownFile(Path toolkitDirectory) {
    this.file = Objects.requireNonNull(toolkitDirectory, "toolkitDirectory").resolve(FILE_NAME);
  }

  public Path path() {
    return this.file;
  }

  public void clear() {
    try {
      Files.deleteIfExists(this.file);
    } catch (IOException e) {
      log.warn("Unable to delete {}: {}", this.file, e.getMessage());
    }
  }

  public void write(SessionShutdownReason reason) {
    JsonObject shutdown = new JsonObject();
    shutdown.addProperty("schemaVersion", SCHEMA_VERSION);
    shutdown.addProperty("toolkitVersion", Constants.MOD_VERSION);
    shutdown.addProperty("loader", Constants.LOADER_NAME);
    shutdown.addProperty("pid", ProcessHandle.current().pid());
    shutdown.addProperty("reason", reason.wireName());
    shutdown.addProperty("stoppedAt", Instant.now().toString());

    try {
      OwnerOnlyFile.createEmpty(this.file);
      Files.writeString(this.file, MessageCodec.toJson(shutdown), StandardCharsets.UTF_8);
    } catch (IOException e) {
      log.error("Unable to write {}: {}", this.file, e.getMessage());
    }
  }
}
