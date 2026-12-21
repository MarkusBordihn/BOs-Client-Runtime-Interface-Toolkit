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

public enum CoopRequestType {
  TELEPORT(0),
  GIVE(1),
  TIME(2),
  PLAYER_STATE(3),
  FILL(4),
  SPAWN(5),
  REMOVE(6),
  STRUCTURE(7),
  STRUCTURE_SAVE(8),
  INVENTORY_CLEAR(9),
  GAME_RULES(10),
  GAME_MODE(11),
  DIFFICULTY(12),
  DATA(13),
  SCOREBOARD_OBJECTIVE(14),
  SCOREBOARD_DISPLAY(15),
  SCOREBOARD_SCORE(16),
  SCOREBOARD_TEAM(17),
  WEATHER(18),
  ENTITY_CLEAR(19),
  SCENE_RESET(20),
  COMMAND(21),
  BLOCK_BREAK_CHECK(22);

  private final int id;

  CoopRequestType(int id) {
    this.id = id;
  }

  public int id() {
    return this.id;
  }
}
