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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum StateBundleField implements ShapeField {
  PLAYER(object(ShapeName.PLAYER).optional().orNull()),
  HOTBAR(object(ShapeName.HOTBAR).optional().orNull()),
  INVENTORY(object(ShapeName.INVENTORY).optional().orNull()),
  TARGET(object(ShapeName.TARGET).optional().orNull()),
  WORLD(object(ShapeName.WORLD).optional().orNull()),
  SCREEN(object(ShapeName.SCREEN).optional().orNull()),
  WINDOW(object(ShapeName.WINDOW).optional().orNull()),
  CURSOR(object(ShapeName.CURSOR).optional().orNull()),
  PRESENTATION(object(ShapeName.PRESENTATION).optional().orNull()),
  PROFILE(object(ShapeName.PROFILE).optional().orNull());

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.STATE_BUNDLE, values());

  private final FieldContract contract;

  StateBundleField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
