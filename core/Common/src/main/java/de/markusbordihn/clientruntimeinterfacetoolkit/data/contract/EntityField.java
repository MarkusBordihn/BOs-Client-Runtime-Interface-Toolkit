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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.object;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum EntityField implements ShapeField {
  UUID(of(STRING)),
  TYPE(of(STRING).noting("The entity type id, for example minecraft:villager.")),
  CUSTOM_NAME(of(STRING).orNull()),
  CUSTOM_NAME_VISIBLE(of(BOOLEAN)),
  POSITION(object(ShapeName.POSITION)),
  ROTATION(object(ShapeName.ROTATION)),
  HEAD_YAW(
      of(NUMBER).noting("Degrees the head faces, which may differ from the body yaw.")),
  BOUNDING_BOX(object(ShapeName.ENTITY_BOUNDS)),
  EYE_HEIGHT(of(NUMBER).noting("Blocks between the entity position and its eyes.")),
  POSE(of(STRING).noting("The lower-case pose name, for example standing or crouching.")),
  INVISIBLE(of(BOOLEAN)),
  ON_FIRE(of(BOOLEAN)),
  HEALTH(of(NUMBER).orNull().noting("Half hearts left; null for an entity that has no health.")),
  MAX_HEALTH(of(NUMBER).orNull().noting("Null for an entity that has no health.")),
  VEHICLE(of(STRING).orNull().noting("The uuid of the entity this one rides.")),
  PASSENGERS(array(STRING).noting("The uuids of the entities riding this one.")),
  DISTANCE(of(NUMBER).noting("Blocks between the player and the entity.")),
  TARGETED(of(BOOLEAN).noting("Whether the crosshair of the player rests on this entity."));

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.ENTITY, values());

  private final FieldContract contract;

  EntityField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
