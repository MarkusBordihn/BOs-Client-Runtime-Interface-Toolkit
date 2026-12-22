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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum ActionParam implements WireNamed {
  KEY,
  BINDING,
  ACTION,
  MODIFIERS,
  HOLD_TICKS,
  TEXT,
  MODE,
  X,
  Y,
  DELTA_X("dx"),
  DELTA_Y("dy"),
  BUTTON,
  DELTA,
  YAW,
  PITCH,
  FORWARD,
  STRAFE,
  JUMP,
  SNEAK,
  SPRINT,
  TICKS,
  SLOT,
  ID,
  TRANSLATION_KEY,
  ROLE,
  TARGET,
  INDEX,
  LOOK_AT,
  LOOK_AT_POINT,
  FACE,
  WAIT_TICKS,
  ON_SCREEN,
  EXPECT_SCREEN,
  CLEAR,
  SUBMIT,
  DURATION_TICKS,
  EASING,
  PATH,
  FROM,
  TO,
  ENTITY,
  SMOOTHING_TICKS,
  STOP,
  POINTS,
  RADIUS,
  TIMEOUT_TICKS;

  private final String wireName;

  ActionParam() {
    this.wireName = WireNamed.camelCaseOf(this.name());
  }

  ActionParam(String wireName) {
    this.wireName = wireName;
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  @Override
  public String toString() {
    return this.wireName;
  }
}
