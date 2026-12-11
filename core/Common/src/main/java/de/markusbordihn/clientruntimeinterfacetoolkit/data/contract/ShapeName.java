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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum ShapeName implements WireNamed {
  POSITION,
  BLOCK_POSITION,
  POINT,
  ROTATION,
  VITALS,
  MOVEMENT,
  PLAYER,
  ITEM_STACK,
  HOTBAR,
  INVENTORY,
  TARGET,
  BLOCK_STATE,
  ENTITY,
  ENTITY_BOUNDS,
  EFFECT,
  SHOULDER_ENTITIES,
  ITEM_MODEL,
  ITEM_MODEL_RESOURCE,
  WORLD,
  SCREEN,
  WINDOW,
  CURSOR,
  PRESENTATION,
  SKIN_TEXTURE,
  CAPE_TEXTURE,
  PROFILE,
  STATE_BUNDLE,
  GUI_BOUNDS,
  GUI_WIDGET,
  GUI_SLOT,
  GUI_TARGET,
  CAPABILITY,
  LIMITS,
  GRANTED_ORIGIN,
  COOPERATION,
  CAPTURE_CROP,
  CAPTURE_IMAGE,
  CAPTURE_WINDOW,
  CAPTURE_SCREEN,
  CAPTURE_COMPARISON,
  CAPTURE_STABLE,
  CAPTURE_RATIO,
  EVENT,
  COMPANION_STATE,
  WAIT_AREA,
  WAIT_ROTATION,
  WAIT_WIDGET,
  WAIT_TARGET_BLOCK,
  WAIT_BLOCK_STATE,
  WAIT_DAY_TIME,
  WAIT_ITEM_SLOT,
  WAIT_ITEM_COUNT,
  WAIT_ENTITY,
  WAIT_CHAT_MESSAGE,
  WAIT_PLAYER_EFFECT,
  WAIT_PLAYER_SHOULDER,
  WAIT_SETTLE,
  WAIT_LAYOUT,
  WAIT_CONDITION,
  ASSERT_OUTCOME,
  ASSERTION_FAILURE,
  RATE_LIMIT_FAILURE,
  RECORDING_STATUS,
  RENDER_PROFILE,
  RENDER_SETTINGS,
  RENDER_SETTING_REFUSAL,
  RECIPE_VIEWER_STATE,
  RESOURCE_PACK,
  SAVED_WORLD,
  DIAGNOSTICS_SNAPSHOT,
  DIAGNOSTICS_REQUESTS,
  DIAGNOSTICS_EXECUTOR,
  DIAGNOSTICS_ACTIONS,
  DIAGNOSTICS_EVENTS,
  DIAGNOSTICS_SESSIONS;

  private final String wireName = WireNamed.camelCaseOf(this.name());

  @Override
  public String wireName() {
    return this.wireName;
  }
}
