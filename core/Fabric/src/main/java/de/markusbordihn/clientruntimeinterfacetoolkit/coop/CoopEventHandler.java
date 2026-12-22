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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public final class CoopEventHandler {

  private CoopEventHandler() {}

  public static void registerServerEvents() {
    CoopPayload.register();
    ServerLifecycleEvents.SERVER_STARTED.register(
        server ->
            CoopServerEvents.serverStarted(
                server, channelOf(server), CoopEventHandler::allowsBlockBreak));
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> CoopServerEvents.serverStopping());
    ServerPlayConnectionEvents.DISCONNECT.register(
        (listener, server) -> CoopServerEvents.playerLeft(listener.getPlayer().getUUID()));
    ServerPlayNetworking.registerGlobalReceiver(CoopPayload.TYPE, CoopEventHandler::receive);
  }

  private static void receive(CoopPayload message, ServerPlayNetworking.Context context) {
    ServerPlayer player = context.player();
    CoopServerEvents.receive(
        player.getUUID(), player.getGameProfile().getName(), message.payload());
  }

  private static boolean allowsBlockBreak(
      ServerLevel level, ServerPlayer player, BlockPos position, BlockState state) {
    return PlayerBlockBreakEvents.BEFORE
        .invoker()
        .beforeBlockBreak(level, player, position, state, level.getBlockEntity(position));
  }

  private static CoopServerChannel channelOf(MinecraftServer server) {
    return (player, payload) -> {
      ServerPlayer receiver = server.getPlayerList().getPlayer(player);
      if (receiver == null) {
        return;
      }

      ServerPlayNetworking.send(receiver, new CoopPayload(payload));
    };
  }
}
