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
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.StartupControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientChannel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.BrowserAccessNotice;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.PerformanceLimit;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.SoundLimit;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.StartupWindow;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ServerIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionPaths;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionShutdownReason;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtensions;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.RuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.NettyRuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionDiscoveryFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionShutdownFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceFileReader;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.nio.file.Path;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientRuntimeToolkitManager {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final ControlOverlayState controlOverlayState = new ControlOverlayState();

  private static SessionDiscoveryFile discoveryFile;
  private static SessionShutdownFile shutdownFile;
  private static Thread shutdownHook;
  private static volatile SessionShutdownReason shutdownReason = SessionShutdownReason.GAME_STOP;

  private static volatile RuntimeTransport transport;
  private static volatile ToolkitServices services;
  private static volatile boolean pauseOnLostFocusDisabled;
  private static volatile MouseGrabPolicy mouseGrabPolicy = MouseGrabPolicy.VANILLA;
  private static volatile StartupWindow startupWindow = StartupWindow.NONE;
  private static volatile SoundLimit soundLimit = SoundLimit.NONE;
  private static volatile PerformanceLimit performanceLimit = PerformanceLimit.NONE;
  private static volatile boolean skipFirstLaunchHints;
  private static volatile boolean confirmExperimentalWorldWarning;
  private static volatile boolean showPointer;
  private static volatile boolean showAutosaveIndicator = true;
  private static volatile boolean showMinimizedWindowOnAttach;
  private static volatile boolean sessionAnnounced;

  private ClientRuntimeToolkitManager() {}

  public static synchronized boolean start(PlatformBindings platform) {
    if (transport != null) {
      log.warn("Runtime interface is already running, ignoring the additional start request.");
      return false;
    }

    ToolkitConfig config = StartupControlAccess.pin(ToolkitConfigLoader.INSTANCE.load());
    if (!config.enabled()) {
      log.info("Runtime interface is disabled by configuration.");
      return false;
    }

    shutdownReason = SessionShutdownReason.GAME_STOP;
    mouseGrabPolicy = config.mouseGrabPolicy();
    log.info(
        "Runtime profile {} runs with control access {}, mouse grab policy {} and pause on lost"
            + " focus disabled: {}.",
        config.runtimeProfile().wireName(),
        config.controlAccess().wireName(),
        mouseGrabPolicy.wireName(),
        config.disablePauseOnLostFocus());

    pauseOnLostFocusDisabled = config.disablePauseOnLostFocus();
    startupWindow = StartupWindow.of(config);
    soundLimit = SoundLimit.of(config);
    performanceLimit = PerformanceLimit.of(config);
    skipFirstLaunchHints = config.skipFirstLaunchHints();
    confirmExperimentalWorldWarning = config.confirmExperimentalWorldWarning();
    showPointer = config.showPointer();
    showAutosaveIndicator = config.showAutosaveIndicator();
    showMinimizedWindowOnAttach = config.moveWindowToOtherDesktop();
    controlOverlayState.start(
        config.runtimeProfile(), config.controlOverlay(), config.controlAccess());

    ToolkitServices startedServices =
        ToolkitServices.create(
            config,
            platform.withClientShutdown(recordingQuit(platform.clientShutdown())),
            ToolkitExtensions.INSTANCE.freeze());
    SessionSecretService sessionSecretService = startedServices.sessionSecretService();
    services = startedServices;

    Path toolkitDirectory = ConfigLoader.configDirectory();
    SessionPaths sessionPaths =
        new SessionPaths(
            Constants.GAME_DIR,
            toolkitDirectory,
            toolkitDirectory.resolve(EvidenceWriter.DIRECTORY_NAME));
    RuntimeTransport startedTransport =
        new NettyRuntimeTransport(
            config,
            new AuthenticationHandler(sessionSecretService),
            startedServices.commandDispatcher(),
            startedServices.statusService(),
            startedServices.contractCatalog(),
            startedServices.originGrantService(),
            evidenceFileReader(config, sessionPaths),
            startedServices.metrics(),
            ClientRuntimeToolkitManager::connectionMode,
            ClientRuntimeToolkitManager::sessionClosed);
    try {
      startedTransport.start();
    } catch (RuntimeException e) {
      log.error(
          "Unable to start the runtime interface on port {}, another client or program may hold"
              + " it. Set port=0 in {} to let the client pick a free port it announces in"
              + " session.json. The game keeps running without the toolkit.",
          config.port(),
          toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
          e);
      services = null;
      startedServices.stop();
      return false;
    }

    transport = startedTransport;
    shutdownFile = new SessionShutdownFile(toolkitDirectory);
    shutdownFile.clear();
    SessionDiscoveryFile startedDiscoveryFile =
        new SessionDiscoveryFile(toolkitDirectory, sessionPaths);
    startedDiscoveryFile.removeIfStale();
    sessionAnnounced = false;
    sessionSecretService.onRotated(
        rotated -> {
          if (sessionAnnounced) {
            startedDiscoveryFile.write(startedTransport.boundPort(), rotated);
          }
        });
    startedServices
        .originGrantService()
        .onGrantEnded(grant -> startedTransport.sessions().closeGranted(grant.origin()));
    discoveryFile = startedDiscoveryFile;

    shutdownHook = new Thread(ClientRuntimeToolkitManager::stop, Constants.MOD_ID + "-shutdown");
    Runtime.getRuntime().addShutdownHook(shutdownHook);
    return true;
  }

  public static boolean awaitsSessionAnnouncement() {
    return transport != null && !sessionAnnounced;
  }

  public static synchronized void announceSession() {
    if (transport == null || sessionAnnounced) {
      return;
    }

    sessionAnnounced = true;
    discoveryFile.write(transport.boundPort(), services.sessionSecretService().current());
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

  public static boolean isRunning() {
    return transport != null;
  }

  public static boolean hasAttachedSession() {
    RuntimeTransport currentTransport = transport;
    return currentTransport != null && currentTransport.sessions().size() > 0;
  }

  public static MouseGrabPolicy mouseGrabPolicy() {
    return mouseGrabPolicy;
  }

  public static StartupWindow startupWindow() {
    return startupWindow;
  }

  public static SoundLimit soundLimit() {
    return soundLimit;
  }

  public static PerformanceLimit performanceLimit() {
    return performanceLimit;
  }

  public static boolean skipFirstLaunchHints() {
    return skipFirstLaunchHints;
  }

  public static boolean confirmExperimentalWorldWarning() {
    return confirmExperimentalWorldWarning;
  }

  public static boolean showPointer() {
    return showPointer;
  }

  public static boolean showAutosaveIndicator() {
    return showAutosaveIndicator;
  }

  public static boolean showMinimizedWindowOnAttach() {
    return showMinimizedWindowOnAttach;
  }

  public static PointerFrame pointerFrame() {
    ToolkitServices runningServices = services;
    if (runningServices == null) {
      return PointerFrame.NONE;
    }

    return runningServices.pointerFrame();
  }

  public static ControlOverlayFrame controlOverlayFrame(
      boolean toolkitDrivesClient, boolean toolkitHoldsMouse) {
    ToolkitServices runningServices = services;
    if (runningServices != null) {
      controlOverlayState.showSessionLabel(runningServices.sessionLabelService().latest());
    }

    return controlOverlayState.frame(
        toolkitDrivesClient,
        toolkitHoldsMouse,
        runningServices == null
            ? BrowserAccessNotice.NONE
            : runningServices.originGrantService().notice(),
        System.currentTimeMillis());
  }

  public static void tick(RuntimeSnapshot snapshot, ProfileSource profileSource) {
    ifRunning(runningServices -> runningServices.tick(snapshot, profileSource));
  }

  public static void drainClientTick() {
    ifRunning(ToolkitServices::drainClientTick);
  }

  public static void renderFrameStarting(float partialTick) {
    ifRunning(runningServices -> runningServices.renderFrameStarting(partialTick));
  }

  public static void renderFrameEnded() {
    ifRunning(ToolkitServices::renderFrameEnded);
  }

  public static void drainRenderFrame() {
    ifRunning(ToolkitServices::drainRenderFrame);
  }

  public static void chatMessageReceived(String text, boolean overlay) {
    ifRunning(runningServices -> runningServices.chatMessageReceived(text, overlay));
  }

  public static synchronized void stop() {
    mouseGrabPolicy = MouseGrabPolicy.VANILLA;
    startupWindow = StartupWindow.NONE;
    soundLimit = SoundLimit.NONE;
    performanceLimit = PerformanceLimit.NONE;
    skipFirstLaunchHints = false;
    confirmExperimentalWorldWarning = false;
    controlOverlayState.stop();
    if (transport == null) {
      return;
    }

    transport.stop();
    transport = null;
    pauseOnLostFocusDisabled = false;
    sessionAnnounced = false;
    discoveryFile.delete();
    discoveryFile = null;

    ToolkitServices stoppedServices = services;
    services = null;
    stoppedServices.stop();
    shutdownFile.write(shutdownReason);
    shutdownFile = null;
    removeShutdownHook();
  }

  public static synchronized boolean disconnectByPlayer() {
    if (transport == null) {
      return false;
    }

    log.warn(
        "The player disconnected {}, it accepts no connection until Minecraft restarts.",
        Constants.MOD_NAME);
    shutdownReason = SessionShutdownReason.PLAYER_DISCONNECT;
    stop();
    return true;
  }

  public static void sessionClosed(String sessionId) {
    RuntimeTransport currentTransport = transport;
    int remainingSessions = currentTransport == null ? 0 : currentTransport.sessions().size();
    ifRunning(runningServices -> runningServices.sessionClosed(sessionId, remainingSessions));
  }

  public static void coopJoined(CoopClientChannel channel) {
    ifRunning(runningServices -> runningServices.coopClientSession().connected(channel));
  }

  public static void coopLeft() {
    ifRunning(runningServices -> runningServices.coopClientSession().disconnected());
  }

  public static void coopReceived(byte[] payload) {
    ifRunning(runningServices -> runningServices.coopClientSession().receive(payload));
  }

  public static void serverObserved(ServerIdentity server) {
    ifRunning(runningServices -> runningServices.multiplayerConsent().serverObserved(server));
  }

  public static ConnectionMode connectionMode() {
    ToolkitServices currentServices = services;
    if (currentServices == null) {
      return ConnectionMode.MENU;
    }

    return currentServices.connectionMode();
  }

  private static void ifRunning(Consumer<ToolkitServices> action) {
    ToolkitServices runningServices = services;
    if (runningServices != null) {
      action.accept(runningServices);
    }
  }

  private static EvidenceFileReader evidenceFileReader(
      ToolkitConfig config, SessionPaths sessionPaths) {
    if (!config.evidenceEnabled()) {
      return null;
    }

    return new EvidenceFileReader(sessionPaths.evidenceDirectory(), config.maxBinaryFrameBytes());
  }

  private static ClientShutdown recordingQuit(ClientShutdown clientShutdown) {
    if (clientShutdown == null) {
      return null;
    }

    return () -> {
      shutdownReason = SessionShutdownReason.CLIENT_QUIT;
      clientShutdown.stop();
    };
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
