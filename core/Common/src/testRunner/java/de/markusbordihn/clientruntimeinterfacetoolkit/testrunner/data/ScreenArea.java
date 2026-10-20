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

public enum ScreenArea {
  TOP_LEFT(0, 0),
  TOP(1, 0),
  TOP_RIGHT(2, 0),
  LEFT(0, 1),
  CENTER(1, 1),
  RIGHT(2, 1),
  BOTTOM_LEFT(0, 2),
  BOTTOM(1, 2),
  BOTTOM_RIGHT(2, 2);

  private static final int CELLS_PER_AXIS = 3;

  private final int column;
  private final int row;

  ScreenArea(int column, int row) {
    this.column = column;
    this.row = row;
  }

  public static Set<ScreenArea> areasCovering(
      CaptureCrop bounds, long screenWidth, long screenHeight) {
    if (screenWidth <= 0 || screenHeight <= 0) {
      throw new IllegalArgumentException(
          "The screen needs a positive size, got " + screenWidth + "x" + screenHeight + ".");
    }

    int firstColumn = cellOf(bounds.x(), screenWidth);
    int lastColumn = cellOf(bounds.x() + Math.max(bounds.width(), 1) - 1, screenWidth);
    int firstRow = cellOf(bounds.y(), screenHeight);
    int lastRow = cellOf(bounds.y() + Math.max(bounds.height(), 1) - 1, screenHeight);
    Set<ScreenArea> covered = EnumSet.noneOf(ScreenArea.class);
    for (ScreenArea area : values()) {
      if (area.column >= firstColumn
          && area.column <= lastColumn
          && area.row >= firstRow
          && area.row <= lastRow) {
        covered.add(area);
      }
    }

    return covered;
  }

  private static int cellOf(long coordinate, long extent) {
    long cell = Math.floorDiv(coordinate * CELLS_PER_AXIS, extent);
    return (int) Math.max(0, Math.min(cell, CELLS_PER_AXIS - 1));
  }
}
