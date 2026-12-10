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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.contract;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.object;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;

public enum GuiWidgetField implements ShapeField {
  ID(
      of(STRING)
          .orNull()
          .noting(
              "The path of the widget in the screen, which addresses it unambiguously. A region a"
                  + " mod registered for a part it draws itself keeps the mod's namespaced id,"
                  + " such as daily_rewards:day_3.")),
  ROLE(
      of(STRING)
          .allowing(WidgetRole.class)
          .noting("A registered region reports region unless the mod chose another role.")),
  CLASS_NAME(
      of(STRING)
          .noting(
              "Fully qualified, so it names the mod a widget comes from; a vanilla GUI class is"
                  + " reported under its official name on every loader, never under the obfuscated"
                  + " name a release runs against. A registered region reports its screen's"
                  + " class.")),
  TEXT(of(STRING).orNull()),
  TEXT_WIDTH(
      of(INTEGER)
          .noting(
              "The width of the label in GUI pixels as the client font measures it, so a label"
                  + " wider than the bounds overflows; a list entry and an icon-only button report"
                  + " 0, their text is the narration and not a drawn label.")),
  TRANSLATION_KEY(of(STRING).orNull()),
  TOOLTIP(of(STRING).orNull()),
  TOOLTIP_TRANSLATION_KEY(of(STRING).orNull()),
  BOUNDS(object(ShapeName.GUI_BOUNDS)),
  ENABLED(of(BOOLEAN)),
  VISIBLE(of(BOOLEAN)),
  FOCUSED(of(BOOLEAN)),
  HOVERED(of(BOOLEAN)),
  CLIPPED(
      of(BOOLEAN)
          .noting(
              "Marks a widget outside an enclosing scroll list or outside the GUI area of the last"
                  + " drawn frame, which is listed but cannot be clicked; it catches neither a"
                  + " widget behind a modal overlay nor one a screen clips itself.")),
  VALUE(
      of(STRING)
          .orNull()
          .noting(
              "The text of an edit box, the state of a checkbox, the option of a cycle button, and"
                  + " the world folder name of an entry in the world list, which tells two worlds"
                  + " with the same display name apart."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.GUI_WIDGET, values());

  private final FieldContract contract;

  GuiWidgetField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
