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
import de.markusbordihn.clientruntimeinterfacetoolkit.config.StartupControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.BrowserAccessNotice;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.RuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.NettyRuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionDiscoveryFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientRuntimeToolkitManager {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final ControlOverlayState controlOverlayState = new ControlOverlayState();

  private static SessionDiscoveryFile discoveryFile;
  private static Thread shutdownHook;

  private static volatile RuntimeTransport transport;
  private static volatile ToolkitServices services;
  private static volatile boolean pauseOnLostFocusDisabled;
  private static volatile MouseGrabPolicy mouseGrabPolicy = MouseGrabPolicy.VANILLA;

  private ClientRuntimeToolkitManager() {}

  public static synchronized boolean start(
      FrameSource frameSource,
      ScreenInspector screenInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory,
      GameCommandSender gameCommandSender) {
    if (transport != null) {
      log.warn("Runtime interface is already running, ignoring the additional start request.");
      return false;
    }

    ToolkitConfig config = StartupControlAccess.pin(ToolkitConfigLoader.INSTANCE.load());
    if (!config.enabled()) {
      log.info("Runtime interface is disabled by configuration.");
      return false;
    }

    mouseGrabPolicy = config.mouseGrabPolicy();
    log.info(
        "Runtime profile {} runs with control access {}, mouse grab policy {} and pause on lost"
            + " focus disabled: {}.",
        config.runtimeProfile().wireName(),
        config.controlAccess().wireName(),
        mouseGrabPolicy.wireName(),
        config.disablePauseOnLostFocus());

    pauseOnLostFocusDisabled = config.disablePauseOnLostFocus();
    controlOverlayState.start(
        config.runtimeProfile(), config.controlOverlay(), config.controlAccess());

    ToolkitServices startedServices =
        ToolkitServices.create(
            config, frameSource, screenInspector, inputGatewayFactory, gameCommandSender);
    SessionSecretService sessionSecretService = startedServices.sessionSecretService();
    services = startedServices;

    RuntimeTransport startedTransport =
        new NettyRuntimeTransport(
            config,
            new AuthenticationHandler(sessionSecretService),
            startedServices.commandDispatcher(),
            startedServices.statusHandler(),
            startedServices.contractCatalog(),
            startedServices.originGrantService(),
            startedServices.metrics(),
            ClientRuntimeToolkitManager::connectionMode,
            ClientRuntimeToolkitManager::sessionClosed);
    try {
      startedTransport.start();
    } catch (RuntimeException e) {
      log.error("Unable to start the runtime interface on port {}.", config.port(), e);
      services = null;
      startedServices.stop();
      return false;
    }

    transport = startedTransport;
    SessionDiscoveryFile startedDiscoveryFile =
        new SessionDiscoveryFile(ConfigLoader.configDirectory());
    startedDiscoveryFile.removeIfStale();
    startedDiscoveryFile.write(startedTransport.boundPort(), sessionSecretService.current());
    sessionSecretService.onRotated(
        rotated -> startedDiscoveryFile.write(startedTransport.boundPort(), rotated));
    startedServices
        .originGrantService()
        .onGrantEnded(grant -> startedTransport.sessions().closeGranted(grant.origin()));
    discoveryFile = startedDiscoveryFile;

    shutdownHook = new Thread(ClientRuntimeToolkitManager::stop, Constants.MOD_ID + "-shutdown");
    Runtime.getRuntime().addShutdownHook(shutdownHook);
    return true;
  }

  public static CaptureDemand captureDemand() {
    RuntimeTransport currentTransport = transport;
    ToolkitServices currentServices = services;
    if (currentTransport == null || currentServices == null) {
      return CaptureDemand.NONE;
    }

    return currentServices.captureDemand(currentTransport.sessions().size());
  }

  public static boolean shouldSuppressPauseOnLostFocus() {
    return pauseOnLostFocusDisabled && hasAttachedSession();
  }

  public static boolean hasAttachedSession() {
    RuntimeTransport currentTransport = transport;
    return currentTransport != null && currentTransport.sessions().size() > 0;
  }

  public static MouseGrabPolicy mouseGrabPolicy() {
    return mouseGrabPolicy;
  }

  public static ControlOverlayFrame controlOverlayFrame(
      boolean toolkitDrivesClient, boolean toolkitHoldsMouse) {
    ToolkitServices runningServices = services;
    return controlOverlayState.frame(
        toolkitDrivesClient,
        toolkitHoldsMouse,
        runningServices == null
            ? BrowserAccessNotice.NONE
            : runningServices.originGrantService().notice(),
        System.currentTimeMillis());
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
    mouseGrabPolicy = MouseGrabPolicy.VANILLA;
    controlOverlayState.stop();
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

  public static void sessionClosed(String sessionId) {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return;
    }

    currentServices.sessionClosed(sessionId);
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
