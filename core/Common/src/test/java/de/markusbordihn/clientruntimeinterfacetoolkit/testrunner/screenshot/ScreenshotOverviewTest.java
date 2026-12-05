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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestOutcome;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreenshotOverviewTest {

  private static final TestIdentity DIALOG_TEST =
      new TestIdentity("ConfigScreenTest", "opensDialog", "Opens the dialog");
  private static final TestIdentity ITEM_TEST =
      new TestIdentity("ItemRenderTest", "rendersSword", "Renders the sword");

  @TempDir Path directory;

  private Path screenshot(ScreenshotFiles files, TestIdentity test, int width, int height)
      throws IOException {
    Path file = files.next(test, "");
    Files.createDirectories(file.getParent());
    ImageIO.write(
        new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", file.toFile());

    return file;
  }

  @Test
  @DisplayName("The class overview holds only the screenshots of its own test class")
  void classOverviewHoldsItsOwnClass() throws IOException {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);
    ScreenshotOverview overview = files.overview();
    overview.recordScreenshot(
        DIALOG_TEST, Optional.of("Fabric"), this.screenshot(files, DIALOG_TEST, 1920, 1080));
    overview.recordScreenshot(
        DIALOG_TEST, Optional.of("Fabric"), this.screenshot(files, DIALOG_TEST, 854, 480));
    overview.recordScreenshot(
        ITEM_TEST, Optional.empty(), this.screenshot(files, ITEM_TEST, 64, 64));
    overview.recordOutcome(DIALOG_TEST, TestOutcome.FAIL);

    overview.writeClassOverview(DIALOG_TEST.testClass()).join();

    BufferedImage written =
        ImageIO.read(files.folderOf(DIALOG_TEST).resolve(ScreenshotOverview.FILE_NAME).toFile());
    Assertions.assertEquals(12 + 2 * (480 + 12), written.getWidth());
    Assertions.assertFalse(
        Files.exists(files.folderOf(ITEM_TEST).resolve(ScreenshotOverview.FILE_NAME)));
  }

  @Test
  @DisplayName("A long run overview continues on further pages and drops stale ones")
  void runOverviewContinuesOnFurtherPages() throws IOException {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);
    ScreenshotOverview overview = files.overview();
    Path screenshot = this.screenshot(files, ITEM_TEST, 64, 64);
    for (int i = 0; i < 97; i++) {
      overview.recordScreenshot(ITEM_TEST, Optional.empty(), screenshot);
    }
    Files.createFile(this.directory.resolve("overview-page3.png"));

    overview.writeRunOverview();

    Assertions.assertTrue(Files.isRegularFile(this.directory.resolve("overview.png")));
    Assertions.assertTrue(Files.isRegularFile(this.directory.resolve("overview-page2.png")));
    Assertions.assertFalse(Files.exists(this.directory.resolve("overview-page3.png")));
  }

  @Test
  @DisplayName("A screenshot deleted after it was recorded leaves the overview")
  void deletedScreenshotLeavesTheOverview() throws IOException {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);
    ScreenshotOverview overview = files.overview();
    overview.recordScreenshot(
        DIALOG_TEST, Optional.empty(), this.screenshot(files, DIALOG_TEST, 64, 64));
    Path deletedScreenshot = this.screenshot(files, DIALOG_TEST, 64, 64);
    overview.recordScreenshot(DIALOG_TEST, Optional.empty(), deletedScreenshot);
    Files.delete(deletedScreenshot);

    overview.writeRunOverview();

    BufferedImage written =
        ImageIO.read(this.directory.resolve(ScreenshotOverview.FILE_NAME).toFile());
    Assertions.assertEquals(12 + 480 + 12, written.getWidth());
  }

  @Test
  @DisplayName("A run without screenshots writes no overview")
  void runWithoutScreenshotsWritesNothing() {
    new ScreenshotFiles(this.directory).overview().writeRunOverview();

    Assertions.assertFalse(Files.exists(this.directory.resolve(ScreenshotOverview.FILE_NAME)));
  }
}
