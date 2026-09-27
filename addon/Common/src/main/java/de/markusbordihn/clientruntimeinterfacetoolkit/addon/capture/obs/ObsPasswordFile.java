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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsPasswordFile {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private ObsPasswordFile() {}

  public static boolean isFileNameWithinDirectory(String fileName) {
    if (fileName == null || fileName.isBlank()) {
      return false;
    }

    return fileName.indexOf('/') < 0 && fileName.indexOf('\\') < 0 && !fileName.contains("..");
  }

  public static String read(Path directory, String fileName) {
    if (!isFileNameWithinDirectory(fileName)) {
      return "";
    }

    Path configurationDirectory = directory.toAbsolutePath().normalize();
    Path file;
    try {
      file = configurationDirectory.resolve(fileName).normalize();
    } catch (InvalidPathException e) {
      log.warn("The OBS password file name {} is not a file name.", fileName);

      return "";
    }

    if (!file.startsWith(configurationDirectory)) {
      log.warn("The OBS password file {} leaves the configuration directory.", fileName);

      return "";
    }

    if (!Files.isRegularFile(file)) {
      log.warn(
          "The OBS password file {} does not exist, OBS is contacted without a password.",
          fileName);

      return "";
    }

    try {
      return Files.readString(file, StandardCharsets.UTF_8).strip();
    } catch (IOException e) {
      log.warn("The OBS password file {} could not be read.", fileName, e);

      return "";
    }
  }
}
