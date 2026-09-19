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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureWindow;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record Screenshot(CaptureScreenshotResult result, byte[] imageBytes) {

  public CaptureImage image() {
    return this.result.image();
  }

  public CaptureWindow window() {
    return this.result.window();
  }

  public CaptureScreen screen() {
    return this.result.screen();
  }

  public String format() {
    return this.result.image().format();
  }

  public String transfer() {
    return this.result.image().transfer();
  }

  public Path writeTo(Path file) {
    try {
      Path directory = file.getParent();
      if (directory != null) {
        Files.createDirectories(directory);
      }

      Files.write(file, this.imageBytes);
    } catch (IOException e) {
      throw new IllegalStateException("Unable to write the screenshot to " + file + ".", e);
    }

    return file;
  }

  @Override
  public String toString() {
    return "Screenshot[" + this.result + ", received=" + this.imageBytes.length + " bytes]";
  }
}
