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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import java.util.List;
import java.util.Map;

public record Until(Parameters condition) {

  public static final String NO_SCREEN_ID = "none";

  private static final String SEQUENCE_ABOVE = "sequenceAbove";
  private static final String SCREEN = "screen";
  private static final String SCREEN_NOT = "screenNot";
  private static final String SCREEN_INSTANCE_OF = "screenInstanceOf";
  private static final String WORLD_LOADED = "worldLoaded";
  private static final String RESOURCES_LOADED = "resourcesLoaded";
  private static final String CHUNKS_RENDERED = "chunksRendered";
  private static final String PLAYER_AVAILABLE = "playerAvailable";
  private static final String POSITION_WITHIN = "positionWithin";
  private static final String MOVED_BEYOND = "movedBeyond";
  private static final String ROTATION_WITHIN = "rotationWithin";
  private static final String HEALTH_AT_LEAST = "healthAtLeast";
  private static final String AIR_AT_LEAST = "airAtLeast";
  private static final String ON_GROUND = "onGround";
  private static final String PLAYER_STILL = "playerStill";
  private static final String PLAYER_ON_FIRE = "playerOnFire";
  private static final String PLAYER_EFFECT = "playerEffect";
  private static final String PLAYER_SHOULDER = "playerShoulder";
  private static final String WIDGET_PRESENT = "widgetPresent";
  private static final String LAYOUT_CLEAN = "layoutClean";
  private static final String EVENT_RECEIVED = "eventReceived";
  private static final String CHAT_MESSAGE = "chatMessage";
  private static final String DIMENSION = "dimension";
  private static final String HOTBAR_SLOT = "hotbarSlot";
  private static final String TARGET_BLOCK = "targetBlock";
  private static final String TARGET_KIND = "targetKind";
  private static final String BLOCK_STATE = "blockState";
  private static final String DAY_TIME_WITHIN = "dayTimeWithin";
  private static final String ITEM_IN_SLOT = "itemInSlot";
  private static final String ITEM_COUNT = "itemCount";
  private static final String ENTITY_PRESENT = "entityPresent";
  private static final String PRESENT = "present";
  private static final String TICKS_ELAPSED = "ticksElapsed";
  private static final String SETTLED = "settled";
  private static final String DESTROY_STAGE_AT_LEAST = "destroyStageAtLeast";
  private static final String NOT = "not";
  private static final String ENABLED = "enabled";
  private static final String CHECKS = "checks";
  private static final String IGNORE = "ignore";

  public Until {
    if (condition == null || condition.names().size() != 1) {
      throw new IllegalArgumentException("A wait condition names exactly one condition.");
    }
  }

  public static Until screen(String screenId) {
    return new Until(Parameters.of(SCREEN, screenId));
  }

  public static Until noScreen() {
    return screen(NO_SCREEN_ID);
  }

  public static Until screenNot(String screenId) {
    return new Until(Parameters.of(SCREEN_NOT, screenId));
  }

  public static Until screenInstanceOf(String className) {
    return new Until(Parameters.of(SCREEN_INSTANCE_OF, className));
  }

  public static Until sequenceAbove(long sequence) {
    return new Until(Parameters.of().with(SEQUENCE_ABOVE, sequence));
  }

  public static Until worldLoaded(boolean loaded) {
    return new Until(Parameters.of().with(WORLD_LOADED, loaded));
  }

  public static Until resourcesLoaded() {
    return new Until(Parameters.of().with(RESOURCES_LOADED, true));
  }

  public static Until chunksRendered() {
    return new Until(Parameters.of().with(CHUNKS_RENDERED, true));
  }

  public static Until playerAvailable(boolean available) {
    return new Until(Parameters.of().with(PLAYER_AVAILABLE, available));
  }

  public static Until positionWithin(double x, double y, double z, double radius) {
    return new Until(
        Parameters.of()
            .with(
                POSITION_WITHIN,
                Parameters.of().with("x", x).with("y", y).with("z", z).with("radius", radius)));
  }

  public static Until movedBeyond(double distance) {
    return new Until(Parameters.of().with(MOVED_BEYOND, distance));
  }

  public static Until rotationWithin(double yaw, double pitch) {
    return new Until(Parameters.of().with(ROTATION_WITHIN, rotation(yaw, pitch)));
  }

  public static Until rotationWithin(double yaw, double pitch, double tolerance) {
    return new Until(
        Parameters.of().with(ROTATION_WITHIN, rotation(yaw, pitch).with("tolerance", tolerance)));
  }

  private static Parameters rotation(double yaw, double pitch) {
    return Parameters.of().with("yaw", yaw).with("pitch", pitch);
  }

  public static Until healthAtLeast(double health) {
    return new Until(Parameters.of().with(HEALTH_AT_LEAST, health));
  }

  public static Until airAtLeast(int airTicks) {
    return new Until(Parameters.of().with(AIR_AT_LEAST, airTicks));
  }

  public static Until onGround() {
    return new Until(Parameters.of().with(ON_GROUND, true));
  }

  public static Until playerStill(int ticks) {
    return new Until(Parameters.of().with(PLAYER_STILL, ticks));
  }

  public static Until playerOnFire(boolean onFire) {
    return new Until(Parameters.of().with(PLAYER_ON_FIRE, onFire));
  }

  public static Until playerEffect(String effect) {
    return new Until(Parameters.of().with(PLAYER_EFFECT, Parameters.of("effect", effect)));
  }

  public static Until playerEffectAbsent(String effect) {
    return new Until(
        Parameters.of()
            .with(PLAYER_EFFECT, Parameters.of("effect", effect).with("present", false)));
  }

  public static Until playerShoulder(String type) {
    return new Until(Parameters.of().with(PLAYER_SHOULDER, Parameters.of("type", type)));
  }

  public static Until playerShoulderEmpty() {
    return new Until(Parameters.of().with(PLAYER_SHOULDER, Parameters.of().with("present", false)));
  }

  public static Until widgetPresent(By locator) {
    return new Until(Parameters.of().with(WIDGET_PRESENT, locator.asTarget()));
  }

  public static Until widgetEnabled(By locator) {
    if (locator instanceof By.BySlot) {
      throw new IllegalArgumentException("A slot has no enabled state, use widgetPresent.");
    }

    return new Until(Parameters.of().with(WIDGET_PRESENT, locator.asTarget().with(ENABLED, true)));
  }

  public static Until layoutClean() {
    return new Until(Parameters.of().with(LAYOUT_CLEAN, Parameters.of()));
  }

  public static Until layoutClean(List<String> checks, List<String> ignoredWidgetIds) {
    Parameters layout = Parameters.of();
    if (!checks.isEmpty()) {
      layout = layout.withStrings(CHECKS, checks);
    }
    if (!ignoredWidgetIds.isEmpty()) {
      layout = layout.withStrings(IGNORE, ignoredWidgetIds);
    }

    return new Until(Parameters.of().with(LAYOUT_CLEAN, layout));
  }

  public static Until eventReceived(String event) {
    return new Until(Parameters.of(EVENT_RECEIVED, event));
  }

  public static Until chatMessage(String contains) {
    return new Until(Parameters.of().with(CHAT_MESSAGE, Parameters.of("contains", contains)));
  }

  public static Until chatMessageMatching(String pattern) {
    return new Until(Parameters.of().with(CHAT_MESSAGE, Parameters.of("pattern", pattern)));
  }

  public static Until dimension(String dimensionId) {
    return new Until(Parameters.of(DIMENSION, dimensionId));
  }

  public static Until hotbarSlot(int slot) {
    return new Until(Parameters.of().with(HOTBAR_SLOT, slot));
  }

  public static Until targetBlock(String blockId) {
    return new Until(Parameters.of().with(TARGET_BLOCK, Parameters.of("id", blockId)));
  }

  public static Until targetBlockAt(int x, int y, int z) {
    return new Until(
        Parameters.of()
            .with(
                TARGET_BLOCK,
                Parameters.of()
                    .with("position", Parameters.of().with("x", x).with("y", y).with("z", z))));
  }

  public static Until targetBlockAt(BlockPosition block) {
    return targetBlockAt(
        Math.toIntExact(block.x()), Math.toIntExact(block.y()), Math.toIntExact(block.z()));
  }

  public static Until targetKind(String kind) {
    return new Until(Parameters.of(TARGET_KIND, kind));
  }

  public static Until destroyStageAtLeast(int stage) {
    return new Until(Parameters.of().with(DESTROY_STAGE_AT_LEAST, stage));
  }

  public static Until blockState(int x, int y, int z, String blockId) {
    return blockState(x, y, z, blockId, Map.of());
  }

  public static Until blockState(BlockPosition block, String blockId) {
    return blockState(block, blockId, Map.of());
  }

  public static Until blockState(
      BlockPosition block, String blockId, Map<String, String> properties) {
    return blockState(
        Math.toIntExact(block.x()),
        Math.toIntExact(block.y()),
        Math.toIntExact(block.z()),
        blockId,
        properties);
  }

  public static Until blockState(
      int x, int y, int z, String blockId, Map<String, String> properties) {
    Parameters expectedProperties = Parameters.of();
    for (Map.Entry<String, String> property : properties.entrySet()) {
      expectedProperties = expectedProperties.with(property.getKey(), property.getValue());
    }
    Parameters block =
        Parameters.of()
            .with("position", Parameters.of().with("x", x).with("y", y).with("z", z))
            .with("id", blockId);
    if (!expectedProperties.isEmpty()) {
      block = block.with("properties", expectedProperties);
    }

    return new Until(Parameters.of().with(BLOCK_STATE, block));
  }

  public static Until dayTimeWithin(long fromTick, long toTick) {
    return new Until(
        Parameters.of()
            .with(DAY_TIME_WITHIN, Parameters.of().with("from", fromTick).with("to", toTick)));
  }

  public static Until itemInSlot(int slot, String item) {
    return new Until(
        Parameters.of().with(ITEM_IN_SLOT, Parameters.of().with("slot", slot).with("item", item)));
  }

  public static Until itemInSlot(int slot, String item, int count) {
    return new Until(
        Parameters.of()
            .with(
                ITEM_IN_SLOT,
                Parameters.of().with("slot", slot).with("item", item).with("count", count)));
  }

  public static Until itemCount(String item, int atLeast) {
    return new Until(
        Parameters.of()
            .with(ITEM_COUNT, Parameters.of().with("item", item).with("atLeast", atLeast)));
  }

  public static Until entityPresent(Parameters query) {
    return new Until(Parameters.of().with(ENTITY_PRESENT, query));
  }

  public static Until entityAbsent(Parameters query) {
    return entityPresent(query.with(PRESENT, false));
  }

  public static Until ticksElapsed(long ticks) {
    return new Until(Parameters.of().with(TICKS_ELAPSED, ticks));
  }

  public static Until settled(long ticks) {
    return new Until(Parameters.of().with(SETTLED, Parameters.of().with("ticks", ticks)));
  }

  public static Until not(Until condition) {
    if (condition.isWaitOnly() || NOT.equals(condition.name())) {
      throw new IllegalArgumentException(
          "Until.not takes neither another not nor the wait-only condition " + condition.name());
    }

    return new Until(Parameters.of().with(NOT, condition.condition()));
  }

  public String name() {
    return this.condition.names().iterator().next();
  }

  public boolean countsFromTheRequest() {
    return EVENT_RECEIVED.equals(this.name())
        || CHAT_MESSAGE.equals(this.name())
        || MOVED_BEYOND.equals(this.name())
        || TICKS_ELAPSED.equals(this.name());
  }

  boolean missesWhatHappensBeforeTheRequest() {
    return this.countsFromTheRequest() && !TICKS_ELAPSED.equals(this.name());
  }

  public boolean isWaitOnly() {
    return this.countsFromTheRequest()
        || SETTLED.equals(this.name())
        || PLAYER_STILL.equals(this.name());
  }

  boolean waitsForAnEntityToAppear() {
    return ENTITY_PRESENT.equals(this.name())
        && JsonValue.parse(this.condition.toJson())
            .get(ENTITY_PRESENT)
            .find(PRESENT)
            .map(JsonValue::asBoolean)
            .orElse(true);
  }
}
