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

public sealed interface WidgetTarget {

  int NO_INDEX = -1;

  default int index() {
    return NO_INDEX;
  }

  default boolean matches(WidgetDescriptor widget) {
    return false;
  }

  record ById(String id) implements WidgetTarget {
    @Override
    public boolean matches(WidgetDescriptor widget) {
      return this.id.equals(widget.id());
    }
  }

  record ByText(String text, int index) implements WidgetTarget {
    @Override
    public boolean matches(WidgetDescriptor widget) {
      return this.text.equals(widget.text());
    }
  }

  record ByTranslationKey(String translationKey, int index) implements WidgetTarget {
    @Override
    public boolean matches(WidgetDescriptor widget) {
      return this.translationKey.equals(widget.translationKey());
    }
  }

  record ByRole(WidgetRole role, int index) implements WidgetTarget {
    @Override
    public boolean matches(WidgetDescriptor widget) {
      return this.role == widget.role();
    }
  }

  record BySlot(int slot) implements WidgetTarget {}

  record ByPosition(double x, double y) implements WidgetTarget {
    @Override
    public boolean matches(WidgetDescriptor widget) {
      WidgetBounds bounds = widget.bounds();
      return this.x >= bounds.x()
          && this.y >= bounds.y()
          && this.x < bounds.x() + bounds.width()
          && this.y < bounds.y() + bounds.height();
    }
  }
}
