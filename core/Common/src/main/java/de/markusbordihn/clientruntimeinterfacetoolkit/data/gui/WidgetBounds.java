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

public record WidgetBounds(int x, int y, int width, int height) {

  public static final WidgetBounds EMPTY = new WidgetBounds(0, 0, 0, 0);

  public static WidgetBounds atPoint(double x, double y) {
    return new WidgetBounds((int) Math.round(x), (int) Math.round(y), 0, 0);
  }

  public double centerX() {
    return this.x + this.width / 2.0d;
  }

  public double centerY() {
    return this.y + this.height / 2.0d;
  }

  public boolean contains(double pointX, double pointY) {
    return pointX >= this.x
        && pointY >= this.y
        && pointX < this.x + this.width
        && pointY < this.y + this.height;
  }

  public boolean contains(WidgetBounds other) {
    return other.x >= this.x
        && other.y >= this.y
        && other.x + other.width <= this.x + this.width
        && other.y + other.height <= this.y + this.height;
  }
}
