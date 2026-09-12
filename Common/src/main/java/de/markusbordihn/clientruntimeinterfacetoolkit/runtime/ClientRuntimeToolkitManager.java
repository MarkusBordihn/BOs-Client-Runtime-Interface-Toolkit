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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.RuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.NettyRuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionDiscoveryFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecret;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientRuntimeToolkitManager {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static SessionDiscoveryFile discoveryFile;
  private static Thread shutdownHook;

  private static volatile RuntimeTransport transport;
  private static volatile ToolkitServices services;
  private static volatile boolean pauseOnLostFocusDisabled;

  private ClientRuntimeToolkitManager() {}

  public static synchronized void start(FrameSource frameSource) {
    if (transport != null) {
      log.warn("Runtime interface is already running, ignoring the additional start request.");
      return;
    }

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();
    if (!config.enabled()) {
      log.info("Runtime interface is disabled by configuration.");
      return;
    }

    pauseOnLostFocusDisabled = config.disablePauseOnLostFocus();

    ToolkitServices startedServices = ToolkitServices.create(config, frameSource);
    SessionSecret sessionSecret = SessionSecret.generate();
    services = startedServices;

    RuntimeTransport startedTransport =
        new NettyRuntimeTransport(
            config,
            new AuthenticationHandler(sessionSecret),
            startedServices.commandDispatcher(),
            startedServices.statusHandler(),
            ClientRuntimeToolkitManager::connectionMode);
    try {
      startedTransport.start();
    } catch (RuntimeException e) {
      log.error("Unable to start the runtime interface on port {}.", config.port(), e);
      services = null;
      startedServices.stop();
      return;
    }

    transport = startedTransport;
    discoveryFile = new SessionDiscoveryFile(ConfigLoader.configDirectory());
    discoveryFile.write(startedTransport.boundPort(), sessionSecret);

    shutdownHook = new Thread(ClientRuntimeToolkitManager::stop, Constants.MOD_ID + "-shutdown");
    Runtime.getRuntime().addShutdownHook(shutdownHook);
  }

  public static boolean captureDue() {
    RuntimeTransport currentTransport = transport;
    ToolkitServices currentServices = services;
    if (currentTransport == null || currentServices == null) {
      return false;
    }

    return currentServices.captureDue(currentTransport.sessions().size());
  }

  public static boolean shouldSuppressPauseOnLostFocus() {
    RuntimeTransport currentTransport = transport;
    return pauseOnLostFocusDisabled
        && currentTransport != null
        && currentTransport.sessions().size() > 0;
  }

  public static void tick(RuntimeSnapshot snapshot, ProfileSource profileSource) {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return;
    }

    currentServices.tick(snapshot, profileSource);
  }

  public static void drainClientTick() {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return;
    }

    currentServices.drainClientTick();
  }

  public static void drainRenderFrame() {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return;
    }

    currentServices.drainRenderFrame();
  }

  public static synchronized void stop() {
    if (transport == null) {
      return;
    }

    transport.stop();
    transport = null;
    pauseOnLostFocusDisabled = false;
    discoveryFile.delete();
    discoveryFile = null;

    ToolkitServices stoppedServices = services;
    services = null;
    stoppedServices.stop();
    removeShutdownHook();
  }

  public static ConnectionMode connectionMode() {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return ConnectionMode.MENU;
    }

    return currentServices.connectionMode();
  }

  private static void removeShutdownHook() {
    if (shutdownHook == null || Thread.currentThread() == shutdownHook) {
      return;
    }

    try {
      Runtime.getRuntime().removeShutdownHook(shutdownHook);
      shutdownHook = null;
    } catch (IllegalStateException e) {
      log.debug("Shutdown is already in progress, keeping the shutdown hook.");
    }
  }
}
