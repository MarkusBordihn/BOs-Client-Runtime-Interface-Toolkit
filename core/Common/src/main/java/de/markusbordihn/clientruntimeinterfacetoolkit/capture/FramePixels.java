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

package de.markusbordihn.clientruntimeinterfacetoolkit.capture;

public final class FramePixels {

  private static final int OPAQUE_ALPHA = 0xFF000000;

  private FramePixels() {}

  public static int[] toOpaqueArgbTopDown(int[] abgrBottomUp, int width, int height) {
    for (int topRow = 0, bottomRow = height - 1; topRow <= bottomRow; topRow++, bottomRow--) {
      int topStart = topRow * width;
      int bottomStart = bottomRow * width;
      for (int column = 0; column < width; column++) {
        int top = abgrBottomUp[topStart + column];
        abgrBottomUp[topStart + column] = opaqueArgb(abgrBottomUp[bottomStart + column]);
        abgrBottomUp[bottomStart + column] = opaqueArgb(top);
      }
    }

    return abgrBottomUp;
  }

  private static int opaqueArgb(int abgr) {
    return OPAQUE_ALPHA | (abgr & 0xFF) << 16 | abgr & 0xFF00 | (abgr >>> 16) & 0xFF;
  }
}
