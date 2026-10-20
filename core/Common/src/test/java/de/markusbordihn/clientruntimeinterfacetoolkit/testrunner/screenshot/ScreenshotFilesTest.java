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
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreenshotFilesTest {

  private static final TestIdentity TEST =
      new TestIdentity("ConfigScreenTest", "opensDialog", "Opens the dialog");

  @TempDir Path directory;

  @Test
  @DisplayName("A screenshot lands in the folder of its test class, named after the test and label")
  void screenshotIsNamedAfterItsTest() {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);

    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("opensDialog-after_click-01.png"),
        files.next(TEST, "after click"));
    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("opensDialog-01.png"),
        files.next(TEST, ""));
  }

  @Test
  @DisplayName("Repeated screenshots of one test count up instead of overwriting")
  void repeatedScreenshotsCountUp() {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);
    files.next(TEST, "dialog");

    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("opensDialog-dialog-02.png"),
        files.next(TEST, "dialog"));
  }

  @Test
  @DisplayName("A screenshot outside a test lands in the directory itself")
  void screenshotOutsideATest() {
    Assertions.assertEquals(
        this.directory.resolve("screenshot-title-01.png"),
        new ScreenshotFiles(this.directory).next(TestIdentity.UNNAMED, "title"));
  }

  @Test
  @DisplayName("A renamed test keeps its class folder and uses the new name")
  void renamedTestKeepsItsClassFolder() {
    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("Skin_tab-01.png"),
        new ScreenshotFiles(this.directory).next(TEST.withTestName("Skin tab"), ""));
  }

  @Test
  @DisplayName(
      "Long names are cut in the middle around a hash of the full name, so each keeps its file")
  void longNamesAreCutWithAHash() {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);
    TestIdentity test = new TestIdentity("C".repeat(60), "t".repeat(60) + "A", "");
    TestIdentity sibling = new TestIdentity("C".repeat(60), "t".repeat(60) + "B", "");
    String label = "l".repeat(60);

    Path file = files.next(test, label);
    Path siblingFile = files.next(sibling, label);

    Assertions.assertTrue(
        file.getParent().getFileName().toString().matches("C{17}-[0-9a-f]{4}-C{17}"),
        file.toString());
    Assertions.assertTrue(
        file.getFileName()
            .toString()
            .matches("t{17}-[0-9a-f]{4}-t{16}A-l{13}-[0-9a-f]{4}-l{13}-01\\.png"),
        file.toString());
    Assertions.assertTrue(siblingFile.getFileName().toString().endsWith("-01.png"));
    Assertions.assertNotEquals(file, siblingFile);
    Assertions.assertEquals(
        file.getFileName(),
        new ScreenshotFiles(this.directory.resolve("rerun")).next(test, label).getFileName());
  }

  @Test
  @DisplayName("A label naming an item and its color is kept whole")
  void itemAndColorLabelIsKeptWhole() {
    Assertions.assertEquals(
        this.directory
            .resolve("ConfigScreenTest")
            .resolve("opensDialog-plasma-blade-die-light-blue-01.png"),
        new ScreenshotFiles(this.directory).next(TEST, "plasma-blade-die-light-blue"));
  }

  @Test
  @DisplayName("A cut label keeps its start and its end, where variants of a name differ")
  void cutLabelKeepsStartAndEnd() {
    String fileName =
        new ScreenshotFiles(this.directory)
            .next(TEST, "plasma-blade-die-with-glowing-runes-light-blue")
            .getFileName()
            .toString();

    Assertions.assertTrue(
        fileName.matches("opensDialog-plasma-blade--[0-9a-f]{4}-es-light-blue-01\\.png"), fileName);
  }

  @Test
  @DisplayName("A second client of the same run counts on instead of overwriting")
  void secondClientCountsOn() {
    new ScreenshotFiles(this.directory).next(TEST, "dialog");

    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("opensDialog-dialog-02.png"),
        new ScreenshotFiles(this.directory).next(TEST, "dialog"));
  }

  @Test
  @DisplayName("The first screenshot of a run deletes the numbered files of an earlier run")
  void firstScreenshotDeletesAnEarlierRun() throws IOException {
    Path folder = Files.createDirectories(this.directory.resolve("ConfigScreenTest"));
    Path staleFile = Files.createFile(folder.resolve("opensDialog-dialog-03.png"));
    Path otherLabel = Files.createFile(folder.resolve("opensDialog-dialog_open-01.png"));
    Path unnumbered = Files.createFile(folder.resolve("opensDialog-dialog.png"));

    Path file = new ScreenshotFiles(this.directory).next(TEST, "dialog");

    Assertions.assertEquals(folder.resolve("opensDialog-dialog-01.png"), file);
    Assertions.assertFalse(Files.exists(staleFile));
    Assertions.assertTrue(Files.exists(otherLabel));
    Assertions.assertTrue(Files.exists(unnumbered));
  }

  @Test
  @DisplayName("A label cannot leave the screenshot directory")
  void labelCannotLeaveTheDirectory() {
    Path file = new ScreenshotFiles(this.directory).next(TEST, "../../escape");

    Assertions.assertEquals(this.directory.resolve("ConfigScreenTest"), file.getParent());
  }

  @Test
  @DisplayName("The evidence of a failed test lands next to its screenshots")
  void evidenceLandsNextToTheScreenshots() {
    ScreenshotFiles files = new ScreenshotFiles(this.directory);

    Assertions.assertEquals(this.directory.resolve("ConfigScreenTest"), files.folderOf(TEST));
    Assertions.assertEquals(
        this.directory.resolve("ConfigScreenTest").resolve("opensDialog-evidence"),
        files.evidenceFolderOf(TEST));
    Assertions.assertEquals(this.directory, files.folderOf(TestIdentity.UNNAMED));
  }
}
