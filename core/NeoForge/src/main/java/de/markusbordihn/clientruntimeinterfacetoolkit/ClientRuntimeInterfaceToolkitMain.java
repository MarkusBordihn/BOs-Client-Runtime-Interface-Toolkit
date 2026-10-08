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

package de.markusbordihn.clientruntimeinterfacetoolkit;

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopEventHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gametest.ModGameTests;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.WorldPinEventHandler;
import net.minecraft.SharedConstants;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(Constants.MOD_ID)
public class ClientRuntimeInterfaceToolkitMain {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  public ClientRuntimeInterfaceToolkitMain(IEventBus modEventBus, ModContainer modContainer) {
    log.info("Initializing {} (NeoForge) ...", Constants.MOD_NAME);

    log.debug("{} Constants ...", Constants.LOG_REGISTER_PREFIX);
    Constants.GAME_DIR = FMLPaths.GAMEDIR.get();
    Constants.CONFIG_DIR = FMLPaths.CONFIGDIR.get();
    Constants.LOADER_NAME = "neoforge";
    Constants.MOD_VERSION = modContainer.getModInfo().getVersion().toString();
    Constants.MINECRAFT_VERSION = SharedConstants.getCurrentVersion().name();
    Constants.LOADED_MOD_IDS =
        ModList.get().getMods().stream().map(IModInfo::getModId).sorted().toList();

    log.debug("{} Cooperation Event Handler ...", Constants.LOG_REGISTER_PREFIX);
    CoopEventHandler.registerServerEvents(modEventBus);

    log.debug("{} World Pin Event Handler ...", Constants.LOG_REGISTER_PREFIX);
    WorldPinEventHandler.registerServerEvents();

    log.debug("{} Game Test Functions ...", Constants.LOG_REGISTER_PREFIX);
    ModGameTests.register(modEventBus);
  }
}
