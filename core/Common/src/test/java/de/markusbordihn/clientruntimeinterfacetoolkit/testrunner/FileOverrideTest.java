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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileOverrideTest {

  private static final byte[] ORIGINAL = "enabled=true\n".getBytes(StandardCharsets.UTF_8);
  private static final byte[] OVERRIDE = "enabled=false\n".getBytes(StandardCharsets.UTF_8);

  @Test
  @DisplayName("Closing puts the original content of an existing file back")
  void closeRestoresAnExistingFile(@TempDir Path directory) throws IOException {
    Path file = Files.write(directory.resolve("client.cfg"), ORIGINAL);

    try (FileOverride override = FileOverride.write(file, OVERRIDE)) {
      Assertions.assertArrayEquals(OVERRIDE, Files.readAllBytes(override.file()));
    }

    Assertions.assertArrayEquals(ORIGINAL, Files.readAllBytes(file));
  }

  @Test
  @DisplayName("Closing deletes a file and keeps the folders the override created")
  void closeDeletesAFileThatDidNotExist(@TempDir Path directory) {
    Path file = directory.resolve("config").resolve("mod").resolve("client.cfg");

    try (FileOverride override = FileOverride.write(file, OVERRIDE)) {
      Assertions.assertTrue(Files.isRegularFile(override.file()));
    }

    Assertions.assertFalse(Files.exists(file));
    Assertions.assertTrue(Files.isDirectory(file.getParent()));
  }

  @Test
  @DisplayName("A second close leaves a later change to the file alone")
  void secondCloseDoesNothing(@TempDir Path directory) throws IOException {
    Path file = Files.write(directory.resolve("client.cfg"), ORIGINAL);
    FileOverride override = FileOverride.write(file, OVERRIDE);
    override.close();
    Files.write(file, OVERRIDE);

    override.close();

    Assertions.assertArrayEquals(OVERRIDE, Files.readAllBytes(file));
  }
}
