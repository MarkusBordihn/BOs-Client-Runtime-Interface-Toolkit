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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ServerIdentity;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;

public final class MinecraftServerIdentity {

  private static final String CIPHER_DECODER_HANDLER_NAME = "decrypt";

  private static Component lastMotd;
  private static String lastPlainMotd = "";

  private MinecraftServerIdentity() {}

  public static ServerIdentity current() {
    Minecraft minecraft = Minecraft.getInstance();
    ClientPacketListener connection = minecraft.getConnection();
    ServerData server = minecraft.getCurrentServer();
    if (minecraft.level == null
        || minecraft.hasSingleplayerServer()
        || connection == null
        || server == null) {
      return ServerIdentity.NONE;
    }

    return new ServerIdentity(
        plainMotdOf(server.motd),
        isLoopback(connection.getConnection().getRemoteAddress()),
        isEncrypted(connection.getConnection()),
        minecraft.getUser().getName());
  }

  private static String plainMotdOf(Component motd) {
    if (motd == null) {
      return "";
    }

    if (motd != lastMotd) {
      String stripped = ChatFormatting.stripFormatting(motd.getString());
      lastPlainMotd = stripped == null ? "" : stripped;
      lastMotd = motd;
    }

    return lastPlainMotd;
  }

  // Minecraft 26.2 removed Connection.isEncrypted, Connection.setEncryptionKey adds this handler.
  private static boolean isEncrypted(Connection connection) {
    return connection.channel != null
        && connection.channel.pipeline().get(CIPHER_DECODER_HANDLER_NAME) != null;
  }

  private static boolean isLoopback(SocketAddress remoteAddress) {
    if (!(remoteAddress instanceof InetSocketAddress socketAddress)) {
      return false;
    }

    InetAddress address = socketAddress.getAddress();
    return address != null && address.isLoopbackAddress();
  }
}
