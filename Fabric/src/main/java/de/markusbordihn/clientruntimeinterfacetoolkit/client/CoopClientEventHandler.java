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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientChannel;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CoopClientEventHandler {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final ResourceLocation CHANNEL =
      new ResourceLocation(Constants.MOD_ID, CoopProtocol.CHANNEL_PATH);

  private static final CoopClientChannel CLIENT_CHANNEL =
      payload -> {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeByteArray(payload);
        ClientPlayNetworking.send(CHANNEL, buffer);
      };

  private CoopClientEventHandler() {}

  public static void registerClientEvents() {
    ClientPlayConnectionEvents.JOIN.register(
        (listener, sender, client) -> ClientRuntimeToolkitManager.coopJoined(CLIENT_CHANNEL));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (listener, client) -> ClientRuntimeToolkitManager.coopLeft());
    ClientPlayNetworking.registerGlobalReceiver(
        CHANNEL,
        (client, listener, buffer, responseSender) -> {
          byte[] payload;
          try {
            payload = buffer.readByteArray(CoopProtocol.MAX_PAYLOAD_BYTES);
          } catch (RuntimeException e) {
            log.warn("Cooperation: the server sent an unreadable payload: {}", e.getMessage());
            return;
          }

          client.execute(() -> ClientRuntimeToolkitManager.coopReceived(payload));
        });
  }
}
