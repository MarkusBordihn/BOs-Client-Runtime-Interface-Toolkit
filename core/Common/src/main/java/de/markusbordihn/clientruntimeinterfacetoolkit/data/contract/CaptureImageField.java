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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;

public enum CaptureImageField implements ShapeField {
  FORMAT(of(STRING).noting("With transfer retain the requested format, nothing is encoded yet.")),
  WIDTH(of(INTEGER)),
  HEIGHT(of(INTEGER)),
  SPACE(of(STRING).allowing(CoordinateSpace.class)),
  SCALE(of(NUMBER)),
  CROP(
      object(ShapeName.CAPTURE_CROP)
          .optional()
          .noting(
              "The cut region in the space of the request, absent when the image shows the whole"
                  + " frame, also when cropTo screen found no screen panel.")),
  TRANSFER(of(STRING).allowing(ImageTransfer.class)),
  BYTE_COUNT(of(INTEGER).optional().noting("Absent with transfer retain.")),
  BASE64(of(STRING).optional()),
  FRAME_ID(
      of(STRING)
          .optional()
          .noting(
              "Names the binary frame, or with transfer retain the frame for capture.compare and"
                  + " capture.screenshot frameId.")),
  PATH(of(STRING).optional()),
  URL(of(STRING).optional());

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.CAPTURE_IMAGE, values());

  private final FieldContract contract;

  CaptureImageField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
