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

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record ScreenshotOptions(
    Space space,
    int maximumWidth,
    Optional<CropRegion> cropRegion,
    boolean cropsToScreen,
    boolean parksCursor) {

  public static final int UNSCALED = 0;
  public static final ScreenshotOptions DEFAULT =
      new ScreenshotOptions(Space.GUI, UNSCALED, Optional.empty(), false, false);

  public ScreenshotOptions {
    Objects.requireNonNull(space, "space");
    Objects.requireNonNull(cropRegion, "cropRegion");
    if (maximumWidth < 0) {
      throw new IllegalArgumentException(
          "A maximum width of zero keeps the size, less is unknown.");
    }

    if (cropRegion.isPresent() && cropsToScreen) {
      throw new IllegalArgumentException(
          "A crop region and a crop to the screen exclude each other.");
    }
  }

  public ScreenshotOptions withSpace(Space space) {
    return new ScreenshotOptions(
        space, this.maximumWidth, this.cropRegion, this.cropsToScreen, this.parksCursor);
  }

  public ScreenshotOptions withMaximumWidth(int maximumWidth) {
    return new ScreenshotOptions(
        this.space, maximumWidth, this.cropRegion, this.cropsToScreen, this.parksCursor);
  }

  public ScreenshotOptions withCropRegion(int x, int y, int width, int height) {
    return new ScreenshotOptions(
        this.space,
        this.maximumWidth,
        Optional.of(new CropRegion(x, y, width, height)),
        false,
        this.parksCursor);
  }

  public ScreenshotOptions withCropToScreen() {
    return new ScreenshotOptions(
        this.space, this.maximumWidth, Optional.empty(), true, this.parksCursor);
  }

  public ScreenshotOptions withParkedCursor(boolean parksCursor) {
    return new ScreenshotOptions(
        this.space, this.maximumWidth, this.cropRegion, this.cropsToScreen, parksCursor);
  }

  public enum Space {
    GUI,
    WINDOW;

    public String wireName() {
      return this.name().toLowerCase(Locale.ROOT);
    }
  }

  public record CropRegion(int x, int y, int width, int height) {

    public CropRegion {
      if (width <= 0 || height <= 0) {
        throw new IllegalArgumentException("A crop region needs a positive width and height.");
      }
    }
  }
}
