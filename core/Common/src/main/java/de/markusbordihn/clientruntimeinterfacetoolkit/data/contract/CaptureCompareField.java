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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum CaptureCompareField implements ShapeField {
  CHANGED_PIXELS(of(INTEGER).noting("Counted in pixels of the retained image.")),
  TOTAL_PIXELS(of(INTEGER).noting("The pixels inside the compared region.")),
  CHANGED_RATIO(of(NUMBER)),
  CHANGED_BOUNDS(
      object(ShapeName.CAPTURE_CROP)
          .orNull()
          .noting("Encloses every changed pixel, read in the space of the baseline like crop.")),
  SPACE_WIDTH(of(INTEGER).noting("The width of the baseline space at the new frame.")),
  SPACE_HEIGHT(of(INTEGER).noting("The height of the baseline space at the new frame.")),
  FRAME_ID(of(STRING).optional().noting("The retained new frame, present with retain.")),
  CAPTURED_FRAMES(of(INTEGER).optional().noting("Present with awaitStable or awaitRatio.")),
  RATIO_REACHED(
      of(BOOLEAN)
          .optional()
          .noting("Present with awaitRatio, false when its timeout passed before the bound."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.CAPTURE_COMPARISON, values());

  private final FieldContract contract;

  CaptureCompareField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
