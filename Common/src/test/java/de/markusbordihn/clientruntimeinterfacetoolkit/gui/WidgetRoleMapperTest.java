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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WidgetRoleMapperTest {

  @Test
  @DisplayName("Maps a widget by its own class name")
  void mapsTheOwnClassName() {
    Assertions.assertEquals(
        WidgetRole.EDIT_BOX, WidgetRoleMapper.roleOf(List.of("EditBox", "AbstractWidget"), false));
  }

  @Test
  @DisplayName("Maps a subclass by the first known name in its hierarchy")
  void mapsTheNearestKnownSuperclass() {
    Assertions.assertEquals(
        WidgetRole.CHECKBOX,
        WidgetRoleMapper.roleOf(
            List.of("OptionCheckbox", "Checkbox", "AbstractButton", "AbstractWidget"), false));
  }

  @Test
  @DisplayName("Falls back to a container when no name in the hierarchy is known")
  void fallsBackToAContainer() {
    Assertions.assertEquals(
        WidgetRole.CONTAINER, WidgetRoleMapper.roleOf(List.of("CustomPanel"), true));
  }

  @Test
  @DisplayName("Falls back to unknown for a plain widget without a known name")
  void fallsBackToUnknown() {
    Assertions.assertEquals(
        WidgetRole.UNKNOWN, WidgetRoleMapper.roleOf(List.of("CustomWidget"), false));
  }

  @Test
  @DisplayName("Prefers the known role over the container fallback")
  void prefersTheKnownRoleOverTheContainer() {
    Assertions.assertEquals(
        WidgetRole.LIST,
        WidgetRoleMapper.roleOf(List.of("ServerList", "AbstractSelectionList"), true));
  }
}
