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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotFiles;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.opentest4j.TestAbortedException;

final class TestRunEvidence {

  private static final String PARAM_NAME = "name";
  private static final String PARAM_TAGS = "tags";
  private static final String PARAM_STATUS = "status";
  private static final String PARAM_REASON = "reason";
  private static final String RUN_STATUS_PASS = "PASS";
  private static final String RUN_STATUS_FAIL = "FAIL";
  private static final String RUN_STATUS_ABORTED = "ABORTED";
  private static final String EVIDENCE_SCREENSHOT_FILE = "screenshot.png";
  private static final int MAXIMUM_RUN_TEXT_LENGTH = 64;
  private static final int MAXIMUM_RUN_REASON_LENGTH = 512;

  private static final System.Logger log = System.getLogger(TestRunEvidence.class.getName());

  private final GameClient client;
  private final ScreenshotFiles screenshotFiles;
  private final ThreadLocal<TestIdentity> runOfThread = new ThreadLocal<>();

  TestRunEvidence(GameClient client, ScreenshotFiles screenshotFiles) {
    this.client = client;
    this.screenshotFiles = screenshotFiles;
  }

  private static void copyDirectory(Path source, Path target) throws IOException {
    try (Stream<Path> files = Files.walk(source)) {
      for (Path file : files.toList()) {
        Path copy = target.resolve(source.relativize(file).toString());
        if (Files.isDirectory(file)) {
          Files.createDirectories(copy);
        } else {
          Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
        }
      }
    }
  }

  private static String runStatusOf(Throwable failure) {
    return failure instanceof TestAbortedException ? RUN_STATUS_ABORTED : RUN_STATUS_FAIL;
  }

  void begin() {
    if (!this.client.sessionSetup().recordsRunEvidence() || !this.client.isOpen()) {
      return;
    }

    TestIdentity test = this.client.currentTest();
    List<String> tags =
        Stream.concat(this.client.suiteName().stream(), Stream.of(test.testClass()))
            .filter(tag -> !tag.isBlank())
            .map(tag -> GameClient.shortened(tag, MAXIMUM_RUN_TEXT_LENGTH))
            .toList();
    try {
      this.client
          .api()
          .run()
          .begin(
              Parameters.of(
                      PARAM_NAME, GameClient.shortened(test.testName(), MAXIMUM_RUN_TEXT_LENGTH))
                  .withStrings(PARAM_TAGS, tags));
      this.runOfThread.set(test);
    } catch (CommandFailedException e) {
      if (!e.hasErrorCode(ApiErrorCode.CAPABILITY_UNAVAILABLE)) {
        log.log(
            System.Logger.Level.WARNING,
            "No evidence run for {0}: {1}",
            test.title(),
            e.getMessage());
      }
    }
  }

  Optional<String> end(Optional<Throwable> failure) {
    TestIdentity test = this.runOfThread.get();
    this.runOfThread.remove();
    if (test == null || !this.client.isOpen()) {
      return Optional.empty();
    }

    Parameters parameters =
        failure
            .map(
                throwable ->
                    Parameters.of(PARAM_STATUS, runStatusOf(throwable))
                        .with(
                            PARAM_REASON,
                            GameClient.shortened(
                                String.valueOf(throwable), MAXIMUM_RUN_REASON_LENGTH)))
            .orElse(Parameters.of(PARAM_STATUS, RUN_STATUS_PASS));
    try {
      return this.client
          .api()
          .run()
          .end(parameters)
          .evidencePath()
          .map(evidencePath -> this.keepEvidence(test, evidencePath));
    } catch (CommandFailedException e) {
      if (!e.hasErrorCode(ApiErrorCode.POLICY_DENIED)) {
        log.log(
            System.Logger.Level.WARNING,
            "Unable to end the evidence run of {0}: {1}",
            test.title(),
            e.getMessage());
      }

      return Optional.empty();
    } catch (RuntimeException e) {
      log.log(System.Logger.Level.WARNING, "Unable to end the evidence run of " + test.title(), e);

      return Optional.empty();
    }
  }

  private String keepEvidence(TestIdentity test, String evidencePath) {
    String screenNotice = ", open screen " + this.client.screenIdOrUnknown() + ".";
    Optional<Path> bundle =
        this.client.gameDirectory().map(gameDirectory -> gameDirectory.resolve(evidencePath));
    if (bundle.isEmpty() || !Files.isDirectory(bundle.get())) {
      return "Evidence bundle of the client: " + evidencePath + screenNotice;
    }

    Path copy = this.screenshotFiles.evidenceFolderOf(test);
    try {
      copyDirectory(bundle.get(), copy);
    } catch (IOException | UncheckedIOException e) {
      log.log(System.Logger.Level.WARNING, "Unable to copy the evidence bundle " + bundle.get(), e);

      return "Evidence bundle: " + bundle.get() + screenNotice;
    }

    Path evidenceScreenshot = copy.resolve(EVIDENCE_SCREENSHOT_FILE);
    if (Files.isRegularFile(evidenceScreenshot)) {
      this.screenshotFiles
          .overview()
          .recordScreenshot(test, this.client.suiteName(), evidenceScreenshot);
    }

    return "Evidence bundle: " + copy + screenNotice;
  }
}
