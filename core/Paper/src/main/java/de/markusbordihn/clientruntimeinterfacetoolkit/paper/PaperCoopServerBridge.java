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

package de.markusbordihn.clientruntimeinterfacetoolkit.paper;

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;

public final class PaperCoopServerBridge implements CoopServerBridge {

  private final Server server;

  public PaperCoopServerBridge(Server server) {
    this.server = server;
  }

  private static ServerPlayerSnapshot snapshotOf(Player player) {
    Location location = player.getLocation();
    return new ServerPlayerSnapshot(
        player.getWorld().getKey().toString(),
        location.getX(),
        location.getY(),
        location.getZ(),
        location.getYaw(),
        location.getPitch(),
        player.isOnGround(),
        (float) player.getHealth(),
        player.getFoodLevel(),
        player.getLevel(),
        player.getGameMode().name().toLowerCase(Locale.ROOT),
        player.getWorld().getGameTime());
  }

  @Override
  public boolean onlineMode() {
    return this.server.getOnlineMode();
  }

  @Override
  public boolean isHost(UUID player) {
    return false;
  }

  @Override
  public CoopResponse apply(UUID playerId, CoopRequest request) {
    if (!(request instanceof CoopPlayerStateRequest)) {
      return new CoopRefusal(
          ApiErrorCode.CAPABILITY_UNAVAILABLE.name(),
          "The Paper plugin does not run " + request.type() + " requests.");
    }

    Player player = this.server.getPlayer(playerId);
    if (player == null) {
      return new CoopRefusal(
          ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), "The player is no longer on the server.");
    }

    return snapshotOf(player);
  }
}
