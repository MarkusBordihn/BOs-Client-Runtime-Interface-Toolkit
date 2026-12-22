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
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.event.EventNetworkChannel;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Forge SimpleChannel prefixes a discriminator byte that Fabric, NeoForge and Paper never send.
public final class CoopEventHandler {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final ResourceLocation CHANNEL_NAME =
      new ResourceLocation(Constants.MOD_ID, CoopProtocol.CHANNEL_PATH);

  private static final int NO_LOGIN_INDEX = Integer.MIN_VALUE;

  private static final EventNetworkChannel CHANNEL =
      NetworkRegistry.ChannelBuilder.named(CHANNEL_NAME)
          .networkProtocolVersion(() -> CoopProtocol.NETWORK_VERSION)
          .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(CoopProtocol.NETWORK_VERSION))
          .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(CoopProtocol.NETWORK_VERSION))
          .eventNetworkChannel();

  private CoopEventHandler() {}

  public static void registerServerEvents() {
    CHANNEL.addListener(CoopEventHandler::onPayloadFromClient);
    CHANNEL.addListener(CoopEventHandler::onPayloadFromServer);

    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onServerStarted);
    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onServerStopping);
    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onPlayerLoggedOut);
  }

  public static void sendToServer(byte[] payload) {
    PacketDistributor.SERVER.noArg().send(packetOf(payload, NetworkDirection.PLAY_TO_SERVER));
  }

  private static Packet<?> packetOf(byte[] payload, NetworkDirection direction) {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    new CoopPayloadMessage(payload).encode(buffer);
    return direction.buildPacket(Pair.of(buffer, NO_LOGIN_INDEX), CHANNEL_NAME).getThis();
  }

  private static void onPayloadFromClient(NetworkEvent.ClientCustomPayloadEvent event) {
    NetworkEvent.Context context = event.getSource().get();
    ServerPlayer sender = context.getSender();
    context.setPacketHandled(true);
    if (sender == null) {
      return;
    }

    String playerName = sender.getGameProfile().getName();
    byte[] payload;
    try {
      payload = CoopPayloadMessage.decode(event.getPayload()).payload();
    } catch (RuntimeException e) {
      log.warn("Cooperation: {} sent an unreadable payload: {}", playerName, e.getMessage());
      return;
    }

    context.enqueueWork(() -> CoopServerEvents.receive(sender.getUUID(), playerName, payload));
  }

  private static void onPayloadFromServer(NetworkEvent.ServerCustomPayloadEvent event) {
    NetworkEvent.Context context = event.getSource().get();
    context.setPacketHandled(true);
    byte[] payload;
    try {
      payload = CoopPayloadMessage.decode(event.getPayload()).payload();
    } catch (RuntimeException e) {
      log.warn("Cooperation: the server sent an unreadable payload: {}", e.getMessage());
      return;
    }

    context.enqueueWork(() -> ClientRuntimeToolkitManager.coopReceived(payload));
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

  // Not ForgeHooks.onBlockBreakEvent, which first tells the client the block is gone.
  private static boolean allowsBlockBreak(
      ServerLevel level, ServerPlayer player, BlockPos position, BlockState state) {
    return !MinecraftForge.EVENT_BUS.post(
        new BlockEvent.BreakEvent(level, position, state, player));
  }

  private static CoopServerChannel channelOf(MinecraftServer server) {
    return (player, payload) -> {
      ServerPlayer receiver = server.getPlayerList().getPlayer(player);
      if (receiver == null) {
        return;
      }

      PacketDistributor.PLAYER
          .with(() -> receiver)
          .send(packetOf(payload, NetworkDirection.PLAY_TO_CLIENT));
    };
  }
}
