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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ScreenshotFiles {

  public static final String DIRECTORY_PROPERTY = "clientruntime.screenshotDirectory";
  public static final Path DEFAULT_DIRECTORY = Path.of(".client_test", "screenshots");

  private static final String UNNAMED_FILE_NAME = "screenshot";
  private static final String EVIDENCE_FOLDER_SUFFIX = "-evidence";
  private static final Pattern UNSAFE_CHARACTERS = Pattern.compile("[^A-Za-z0-9._-]+");
  private static final int MAXIMUM_CLASS_FOLDER_LENGTH = 40;
  private static final int MAXIMUM_TEST_NAME_LENGTH = 40;
  private static final int MAXIMUM_LABEL_LENGTH = 32;

  // Shared by every client of the test run, so a second client never overwrites a file the first
  // one wrote, and numbers left over from an earlier run are deleted once per run.
  private static final Map<Path, AtomicInteger> COUNTERS = new ConcurrentHashMap<>();

  private final Path directory;

  public ScreenshotFiles(Path directory) {
    this.directory = directory.toAbsolutePath();
  }

  public static Path defaultDirectory() {
    String configured = System.getProperty(DIRECTORY_PROPERTY, "").trim();
    if (configured.isEmpty()) {
      return DEFAULT_DIRECTORY;
    }

    return Path.of(configured);
  }

  private static String fileNamePart(String text, int maximumLength) {
    String safeText = UNSAFE_CHARACTERS.matcher(text.strip()).replaceAll("_");
    if (safeText.length() <= maximumLength) {
      return safeText;
    }

    String fullNameHash = String.format(Locale.ROOT, "%04x", text.strip().hashCode() & 0xFFFF);
    int keptLength = maximumLength - fullNameHash.length() - 2;
    int headLength = (keptLength + 1) / 2;

    return safeText.substring(0, headLength)
        + "-"
        + fullNameHash
        + "-"
        + safeText.substring(safeText.length() - (keptLength - headLength));
  }

  private static String baseName(TestIdentity test, String label) {
    String testPart =
        test.testName().isBlank()
            ? UNNAMED_FILE_NAME
            : fileNamePart(test.testName(), MAXIMUM_TEST_NAME_LENGTH);
    if (label.isBlank()) {
      return testPart;
    }

    return testPart + "-" + fileNamePart(label, MAXIMUM_LABEL_LENGTH);
  }

  private static void deleteNumberedFiles(Path folder, String baseName) {
    if (!Files.isDirectory(folder)) {
      return;
    }

    Pattern numberedFile = Pattern.compile(Pattern.quote(baseName) + "-\\d{2,}\\.png");
    try (Stream<Path> files = Files.list(folder)) {
      for (Path file : files.toList()) {
        if (numberedFile.matcher(file.getFileName().toString()).matches()) {
          Files.deleteIfExists(file);
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot clear old screenshots of " + baseName, e);
    }
  }

  public Path directory() {
    return this.directory;
  }

  public ScreenshotOverview overview() {
    return ScreenshotOverview.of(this);
  }

  public Path folderOf(TestIdentity test) {
    if (test.testClass().isBlank()) {
      return this.directory;
    }

    return this.directory.resolve(fileNamePart(test.testClass(), MAXIMUM_CLASS_FOLDER_LENGTH));
  }

  public Path evidenceFolderOf(TestIdentity test) {
    return this.folderOf(test).resolve(baseName(test, "") + EVIDENCE_FOLDER_SUFFIX);
  }

  public Path next(TestIdentity test, String label) {
    Path folder = this.folderOf(test);
    String baseName = baseName(test, label);
    int number =
        COUNTERS
            .computeIfAbsent(
                folder.resolve(baseName),
                file -> {
                  deleteNumberedFiles(folder, baseName);
                  return new AtomicInteger();
                })
            .incrementAndGet();

    return folder.resolve(String.format(Locale.ROOT, "%s-%02d.png", baseName, number));
  }
}
