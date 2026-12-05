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
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class CoopPlayerListener implements Listener, PluginMessageListener {

  private final CoopServerCoordinator coordinator;
  private final PaperCoopServerChannel channel;
  private final Logger log;

  public CoopPlayerListener(
      CoopServerCoordinator coordinator, PaperCoopServerChannel channel, Logger log) {
    this.coordinator = coordinator;
    this.channel = channel;
    this.log = log;
  }

  @Override
  public void onPluginMessageReceived(String channelName, Player player, byte[] message) {
    if (!ClientRuntimeInterfaceToolkitPlugin.CHANNEL.equals(channelName)) {
      return;
    }

    byte[] payload;
    try {
      payload = CoopPayloadFraming.unframe(message);
    } catch (IllegalArgumentException e) {
      this.log.warning(
          "Refused a cooperation message of " + player.getName() + ": " + e.getMessage());
      return;
    }

    this.coordinator.receive(player.getUniqueId(), player.getName(), payload);
  }

  @EventHandler
  public void onPlayerRegisterChannel(PlayerRegisterChannelEvent event) {
    if (ClientRuntimeInterfaceToolkitPlugin.CHANNEL.equals(event.getChannel())) {
      this.channel.channelRegistered(event.getPlayer());
    }
  }

  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    UUID playerId = event.getPlayer().getUniqueId();
    this.coordinator.playerLeft(playerId);
    this.channel.playerLeft(playerId);
  }
}
