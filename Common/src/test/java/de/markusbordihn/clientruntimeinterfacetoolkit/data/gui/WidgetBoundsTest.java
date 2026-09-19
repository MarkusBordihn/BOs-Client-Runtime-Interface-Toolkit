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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.gui;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WidgetBoundsTest {

  private static final WidgetBounds LIST = new WidgetBounds(10, 20, 200, 100);

  @Test
  @DisplayName("Contains a row that lies inside")
  void containsARowInside() {
    Assertions.assertTrue(LIST.contains(new WidgetBounds(20, 30, 100, 20)));
  }

  @Test
  @DisplayName("Contains a row that fills it exactly")
  void containsARowFillingItExactly() {
    Assertions.assertTrue(LIST.contains(LIST));
  }

  @Test
  @DisplayName("Does not contain a row scrolled above its top")
  void doesNotContainARowAboveTheTop() {
    Assertions.assertFalse(LIST.contains(new WidgetBounds(20, 10, 100, 20)));
  }

  @Test
  @DisplayName("Does not contain a row reaching past its bottom")
  void doesNotContainARowPastTheBottom() {
    Assertions.assertFalse(LIST.contains(new WidgetBounds(20, 110, 100, 20)));
  }

  @Test
  @DisplayName("Does not contain a row reaching past its right edge")
  void doesNotContainARowPastTheRightEdge() {
    Assertions.assertFalse(LIST.contains(new WidgetBounds(20, 30, 250, 20)));
  }
}
