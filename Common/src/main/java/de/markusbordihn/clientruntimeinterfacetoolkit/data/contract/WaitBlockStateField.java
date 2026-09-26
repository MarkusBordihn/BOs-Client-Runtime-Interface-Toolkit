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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum WaitBlockStateField implements ShapeField {
  POSITION(object(ShapeName.BLOCK_POSITION)),
  ID(of(STRING).optional()),
  PROPERTIES(
      of(OBJECT)
          .optional()
          .noting(
              "Holds when every named property has that value; a value may be a string, a"
                  + " boolean or a whole number."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.WAIT_BLOCK_STATE, values());

  private final FieldContract contract;

  WaitBlockStateField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
