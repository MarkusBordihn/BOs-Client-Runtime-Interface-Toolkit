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

import java.util.List;
import java.util.Objects;

public record CoopScoreboardTeamRequest(
    ScoreboardTeamAction action,
    String name,
    List<String> members,
    String displayName,
    TeamColor color,
    String prefix,
    String suffix,
    Boolean friendlyFire,
    TeamVisibility nameTagVisibility)
    implements CoopRequest {

  public static final int MAX_MEMBERS = 16;

  public CoopScoreboardTeamRequest {
    Objects.requireNonNull(action, "action");
    members = List.copyOf(members);
  }

  public boolean setsOptions() {
    return this.displayName != null
        || this.color != null
        || this.prefix != null
        || this.suffix != null
        || this.friendlyFire != null
        || this.nameTagVisibility != null;
  }

  @Override
  public CoopRequestType type() {
    return CoopRequestType.SCOREBOARD_TEAM;
  }
}
