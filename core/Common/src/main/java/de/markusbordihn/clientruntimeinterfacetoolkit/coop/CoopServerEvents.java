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
import de.markusbordihn.clientruntimeinterfacetoolkit.config.CooperationConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CoopServerEvents {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static volatile CoopServerCoordinator coordinator;

  private CoopServerEvents() {}

  public static void serverStarted(
      MinecraftServer server,
      CoopServerChannel channel,
      BlockBreakPermission blockBreakPermission) {
    CooperationConfig config = CooperationConfigLoader.INSTANCE.load();
    coordinator =
        new CoopServerCoordinator(
            config, new MinecraftCoopServerBridge(server, blockBreakPermission), channel);
    log.info(
        "Cooperation: {}={}, world setup {}, {} allowed player(s).",
        CooperationConfigKey.COOPERATION_ENABLED,
        config.enabled(),
        config.worldSetup(),
        config.listedPlayerCount());
  }

  public static void serverStopping() {
    CoopServerCoordinator activeCoordinator = coordinator;
    coordinator = null;
    if (activeCoordinator != null) {
      activeCoordinator.revokeAll("The server is stopping.");
    }
  }

  public static void playerLeft(UUID player) {
    CoopServerCoordinator activeCoordinator = coordinator;
    if (activeCoordinator != null) {
      activeCoordinator.playerLeft(player);
    }
  }

  public static void receive(UUID player, String playerName, byte[] payload) {
    CoopServerCoordinator activeCoordinator = coordinator;
    if (activeCoordinator == null) {
      return;
    }

    activeCoordinator.receive(player, playerName, payload);
  }
}
