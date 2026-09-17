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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.Arrays;
import java.util.stream.Stream;

public enum WaitConditionField implements ShapeField {
  SEQUENCE_ABOVE(of(INTEGER).optional()),
  SCREEN(of(STRING).optional()),
  WORLD_LOADED(of(BOOLEAN).optional()),
  PLAYER_AVAILABLE(of(BOOLEAN).optional()),
  POSITION_WITHIN(object(ShapeName.WAIT_AREA).optional()),
  HEALTH_AT_LEAST(of(NUMBER).optional()),
  WIDGET_PRESENT(object(ShapeName.WAIT_WIDGET).optional()),
  EVENT_RECEIVED(eventReceived()),
  DIMENSION(of(STRING).optional()),
  HOTBAR_SLOT(of(INTEGER).optional()),
  TARGET_BLOCK(object(ShapeName.WAIT_TARGET_BLOCK).optional()),
  DAY_TIME_WITHIN(object(ShapeName.WAIT_DAY_TIME).optional()),
  ITEM_IN_SLOT(object(ShapeName.WAIT_ITEM_SLOT).optional()),
  TICKS_ELAPSED(of(INTEGER).optional()),
  SETTLED(object(ShapeName.WAIT_SETTLE).optional());

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.WAIT_CONDITION, values());

  private final FieldContract contract;

  WaitConditionField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  private static FieldContract eventReceived() {
    return of(STRING)
        .optional()
        .allowing(
            Stream.concat(
                    Arrays.stream(EventFamily.values()).map(EventFamily::wireName),
                    Arrays.stream(EventName.values()).map(EventName::wireName))
                .toArray(String[]::new));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
