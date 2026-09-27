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
import java.util.Map;

public final class WidgetRoleMapper {

  private static final Map<String, WidgetRole> ROLES_BY_SIMPLE_NAME = buildRolesBySimpleName();

  private WidgetRoleMapper() {}

  public static WidgetRole roleOf(List<String> superclassNames, boolean container) {
    for (String simpleName : superclassNames) {
      WidgetRole role = ROLES_BY_SIMPLE_NAME.get(simpleName);
      if (role != null) {
        return role;
      }
    }

    return container ? WidgetRole.CONTAINER : WidgetRole.UNKNOWN;
  }

  private static Map<String, WidgetRole> buildRolesBySimpleName() {
    return Map.ofEntries(
        Map.entry("CycleButton", WidgetRole.CYCLE),
        Map.entry("Checkbox", WidgetRole.CHECKBOX),
        Map.entry("TabButton", WidgetRole.TAB),
        Map.entry("AbstractSliderButton", WidgetRole.SLIDER),
        Map.entry("EditBox", WidgetRole.EDIT_BOX),
        Map.entry("Button", WidgetRole.BUTTON),
        Map.entry("AbstractButton", WidgetRole.BUTTON),
        Map.entry("AbstractSelectionList", WidgetRole.LIST),
        Map.entry("ImageWidget", WidgetRole.IMAGE));
  }
}
