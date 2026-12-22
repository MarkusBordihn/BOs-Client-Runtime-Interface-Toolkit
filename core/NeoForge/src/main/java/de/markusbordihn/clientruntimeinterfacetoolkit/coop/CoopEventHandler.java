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

import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class CoopEventHandler {

  private CoopEventHandler() {}

  public static void registerServerEvents(IEventBus modEventBus) {
    modEventBus.addListener(CoopEventHandler::onRegisterPayloadHandlers);

    NeoForge.EVENT_BUS.addListener(CoopEventHandler::onServerStarted);
    NeoForge.EVENT_BUS.addListener(CoopEventHandler::onServerStopping);
    NeoForge.EVENT_BUS.addListener(CoopEventHandler::onPlayerLoggedOut);
  }

  public static void sendToServer(byte[] payload) {
    PacketDistributor.sendToServer(new CoopPayloadMessage(payload));
  }

  private static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
    event
        .registrar(CoopProtocol.NETWORK_VERSION)
        .optional()
        .playBidirectional(
            CoopPayloadMessage.TYPE,
            CoopPayloadMessage.STREAM_CODEC,
            new DirectionalPayloadHandler<>(
                CoopEventHandler::handleOnClient, CoopEventHandler::handleOnServer));
  }

  private static void handleOnClient(CoopPayloadMessage message, IPayloadContext context) {
    ClientRuntimeToolkitManager.coopReceived(message.payload());
  }

  private static void handleOnServer(CoopPayloadMessage message, IPayloadContext context) {
    if (!(context.player() instanceof ServerPlayer sender)) {
      return;
    }

    CoopServerEvents.receive(
        sender.getUUID(), sender.getGameProfile().getName(), message.payload());
  }

  private static void onServerStarted(ServerStartedEvent event) {
    MinecraftServer server = event.getServer();
    CoopServerEvents.serverStarted(
        server, channelOf(server), CoopEventHandler::allowsBlockBreak);
  }

  private static void onServerStopping(ServerStoppingEvent event) {
    CoopServerEvents.serverStopping();
  }

  private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
    CoopServerEvents.playerLeft(event.getEntity().getUUID());
  }

  // Not CommonHooks.fireBlockBreak, which resends the block to the client.
  private static boolean allowsBlockBreak(
      ServerLevel level, ServerPlayer player, BlockPos position, BlockState state) {
    return !NeoForge.EVENT_BUS
        .post(new BlockEvent.BreakEvent(level, position, state, player))
        .isCanceled();
  }

  private static CoopServerChannel channelOf(MinecraftServer server) {
    return (player, payload) -> {
      ServerPlayer receiver = server.getPlayerList().getPlayer(player);
      if (receiver == null) {
        return;
      }

      PacketDistributor.sendToPlayer(receiver, new CoopPayloadMessage(payload));
    };
  }
}
