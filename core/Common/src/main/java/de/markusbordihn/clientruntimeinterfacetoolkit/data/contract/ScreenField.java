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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.array;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum ScreenField implements ShapeField {
  OPEN(of(BOOLEAN)),
  LOADING_OVERLAY(
      of(BOOLEAN)
          .noting(
              "True while the resource loading overlay covers the client, at start, after F3+T or"
                  + " a resource pack change. Screenshots then show the overlay, and input still"
                  + " reaches the screen behind it.")),
  CLASS_NAME(
      of(STRING)
          .optional()
          .orNull()
          .noting(
              "A vanilla screen is reported under its official name on every loader, never under"
                  + " the obfuscated name a release runs against.")),
  CLASS_HIERARCHY(
      array(STRING)
          .optional()
          .noting(
              "The class of the screen and its superclasses up to, but not including, the vanilla"
                  + " Screen, each under the name className would report.")),
  ID(
      of(STRING)
          .optional()
          .orNull()
          .noting(
              "Derived from the official class name, so the title screen is minecraft:title on"
                  + " every loader.")),
  TITLE(of(STRING).optional().orNull()),
  TITLE_KEY(of(STRING).optional().orNull()),
  IS_PAUSE_SCREEN(of(BOOLEAN).optional()),
  IS_CONTAINER_SCREEN(of(BOOLEAN).optional());

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.SCREEN, values());

  private final FieldContract contract;

  ScreenField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
