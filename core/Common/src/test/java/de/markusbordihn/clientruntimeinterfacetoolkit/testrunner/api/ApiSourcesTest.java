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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApiSourcesTest {

  private static final Path PROJECT_DIRECTORY = Path.of(System.getProperty("user.dir"));
  private static final String REGENERATE = "Run ./gradlew :Common:regenerateRunnerApi";
  private static final String PACKAGE_ROOT =
      ApiSources.SOURCE_ROOT + "/de/markusbordihn/clientruntimeinterfacetoolkit/testrunner";
  private static final List<String> GENERATED_DIRECTORIES =
      List.of(PACKAGE_ROOT + "/api", PACKAGE_ROOT + "/data/api");

  private static Map<String, String> sources;

  @BeforeAll
  static void generateSources() throws IOException {
    sources =
        ApiSources.sources(
            ApiSourceGenerator.contractDocument(),
            ApiSources.licenseFrom(PROJECT_DIRECTORY.resolve(ApiSources.LICENSE_SOURCE)));
  }

  private static String relativeName(Path file) {
    return PROJECT_DIRECTORY.relativize(file).toString().replace('\\', '/');
  }

  private static String withoutWhitespace(String source) {
    return source.replaceAll("\\s+", "");
  }

  @Test
  @DisplayName("Every checked in facade and record is the one the contract describes")
  void checkedInSourcesMatchTheContract() throws IOException {
    for (Map.Entry<String, String> source : sources.entrySet()) {
      Path file = PROJECT_DIRECTORY.resolve(source.getKey());

      Assertions.assertTrue(Files.exists(file), source.getKey() + " is missing. " + REGENERATE);
      Assertions.assertTrue(
          withoutWhitespace(source.getValue())
              .equals(withoutWhitespace(Files.readString(file, StandardCharsets.UTF_8))),
          source.getKey() + " is out of date. " + REGENERATE);
    }
  }

  @Test
  @DisplayName("No source of a command the contract no longer has is left behind")
  void noStaleSourceIsLeftBehind() throws IOException {
    for (String directory : GENERATED_DIRECTORIES) {
      try (Stream<Path> files = Files.walk(PROJECT_DIRECTORY.resolve(directory))) {
        List<String> stale =
            files
                .filter(file -> file.toString().endsWith(".java"))
                .map(ApiSourcesTest::relativeName)
                .filter(name -> !sources.containsKey(name))
                .sorted()
                .toList();

        Assertions.assertEquals(List.of(), stale, "Delete these sources. " + REGENERATE);
      }
    }
  }
}
