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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.capture;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import java.util.Objects;

public record CapturedFrame(
    int width,
    int height,
    int[] argb,
    WindowSnapshot window,
    ScreenSnapshot screen,
    CropRegion guiScreenPanel) {

  public CapturedFrame(
      int width, int height, int[] argb, WindowSnapshot window, ScreenSnapshot screen) {
    this(width, height, argb, window, screen, null);
  }

  public CapturedFrame {
    Objects.requireNonNull(argb, "argb");
    Objects.requireNonNull(window, "window");
    Objects.requireNonNull(screen, "screen");
    if (width < 1 || height < 1) {
      throw new IllegalArgumentException("Frame must not be empty: " + width + "x" + height);
    }

    if (argb.length != width * height) {
      throw new IllegalArgumentException(
          "Expected " + width * height + " pixels but got " + argb.length + ".");
    }
  }

  public CapturedFrame withPixels(int width, int height, int[] argb) {
    return new CapturedFrame(width, height, argb, this.window, this.screen, this.guiScreenPanel);
  }

  public CapturedFrame withGuiScreenPanel(CropRegion guiScreenPanel) {
    return new CapturedFrame(
        this.width, this.height, this.argb, this.window, this.screen, guiScreenPanel);
  }
}
