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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObsPasswordFileTest {

  @TempDir Path configurationDirectory;

  @Test
  @DisplayName("A password file is read without its surrounding whitespace")
  void passwordFileIsReadWithoutWhitespace() throws IOException {
    Files.writeString(this.configurationDirectory.resolve("obs.txt"), "  supersecret\n");

    Assertions.assertEquals(
        "supersecret", ObsPasswordFile.read(this.configurationDirectory, "obs.txt"));
  }

  @Test
  @DisplayName("A missing password file reads as no password")
  void missingPasswordFileReadsAsNoPassword() {
    Assertions.assertEquals("", ObsPasswordFile.read(this.configurationDirectory, "obs.txt"));
  }

  @ParameterizedTest
  @DisplayName("A name that could leave the configuration directory is refused")
  @ValueSource(strings = {"../obs.txt", "sub/obs.txt", "sub\\obs.txt", "..", " ", ""})
  void nameLeavingTheDirectoryIsRefused(String fileName) {
    Assertions.assertFalse(ObsPasswordFile.isFileNameWithinDirectory(fileName));
    Assertions.assertEquals("", ObsPasswordFile.read(this.configurationDirectory, fileName));
  }

  @Test
  @DisplayName("A missing name is refused")
  void missingNameIsRefused() {
    Assertions.assertFalse(ObsPasswordFile.isFileNameWithinDirectory(null));
    Assertions.assertEquals("", ObsPasswordFile.read(this.configurationDirectory, null));
  }
}
