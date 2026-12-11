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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenPanelFieldsTest {

  @Test
  @DisplayName("A mod screen's panel fields are read, also from its own superclass")
  void modScreenPanelFieldsAreRead() {
    Assertions.assertEquals(
        new WidgetBounds(40, 12, 200, 150), ScreenPanelFields.panelOf(new EditorScreen()));
  }

  @Test
  @DisplayName("A screen without the four panel fields has no panel")
  void screenWithoutPanelFieldsHasNoPanel() {
    Assertions.assertNull(ScreenPanelFields.panelOf(new PlainScreen()));
  }

  private static class PanelScreen extends Screen {

    protected int leftPos = 40;
    protected int topPos = 12;
    protected final int imageWidth = 200;

    PanelScreen() {
      super(null, null, Component.literal("panel"));
    }
  }

  private static final class EditorScreen extends PanelScreen {

    private final int imageHeight = 150;
  }

  private static final class PlainScreen extends Screen {

    private final int imageWidth = 200;

    PlainScreen() {
      super(null, null, Component.literal("plain"));
    }
  }
}
