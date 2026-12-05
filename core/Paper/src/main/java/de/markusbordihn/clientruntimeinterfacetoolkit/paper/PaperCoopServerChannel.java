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

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

// Player.sendPluginMessage drops a message on a channel the client has not registered yet.
public final class PaperCoopServerChannel implements CoopServerChannel {

  private static final int MAXIMUM_PENDING_PAYLOADS = 8;

  private final Plugin plugin;
  private final Map<UUID, List<byte[]>> pendingPayloads = new HashMap<>();

  public PaperCoopServerChannel(Plugin plugin) {
    this.plugin = plugin;
  }

  @Override
  public void sendToPlayer(UUID playerId, byte[] payload) {
    Player player = this.plugin.getServer().getPlayer(playerId);
    if (player == null) {
      return;
    }

    byte[] framedPayload = CoopPayloadFraming.frame(payload);
    if (player.getListeningPluginChannels().contains(ClientRuntimeInterfaceToolkitPlugin.CHANNEL)) {
      this.send(player, framedPayload);
      return;
    }

    List<byte[]> pending = this.pendingPayloads.computeIfAbsent(playerId, id -> new ArrayList<>());
    if (pending.size() < MAXIMUM_PENDING_PAYLOADS) {
      pending.add(framedPayload);
    }
  }

  public void channelRegistered(Player player) {
    List<byte[]> pending = this.pendingPayloads.remove(player.getUniqueId());
    if (pending == null) {
      return;
    }

    for (byte[] framedPayload : pending) {
      this.send(player, framedPayload);
    }
  }

  public void playerLeft(UUID playerId) {
    this.pendingPayloads.remove(playerId);
  }

  private void send(Player player, byte[] framedPayload) {
    player.sendPluginMessage(
        this.plugin, ClientRuntimeInterfaceToolkitPlugin.CHANNEL, framedPayload);
  }
}
