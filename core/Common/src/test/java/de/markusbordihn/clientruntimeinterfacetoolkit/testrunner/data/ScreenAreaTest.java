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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureCrop;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenAreaTest {

  private static final long SCREEN_WIDTH = 300L;
  private static final long SCREEN_HEIGHT = 150L;

  private static Set<ScreenArea> areasOf(long x, long y, long width, long height) {
    return ScreenArea.areasCovering(
        new CaptureCrop(x, y, width, height), SCREEN_WIDTH, SCREEN_HEIGHT);
  }

  @Test
  @DisplayName("A change inside one corner names only that corner")
  void cornersNameOnlyThemselves() {
    Assertions.assertEquals(EnumSet.of(ScreenArea.TOP_LEFT), areasOf(0, 0, 10, 10));
    Assertions.assertEquals(EnumSet.of(ScreenArea.TOP_RIGHT), areasOf(290, 0, 10, 10));
    Assertions.assertEquals(EnumSet.of(ScreenArea.BOTTOM_LEFT), areasOf(0, 140, 10, 10));
    Assertions.assertEquals(EnumSet.of(ScreenArea.BOTTOM_RIGHT), areasOf(290, 140, 10, 10));
  }

  @Test
  @DisplayName("A change ending right before a cell border stays in its own cell")
  void cellBordersAreExclusive() {
    Assertions.assertEquals(EnumSet.of(ScreenArea.TOP_LEFT), areasOf(0, 0, 100, 50));
    Assertions.assertEquals(EnumSet.of(ScreenArea.CENTER), areasOf(100, 50, 100, 50));
  }

  @Test
  @DisplayName("A change across a border names every cell it touches")
  void spanningChangeNamesEveryCell() {
    Assertions.assertEquals(
        EnumSet.of(ScreenArea.TOP, ScreenArea.TOP_RIGHT, ScreenArea.CENTER, ScreenArea.RIGHT),
        areasOf(150, 40, 150, 30));
    Assertions.assertEquals(EnumSet.allOf(ScreenArea.class), areasOf(0, 0, 300, 150));
  }

  @Test
  @DisplayName("A change of zero size still names the cell it sits in")
  void emptySizeNamesItsCell() {
    Assertions.assertEquals(EnumSet.of(ScreenArea.BOTTOM), areasOf(150, 120, 0, 0));
  }

  @Test
  @DisplayName("Bounds beyond the screen are clamped to the outer cells")
  void outsideBoundsAreClamped() {
    Assertions.assertEquals(EnumSet.of(ScreenArea.TOP_LEFT), areasOf(-20, -20, 5, 5));
    Assertions.assertEquals(EnumSet.of(ScreenArea.BOTTOM_RIGHT), areasOf(310, 160, 40, 40));
  }

  @Test
  @DisplayName("A screen without a positive size is refused")
  void emptyScreenIsRefused() {
    CaptureCrop bounds = new CaptureCrop(0, 0, 1, 1);

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ScreenArea.areasCovering(bounds, 0, SCREEN_HEIGHT));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ScreenArea.areasCovering(bounds, SCREEN_WIDTH, -1));
  }
}
