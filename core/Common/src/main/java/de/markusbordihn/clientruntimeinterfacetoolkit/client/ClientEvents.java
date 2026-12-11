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
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ToolkitConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.PlatformBindings;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientEvents {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  // Under lag several ticks run before the next frame, and a capture drained there would read the
  // previous frame with the control overlay already drawn into it.
  private static final int STALLED_RENDER_TICKS = 20;

  private static int ticksWithoutRenderFrame = STALLED_RENDER_TICKS;

  private ClientEvents() {}

  // Mixins stay woven into vanilla while the toolkit is installed but idle, so every render hook
  // checks this first and leaves vanilla untouched until a session or scenario drives the client.
  static boolean isToolkitAttached() {
    return ClientRuntimeToolkitManager.hasAttachedSession() || ClientScenarioRunner.isActive();
  }

  public static void handleClientInitEvent() {
    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();
    if (config.enabled() && config.moveWindowToOtherDesktop()) {
      VirtualDesktopWindowMover.moveToOtherDesktop();
    }
  }

  public static void handleModLoadingWarnings(List<String> warnings) {
    Constants.MOD_LOADING_WARNINGS = List.copyOf(warnings);
    warnings.forEach(warning -> log.error("Mod loading reported a warning: {}", warning));
  }

  public static void handleClientStartedEvent(
      Minecraft client,
      ContainerScreenBounds containerScreenBounds,
      UnclampedOptionWriter unclampedOptionWriter,
      MouseHandlerPositionWriter mouseHandlerPositionWriter,
      MouseGrabFlagWriter mouseGrabFlagWriter) {
    GuiScaleOverride.install(unclampedOptionWriter);
    HeldAttackMouseGrab.install(mouseGrabFlagWriter);
    if (!ClientRuntimeToolkitManager.start(
        new PlatformBindings(
            new RenderFrameCapture(containerScreenBounds)::capture,
            new OffscreenItemRender(),
            new MinecraftScreenInspector(containerScreenBounds)::inspect,
            MinecraftBlockInspector::inspect,
            MinecraftEntityInspector::inspect,
            MinecraftItemModelInspector::inspectRegisteredItem,
            config -> new MinecraftInputGateway(mouseHandlerPositionWriter),
            MinecraftGameCommandSender::send,
            MinecraftClientShutdown::stop,
            MinecraftWorldCreator::startCreatingInFreeFolder,
            MinecraftWorldLeaver::leaveToTitleScreen,
            new MinecraftWorldOpener(),
            MinecraftServerJoiner::startJoining,
            new MinecraftRenderSettingsController(),
            new MinecraftResourcePackController(),
            new MinecraftRecordingDisplayController(),
            new MinecraftGameWindowController()))) {
      return;
    }

    StartupWindowGuard.apply(ClientRuntimeToolkitManager.startupWindow());
    ClientScenarioRunner.start();
  }

  public static void handleClientTickStartEvent() {
    HeldAttackMouseGrab.beginTick(isToolkitAttached());
  }

  public static void handleScreenOpening() {
    HeldAttackMouseGrab.beforeScreenOpens();
  }

  public static void handleClientTickEvent() {
    HeldAttackMouseGrab.endTick();
    if (DisconnectKeyMapping.consumePhysicalPress()) {
      disconnectByPlayer();
    }
    MouseGrabGuard.apply(ClientRuntimeToolkitManager.mouseGrabPolicy(), isToolkitAttached());
    ClientScenarioRunner.tick();
    RenderSettingsGuard.tick();
    RecordingDisplayGuard.tick();
    GameWindowGuard.tick();
    MinimizedWindowGuard.apply(
        ClientRuntimeToolkitManager.showMinimizedWindowOnAttach(), isToolkitAttached());
    if (++ticksWithoutRenderFrame > STALLED_RENDER_TICKS) {
      ClientRuntimeToolkitManager.drainRenderFrame();
    }
    if (ClientRuntimeToolkitManager.isRunning()) {
      ClientRuntimeToolkitManager.serverObserved(MinecraftServerIdentity.current());
    }
    ClientRuntimeToolkitManager.drainClientTick();
    announceSessionOnceStartupReloadEnded();
    FocusPauseGuard.apply(
        ClientRuntimeToolkitManager.shouldSuppressPauseOnLostFocus()
            || ClientScenarioRunner.isActive()
            || MouseGrabGuard.isSuppressing());
    SoundLevelGuard.apply(ClientRuntimeToolkitManager.soundLimit(), isToolkitAttached());
    PerformanceLimitGuard.apply(
        ClientRuntimeToolkitManager.performanceLimit(), isToolkitAttached());
    FirstLaunchHintGuard.apply(ClientRuntimeToolkitManager.skipFirstLaunchHints());
    ExperimentalWorldWarningGuard.apply(
        ClientRuntimeToolkitManager.confirmExperimentalWorldWarning(), isToolkitAttached());

    CaptureDemand demand = ClientRuntimeToolkitManager.captureDemand();
    if (!demand.due()) {
      return;
    }

    ClientRuntimeToolkitManager.tick(
        LocalStateCapture.captureSnapshot(demand), LocalStateCapture.captureProfileSource());
  }

  private static void announceSessionOnceStartupReloadEnded() {
    if (ClientRuntimeToolkitManager.awaitsSessionAnnouncement()
        && Minecraft.getInstance().gui.overlay() == null) {
      ClientRuntimeToolkitManager.announceSession();
    }
  }

  public static void handleChatMessage(Component message, boolean overlay) {
    ClientRuntimeToolkitManager.chatMessageReceived(message.getString(), overlay);
  }

  public static void handleRenderHudEvent() {
    MouseGrabGuard.keepGrabsSuppressed();
  }

  public static boolean shouldSkipGuiRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesGui();
  }

  public static boolean shouldSkipHudRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesHud();
  }

  public static boolean shouldSkipCrosshairRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesCrosshair();
  }

  public static boolean shouldSkipChatRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesChat();
  }

  public static boolean shouldSkipHandRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesHand();
  }

  public static boolean shouldSkipNameTagRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesNameTags();
  }

  public static boolean shouldSkipAutosaveIndicatorRender() {
    return isToolkitAttached()
        && RenderSettingsGuard.hidesAutosaveIndicator(
            ClientRuntimeToolkitManager.showAutosaveIndicator());
  }

  public static boolean shouldSkipActionBarRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesActionBar();
  }

  public static boolean shouldSkipScoreboardRender() {
    return isToolkitAttached() && RenderSettingsGuard.hidesScoreboard();
  }

  public static void handleRenderScreenEvent(GuiGraphicsExtractor guiGraphics, float partialTick) {
    MouseGrabGuard.keepGrabsSuppressed();
    ScreenRenderObservation.observe(guiGraphics.guiWidth(), guiGraphics.guiHeight());
    if (isToolkitAttached()
        && RenderSettingsGuard.showsPointer(ClientRuntimeToolkitManager.showPointer())) {
      PointerOverlay.render(guiGraphics, ClientRuntimeToolkitManager.pointerFrame(), partialTick);
    }
  }

  public static void handleRenderFogEvent(FogData fogData) {
    FogOverride fogOverride = RenderSettingsGuard.fogOverride();
    if (!isToolkitAttached() || !fogOverride.suppressed()) {
      return;
    }

    fogData.environmentalStart = fogOverride.nearPlaneDistance();
    fogData.environmentalEnd = fogOverride.farPlaneDistance();
    fogData.renderDistanceStart = fogOverride.nearPlaneDistance();
    fogData.renderDistanceEnd = fogOverride.farPlaneDistance();
    fogData.skyEnd = fogOverride.farPlaneDistance();
    fogData.cloudEnd = fogOverride.farPlaneDistance();
  }

  public static void handleRenderFrameStartEvent(float partialTick) {
    ClientRuntimeToolkitManager.renderFrameStarting(partialTick);
  }

  public static void handleRenderFrameEndEvent() {
    ticksWithoutRenderFrame = 0;
    ClientRuntimeToolkitManager.renderFrameEnded();
    ClientRuntimeToolkitManager.drainRenderFrame();
    ControlOverlay.renderAtFrameEnd();
  }

  public static void handleClientStoppingEvent(Minecraft client) {
    log.info("Stopping {} ...", Constants.MOD_NAME);
    releaseClient();
    ClientRuntimeToolkitManager.stop();
  }

  public static KeyMapping disconnectKeyMapping() {
    return DisconnectKeyMapping.KEY_MAPPING;
  }

  public static Optional<Button> pauseScreenDisconnectButton(Screen screen) {
    return DisconnectButton.forScreen(screen);
  }

  static void disconnectByPlayer() {
    if (!ClientRuntimeToolkitManager.isRunning()) {
      return;
    }

    releaseClient();
    if (!ClientRuntimeToolkitManager.disconnectByPlayer()) {
      return;
    }

    SystemToast.add(
        Minecraft.getInstance().gui.toastManager(),
        SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
        Component.translatable(Constants.TEXT_PREFIX + "disconnect.toast.title"),
        Component.translatable(Constants.TEXT_PREFIX + "disconnect.toast.description"));
  }

  private static void releaseClient() {
    ClientScenarioRunner.stop();
    MouseGrabGuard.restore();
    FocusPauseGuard.restore();
    RenderSettingsGuard.reset(EnumSet.allOf(RenderSettingKey.class));
    SoundLevelGuard.restore();
    PerformanceLimitGuard.restore();
    RecordingDisplayGuard.restore();
    GameWindowGuard.restore();
  }
}
