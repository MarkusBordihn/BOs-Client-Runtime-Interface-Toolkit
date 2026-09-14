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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VirtualCursorTest {

  private static final CursorSnapshot POSITION =
      new CursorSnapshot(12.0d, 34.0d, CoordinateSpace.GUI);

  private final VirtualCursor cursor = new VirtualCursor();

  @Test
  @DisplayName("Falls back to the real mouse until it was moved")
  void fallsBackToTheRealMouse() {
    Assertions.assertNull(this.cursor.position());
    Assertions.assertEquals(
        InputFixtures.screen().mouseCursor(), this.cursor.resolve(InputFixtures.screen()));
  }

  @Test
  @DisplayName("Keeps the position it was moved to")
  void keepsTheMovedPosition() {
    this.cursor.moveTo(POSITION);

    Assertions.assertEquals(POSITION, this.cursor.position());
    Assertions.assertEquals(POSITION, this.cursor.resolve(InputFixtures.screen()));
  }

  @Test
  @DisplayName("Returns to the real mouse after a reset")
  void returnsToTheRealMouseAfterAReset() {
    this.cursor.moveTo(POSITION);
    this.cursor.reset();

    Assertions.assertNull(this.cursor.position());
    Assertions.assertEquals(
        InputFixtures.screen().mouseCursor(), this.cursor.resolve(InputFixtures.screen()));
  }
}
