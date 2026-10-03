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

package de.markusbordihn.clientruntimeinterfacetoolkit;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientQuarantineTest {

  private static final String TOOLKIT_ROOT = "de/markusbordihn/clientruntimeinterfacetoolkit/";
  private static final String QUARANTINE = TOOLKIT_ROOT + "client/";
  private static final List<String> CLIENT_ONLY_PACKAGES =
      List.of("net/minecraft/client/", "com/mojang/blaze3d/");

  private static List<Path> compiledClassesOutsideQuarantine()
      throws IOException, URISyntaxException {
    Path root =
        Path.of(Constants.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Assertions.assertTrue(
        Files.isDirectory(root), "Expected a class directory on the test classpath, got " + root);

    try (Stream<Path> files = Files.walk(root)) {
      return files
          .filter(path -> path.toString().endsWith(".class"))
          .filter(path -> !internalName(path).contains(QUARANTINE))
          .toList();
    }
  }

  private static String internalName(Path classFile) {
    return classFile.toString().replace('\\', '/');
  }

  private static boolean contains(byte[] bytes, String text) {
    byte[] needle = text.getBytes(StandardCharsets.UTF_8);
    outer:
    for (int i = 0; i <= bytes.length - needle.length; i++) {
      for (int j = 0; j < needle.length; j++) {
        if (bytes[i + j] != needle[j]) {
          continue outer;
        }
      }
      return true;
    }

    return false;
  }

  @Test
  @DisplayName("Only classes below client/ reference client only game classes")
  void clientGameClassesStayBelowClientPackage() throws IOException, URISyntaxException {
    List<String> leaks = new ArrayList<>();
    int scanned = 0;
    for (Path classFile : compiledClassesOutsideQuarantine()) {
      scanned++;
      byte[] bytes = Files.readAllBytes(classFile);
      for (String clientPackage : CLIENT_ONLY_PACKAGES) {
        if (contains(bytes, clientPackage)) {
          leaks.add(internalName(classFile) + " references " + clientPackage);
        }
      }
    }
    Assertions.assertTrue(scanned > 300, "Expected the main classes, found " + scanned);
    Assertions.assertEquals(List.of(), leaks);
  }

  @Test
  @DisplayName("Nothing outside client/ references the client package")
  void nothingOutsideTheClientPackageReferencesIt() throws IOException, URISyntaxException {
    List<String> leaks = new ArrayList<>();
    for (Path classFile : compiledClassesOutsideQuarantine()) {
      if (contains(Files.readAllBytes(classFile), QUARANTINE)) {
        leaks.add(internalName(classFile));
      }
    }
    Assertions.assertEquals(List.of(), leaks);
  }
}
