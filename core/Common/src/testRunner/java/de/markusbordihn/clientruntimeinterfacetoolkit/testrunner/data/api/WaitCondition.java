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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.Optional;

public record WaitCondition(
    Optional<Long> sequenceAbove,
    Optional<String> screen,
    Optional<String> screenNot,
    Optional<Boolean> worldLoaded,
    Optional<Boolean> resourcesLoaded,
    Optional<Boolean> playerAvailable,
    Optional<WaitArea> positionWithin,
    Optional<Double> healthAtLeast,
    Optional<WaitWidget> widgetPresent,
    Optional<WaitLayout> layoutClean,
    Optional<String> eventReceived,
    Optional<String> dimension,
    Optional<Long> hotbarSlot,
    Optional<WaitTargetBlock> targetBlock,
    Optional<WaitBlockState> blockState,
    Optional<WaitDayTime> dayTimeWithin,
    Optional<WaitItemSlot> itemInSlot,
    Optional<Long> ticksElapsed,
    Optional<WaitSettle> settled) {

  public static WaitCondition from(JsonValue value) {
    return new WaitCondition(
        value.find("sequenceAbove").map(JsonValue::asLong),
        value.optionalString("screen"),
        value.optionalString("screenNot"),
        value.find("worldLoaded").map(JsonValue::asBoolean),
        value.find("resourcesLoaded").map(JsonValue::asBoolean),
        value.find("playerAvailable").map(JsonValue::asBoolean),
        value.find("positionWithin").map(WaitArea::from),
        value.find("healthAtLeast").map(JsonValue::asDouble),
        value.find("widgetPresent").map(WaitWidget::from),
        value.find("layoutClean").map(WaitLayout::from),
        value.optionalString("eventReceived"),
        value.optionalString("dimension"),
        value.find("hotbarSlot").map(JsonValue::asLong),
        value.find("targetBlock").map(WaitTargetBlock::from),
        value.find("blockState").map(WaitBlockState::from),
        value.find("dayTimeWithin").map(WaitDayTime::from),
        value.find("itemInSlot").map(WaitItemSlot::from),
        value.find("ticksElapsed").map(JsonValue::asLong),
        value.find("settled").map(WaitSettle::from));
  }
}
