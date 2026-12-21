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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerPose;

public enum MovementField implements ShapeField {
  MOVING(of(BOOLEAN)),
  SPRINTING(of(BOOLEAN)),
  SNEAKING(of(BOOLEAN).noting("The sneak key is held, whether or not the body crouches.")),
  SWIMMING(of(BOOLEAN)),
  ON_GROUND(of(BOOLEAN)),
  FLYING(of(BOOLEAN).noting("Creative or spectator flight, not an elytra.")),
  IN_WATER(of(BOOLEAN)),
  ON_CLIMBABLE(of(BOOLEAN).noting("On a ladder, vine or another climbable block.")),
  POSE(
      of(STRING)
          .allowing(PlayerPose.class)
          .noting("The pose the body is drawn in, independent of the keys held."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.MOVEMENT, values());

  private final FieldContract contract;

  MovementField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
