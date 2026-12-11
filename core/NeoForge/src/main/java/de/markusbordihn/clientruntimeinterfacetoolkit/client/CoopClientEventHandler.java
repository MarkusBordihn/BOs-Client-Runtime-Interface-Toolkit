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

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientChannel;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

public final class CoopClientEventHandler {

  private static final CoopClientChannel CLIENT_CHANNEL = CoopClientEventHandler::sendToServer;

  private CoopClientEventHandler() {}

  // NeoForge drops the connection for a payload on a channel the server never registered.
  private static void sendToServer(byte[] payload) {
    ClientPacketListener connection = Minecraft.getInstance().getConnection();
    if (connection == null || !connection.hasChannel(CoopPayloadMessage.TYPE)) {
      return;
    }

    ClientPacketDistributor.sendToServer(new CoopPayloadMessage(payload));
  }

  public static void registerClientEvents() {
    NeoForge.EVENT_BUS.addListener(CoopClientEventHandler::onLoggingIn);
    NeoForge.EVENT_BUS.addListener(CoopClientEventHandler::onLoggingOut);
  }

  private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
    ClientRuntimeToolkitManager.coopJoined(CLIENT_CHANNEL);
  }

  private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
    // NeoForge posts LoggingOut on every disconnect, also when no world and player exist.
    if (event.getPlayer() == null) {
      return;
    }

    ClientRuntimeToolkitManager.coopLeft();
  }
}
