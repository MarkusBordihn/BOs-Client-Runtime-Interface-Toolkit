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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.config;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record CooperationConfig(
    boolean enabled,
    List<UUID> allowedPlayers,
    List<String> allowedPlayerNames,
    boolean worldSetup,
    boolean allowOfflineMode) {

  public static final CooperationConfig DEFAULT =
      new CooperationConfig(false, List.of(), List.of(), false, false);

  public CooperationConfig {
    Objects.requireNonNull(allowedPlayers, "allowedPlayers");
    Objects.requireNonNull(allowedPlayerNames, "allowedPlayerNames");
    allowedPlayers = List.copyOf(allowedPlayers);
    allowedPlayerNames = List.copyOf(allowedPlayerNames);
  }

  public boolean listsAnyPlayer() {
    return !this.allowedPlayers.isEmpty() || !this.allowedPlayerNames.isEmpty();
  }

  public int listedPlayerCount() {
    return this.allowedPlayers.size() + this.allowedPlayerNames.size();
  }

  public boolean allows(UUID player, String playerName) {
    return this.enabled && (this.allowedPlayers.contains(player) || this.namesPlayer(playerName));
  }

  private boolean namesPlayer(String playerName) {
    return this.allowedPlayerNames.stream()
        .anyMatch(allowedName -> allowedName.equalsIgnoreCase(playerName));
  }
}
