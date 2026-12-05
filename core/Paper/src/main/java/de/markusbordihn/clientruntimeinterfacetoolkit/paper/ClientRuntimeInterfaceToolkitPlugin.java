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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import java.util.Objects;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;

public final class ClientRuntimeInterfaceToolkitPlugin extends JavaPlugin {

  public static final String CHANNEL = Constants.MOD_ID_PREFIX + CoopProtocol.CHANNEL_PATH;

  private static final String COMMAND = Constants.MOD_ID;

  private CoopServerCoordinator coordinator;

  @Override
  public void onEnable() {
    this.saveDefaultConfig();
    CooperationConfig config = CooperationConfigReader.read(this.getConfig());
    PaperCoopServerChannel channel = new PaperCoopServerChannel(this);
    this.coordinator =
        new CoopServerCoordinator(config, new PaperCoopServerBridge(this.getServer()), channel);
    CoopPlayerListener listener =
        new CoopPlayerListener(this.coordinator, channel, this.getLogger());

    Messenger messenger = this.getServer().getMessenger();
    messenger.registerOutgoingPluginChannel(this, CHANNEL);
    messenger.registerIncomingPluginChannel(this, CHANNEL, listener);
    this.getServer().getPluginManager().registerEvents(listener, this);

    PluginCommand command = Objects.requireNonNull(this.getCommand(COMMAND), COMMAND);
    CooperationCommand executor = new CooperationCommand(this.getServer(), this.coordinator);
    command.setExecutor(executor);
    command.setTabCompleter(executor);

    this.logConfig(config);
  }

  @Override
  public void onDisable() {
    if (this.coordinator != null) {
      this.coordinator.revokeAll("the server plugin was disabled");
      this.coordinator = null;
    }
  }

  private void logConfig(CooperationConfig config) {
    if (!config.enabled()) {
      this.getLogger()
          .info(
              "Cooperation is off, every toolkit client is granted nothing. Set "
                  + CooperationConfigKey.COOPERATION_ENABLED
                  + " in config.yml to grant the listed players.");
      return;
    }

    this.getLogger()
        .info("Cooperation is on for " + config.listedPlayerCount() + " listed players.");
    if (!this.getServer().getOnlineMode() && config.allowOfflineMode()) {
      this.getLogger()
          .warning(
              "This server runs in offline mode and "
                  + CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE
                  + " is true, so anyone using a listed name is granted control.");
    }
  }
}
