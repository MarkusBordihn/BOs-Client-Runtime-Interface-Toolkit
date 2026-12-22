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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import java.util.Arrays;
import java.util.stream.Stream;

public enum WaitConditionField implements ShapeField {
  SEQUENCE_ABOVE(of(INTEGER).optional()),
  SCREEN(of(STRING).optional()),
  SCREEN_NOT(
      of(STRING)
          .optional()
          .noting("Holds while another screen or no screen is open; none waits for any screen.")),
  SCREEN_INSTANCE_OF(
      of(STRING)
          .optional()
          .noting(
              "Holds while the open screen is of that class or extends it, named as in"
                  + " classHierarchy.")),
  WORLD_LOADED(of(BOOLEAN).optional()),
  RESOURCES_LOADED(
      of(BOOLEAN)
          .optional()
          .noting(
              "False until the first state capture and while the resource loading overlay is"
                  + " shown, see loadingOverlay.")),
  CHUNKS_RENDERED(
      of(BOOLEAN)
          .optional()
          .noting(
              "True once a world is loaded, no chunk in view waits to be built and the section of"
                  + " the player is fully shown, see chunksRendered of the world.")),
  PLAYER_AVAILABLE(of(BOOLEAN).optional()),
  POSITION_WITHIN(object(ShapeName.WAIT_AREA).optional()),
  MOVED_BEYOND(
      of(NUMBER)
          .optional()
          .noting(
              "Blocks the player has to get away from the position at the request; needs a"
                  + " player. Rejected by assert.state.")),
  ROTATION_WITHIN(
      object(ShapeName.WAIT_ROTATION)
          .optional()
          .noting("Compares yaw across the -180/180 seam, as the shorter way round.")),
  HEALTH_AT_LEAST(of(NUMBER).optional()),
  AIR_AT_LEAST(
      of(INTEGER)
          .optional()
          .noting("Ticks of air left, see air and maxAir of the vitals.")),
  ON_GROUND(of(BOOLEAN).optional()),
  PLAYER_STILL(
      of(INTEGER)
          .optional()
          .noting(
              "Holds once the player kept its position for that many ticks, counted from the"
                  + " request. Rejected by assert.state.")),
  PLAYER_ON_FIRE(of(BOOLEAN).optional()),
  PLAYER_EFFECT(
      object(ShapeName.WAIT_PLAYER_EFFECT)
          .optional()
          .noting("Reads only the own player, the server sends no effects of other entities.")),
  PLAYER_SHOULDER(object(ShapeName.WAIT_PLAYER_SHOULDER).optional()),
  WIDGET_PRESENT(object(ShapeName.WAIT_WIDGET).optional()),
  LAYOUT_CLEAN(
      object(ShapeName.WAIT_LAYOUT)
          .optional()
          .noting(
              "Checks the widgets gui.inspect reports; text drawn without a widget and the"
                  + " background of a container screen are not seen.")),
  EVENT_RECEIVED(eventReceived()),
  CHAT_MESSAGE(
      object(ShapeName.WAIT_CHAT_MESSAGE)
          .optional()
          .noting(
              "Matches chat lines and action bar messages arriving after the request; /title"
                  + " actionbar is not seen. Rejected by assert.state.")),
  DIMENSION(of(STRING).optional()),
  HOTBAR_SLOT(of(INTEGER).optional()),
  TARGET_BLOCK(object(ShapeName.WAIT_TARGET_BLOCK).optional()),
  TARGET_KIND(of(STRING).optional().allowing(TargetKind.class)),
  BLOCK_STATE(
      object(ShapeName.WAIT_BLOCK_STATE)
          .optional()
          .noting(
              "Reads the block like state.block.get and needs its capability; an unloaded or"
                  + " distant block never matches.")),
  DAY_TIME_WITHIN(
      object(ShapeName.WAIT_DAY_TIME)
          .optional()
          .noting("Takes day time ticks from 0 to 23999 and may wrap around midnight.")),
  ITEM_IN_SLOT(
      object(ShapeName.WAIT_ITEM_SLOT)
          .optional()
          .noting(
              "Reads slot -1 as the carried stack, 0 to 8 as the hotbar and 9 to 40 as the rest of"
                  + " the inventory.")),
  ITEM_COUNT(
      object(ShapeName.WAIT_ITEM_COUNT)
          .optional()
          .noting(
              "Adds up the item over the hotbar, the inventory, the armor and the offhand; the"
                  + " carried stack is not counted.")),
  ENTITY_PRESENT(
      object(ShapeName.WAIT_ENTITY)
          .optional()
          .noting(
              "Reads the entities like state.entities.get and needs its capability; a type or"
                  + " uuid narrows the match.")),
  TICKS_ELAPSED(
      of(INTEGER).optional().noting("Counts from the request. Rejected by assert.state.")),
  SETTLED(
      object(ShapeName.WAIT_SETTLE)
          .optional()
          .noting(
              "Holds once the screen stopped changing for that many ticks and no injected action is"
                  + " still queued. Rejected by assert.state.")),
  DESTROY_STAGE_AT_LEAST(
      of(INTEGER)
          .optional()
          .noting(
              "Takes 0 to 9 and reads destroyStage of the targeted block, so 0 holds as soon as"
                  + " mining made progress.")),
  NOT(
      object(ShapeName.WAIT_CONDITION)
          .optional()
          .noting(
              "Holds while the named condition does not, also while its value is unknown. Takes"
                  + " no other not and no condition rejected by assert.state."));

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
                .toArray(String[]::new))
        .noting("Rejected by assert.state, which checks once instead of watching a span of time.");
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
