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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.coop;

public enum CoopResponseType {
  REFUSAL(0),
  ACKNOWLEDGEMENT(1),
  PLAYER_SNAPSHOT(2),
  ENTITY_ACKNOWLEDGEMENT(3),
  STRUCTURE_ACKNOWLEDGEMENT(4),
  GAME_RULES_ACKNOWLEDGEMENT(5),
  TIME_ACKNOWLEDGEMENT(6),
  DATA_ACKNOWLEDGEMENT(7),
  CHANGE_ACKNOWLEDGEMENT(8),
  SCORE_ACKNOWLEDGEMENT(9),
  WEATHER_ACKNOWLEDGEMENT(10),
  ENTITY_CLEAR_ACKNOWLEDGEMENT(11),
  SCENE_RESET_ACKNOWLEDGEMENT(12),
  BLOCK_BREAK_ANSWER(13);

  private final int id;

  CoopResponseType(int id) {
    this.id = id;
  }

  public int id() {
    return this.id;
  }
}
