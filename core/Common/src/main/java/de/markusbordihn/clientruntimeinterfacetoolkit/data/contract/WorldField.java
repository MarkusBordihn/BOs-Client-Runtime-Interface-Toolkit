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

public enum WorldField implements ShapeField {
  DIMENSION(of(STRING)),
  DAY_TIME(of(INTEGER)),
  GAME_TIME(of(INTEGER)),
  RAINING(of(BOOLEAN)),
  THUNDERING(of(BOOLEAN)),
  DIFFICULTY(of(STRING)),
  HARDCORE(of(BOOLEAN)),
  SPAWN_POSITION(object(ShapeName.BLOCK_POSITION).orNull()),
  LEVEL_ID(
      of(STRING)
          .orNull()
          .noting("The save folder of a singleplayer world, null on a multiplayer server.")),
  CHUNKS_RENDERED(
      of(BOOLEAN)
          .noting(
              "False while chunks in view still wait to be built or the section of the player is"
                  + " not fully shown yet, for example after joining, teleporting or a render"
                  + " distance change."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.WORLD, values());

  private final FieldContract contract;

  WorldField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
