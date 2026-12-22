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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.EventNetworkChannel;
import net.minecraftforge.network.PacketDistributor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Forge SimpleChannel prefixes a discriminator byte that Fabric, NeoForge and Paper never send.
public final class CoopEventHandler {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final Identifier CHANNEL_NAME =
      Identifier.fromNamespaceAndPath(Constants.MOD_ID, CoopProtocol.CHANNEL_PATH);

  // Forge rejects a peer without a non-optional channel, so a vanilla server could not be joined.
  private static final EventNetworkChannel CHANNEL =
      ChannelBuilder.named(CHANNEL_NAME)
          .networkProtocolVersion(CoopProtocol.VERSION)
          .optional()
          .eventNetworkChannel();

  private CoopEventHandler() {}

  public static void registerServerEvents() {
    CHANNEL.addListener(CoopEventHandler::onPayload);

    ServerStartedEvent.BUS.addListener(CoopEventHandler::onServerStarted);
    ServerStoppingEvent.BUS.addListener(CoopEventHandler::onServerStopping);
    PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(CoopEventHandler::onPlayerLoggedOut);
  }

  public static void sendToServer(byte[] payload) {
    CHANNEL.send(bufferOf(payload), PacketDistributor.SERVER.noArg());
  }

  private static FriendlyByteBuf bufferOf(byte[] payload) {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    new CoopPayloadMessage(payload).encode(buffer);
    return buffer;
  }

  private static void onPayload(CustomPayloadEvent event) {
    CustomPayloadEvent.Context context = event.getSource();
    ServerPlayer sender = context.getSender();
    context.setPacketHandled(true);
    String senderName = sender == null ? "the server" : sender.getGameProfile().name();
    byte[] payload;
    try {
      payload = CoopPayloadMessage.decode(event.getPayload()).payload();
    } catch (RuntimeException e) {
      log.warn("Cooperation: {} sent an unreadable payload: {}", senderName, e.getMessage());
      return;
    }

    if (sender == null) {
      context.enqueueWork(() -> ClientRuntimeToolkitManager.coopReceived(payload));
      return;
    }

    context.enqueueWork(() -> CoopServerEvents.receive(sender.getUUID(), senderName, payload));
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

  // Not ForgeHooks.onBlockBreakEvent, which resends the block; like it, only the result counts.
  private static boolean allowsBlockBreak(
      ServerLevel level, ServerPlayer player, BlockPos position, BlockState state) {
    BlockEvent.BreakEvent event =
        new BlockEvent.BreakEvent(level, position, state, player, Result.DEFAULT);
    return !BlockEvent.BreakEvent.BUS.fire(event).getResult().isDenied();
  }

  private static CoopServerChannel channelOf(MinecraftServer server) {
    return (player, payload) -> {
      ServerPlayer receiver = server.getPlayerList().getPlayer(player);
      if (receiver == null) {
        return;
      }

      CHANNEL.send(bufferOf(payload), PacketDistributor.PLAYER.with(receiver));
    };
  }
}
