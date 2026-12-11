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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FramePixelsTest {

  @Test
  @DisplayName("Bottom-up ABGR rows become opaque top-down ARGB rows, the middle row included")
  void bottomUpAbgrBecomesOpaqueTopDownArgb() {
    int[] abgrBottomUp = {
      0x00332211, 0x80665544, 0x7F998877, 0x01CCBBAA, 0xFFFFEEDD, 0x00000000,
    };

    int[] argbTopDown = FramePixels.toOpaqueArgbTopDown(abgrBottomUp, 2, 3);

    Assertions.assertArrayEquals(
        new int[] {
          0xFFDDEEFF, 0xFF000000, 0xFF778899, 0xFFAABBCC, 0xFF112233, 0xFF445566,
        },
        argbTopDown);
  }
}
