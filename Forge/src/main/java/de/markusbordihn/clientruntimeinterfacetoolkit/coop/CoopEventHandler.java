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
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CoopEventHandler {

  private static final ResourceLocation CHANNEL_NAME =
      new ResourceLocation(Constants.MOD_ID, CoopProtocol.CHANNEL_PATH);

  private static final SimpleChannel CHANNEL =
      NetworkRegistry.ChannelBuilder.named(CHANNEL_NAME)
          .networkProtocolVersion(() -> CoopProtocol.NETWORK_VERSION)
          .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(CoopProtocol.NETWORK_VERSION))
          .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(CoopProtocol.NETWORK_VERSION))
          .simpleChannel();

  private CoopEventHandler() {}

  public static void registerServerEvents() {
    CHANNEL
        .messageBuilder(CoopPayloadMessage.class, 0)
        .decoder(CoopPayloadMessage::decode)
        .encoder(CoopPayloadMessage::encode)
        .consumerMainThread(CoopEventHandler::handle)
        .add();

    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onServerStarted);
    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onServerStopping);
    MinecraftForge.EVENT_BUS.addListener(CoopEventHandler::onPlayerLoggedOut);
  }

  public static void sendToServer(byte[] payload) {
    CHANNEL.sendToServer(new CoopPayloadMessage(payload));
  }

  private static void handle(
      CoopPayloadMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
    NetworkEvent.Context context = contextSupplier.get();
    ServerPlayer sender = context.getSender();
    if (sender == null) {
      ClientRuntimeToolkitManager.coopReceived(message.payload());
      return;
    }

    CoopServerEvents.receive(
        sender.getUUID(), sender.getGameProfile().getName(), message.payload());
  }

  private static void onServerStarted(ServerStartedEvent event) {
    MinecraftServer server = event.getServer();
    CoopServerEvents.serverStarted(server, channelOf(server));
  }

  private static void onServerStopping(ServerStoppingEvent event) {
    CoopServerEvents.serverStopping();
  }

  private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
    CoopServerEvents.playerLeft(event.getEntity().getUUID());
  }

  private static CoopServerChannel channelOf(MinecraftServer server) {
    return (player, payload) -> {
      ServerPlayer receiver = server.getPlayerList().getPlayer(player);
      if (receiver == null) {
        return;
      }

      CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver), new CoopPayloadMessage(payload));
    };
  }
}
