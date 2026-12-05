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

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import java.util.List;
import java.util.Locale;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

public final class CooperationCommand implements TabExecutor {

  private static final String REVOKE = "revoke";

  private final Server server;
  private final CoopServerCoordinator coordinator;

  public CooperationCommand(Server server, CoopServerCoordinator coordinator) {
    this.server = server;
    this.coordinator = coordinator;
  }

  @Override
  public boolean onCommand(
      CommandSender sender, Command command, String label, String[] arguments) {
    if (arguments.length != 2 || !REVOKE.equalsIgnoreCase(arguments[0])) {
      return false;
    }

    Player player = this.server.getPlayerExact(arguments[1]);
    if (player == null || !this.coordinator.hasGrant(player.getUniqueId())) {
      sender.sendMessage(arguments[1] + " holds no cooperation grant.");
      return true;
    }

    this.coordinator.revoke(player.getUniqueId(), "revoked by " + sender.getName());
    sender.sendMessage("Revoked the cooperation grant of " + player.getName() + ".");
    return true;
  }

  @Override
  public List<String> onTabComplete(
      CommandSender sender, Command command, String label, String[] arguments) {
    if (arguments.length == 1 && REVOKE.startsWith(arguments[0].toLowerCase(Locale.ROOT))) {
      return List.of(REVOKE);
    }
    if (arguments.length != 2 || !REVOKE.equalsIgnoreCase(arguments[0])) {
      return List.of();
    }

    String typedPrefix = arguments[1].toLowerCase(Locale.ROOT);
    return this.server.getOnlinePlayers().stream()
        .filter(player -> this.coordinator.hasGrant(player.getUniqueId()))
        .map(Player::getName)
        .filter(playerName -> playerName.toLowerCase(Locale.ROOT).startsWith(typedPrefix))
        .toList();
  }
}
