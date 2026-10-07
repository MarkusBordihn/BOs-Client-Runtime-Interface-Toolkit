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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;

public final class RecordingGuiScale {

  private static final int REFERENCE_WIDTH = 1920;
  private static final int REFERENCE_HEIGHT = 1080;
  private static final int MINIMUM_SCALED_WIDTH = 320;
  private static final int MINIMUM_SCALED_HEIGHT = 240;

  private RecordingGuiScale() {}

  public static int scaleFor(RecordingPreset preset, int guiScaleOption, boolean forceUnicode) {
    int referenceScale = scaleAt(REFERENCE_WIDTH, REFERENCE_HEIGHT, guiScaleOption, forceUnicode);
    int proportionalScale =
        Math.max(1, Math.round(referenceScale * preset.height() / (float) REFERENCE_HEIGHT));
    return scaleAt(preset.width(), preset.height(), proportionalScale, forceUnicode);
  }

  public static int scaleAt(
      int framebufferWidth, int framebufferHeight, int guiScaleOption, boolean forceUnicode) {
    int scale = 1;
    while (scale != guiScaleOption
        && scale < framebufferWidth
        && scale < framebufferHeight
        && framebufferWidth / (scale + 1) >= MINIMUM_SCALED_WIDTH
        && framebufferHeight / (scale + 1) >= MINIMUM_SCALED_HEIGHT) {
      scale++;
    }
    if (forceUnicode && scale % 2 != 0) {
      scale++;
    }

    return scale;
  }
}
