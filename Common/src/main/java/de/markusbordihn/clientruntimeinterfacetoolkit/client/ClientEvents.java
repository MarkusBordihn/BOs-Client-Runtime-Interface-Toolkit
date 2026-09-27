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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientEvents {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static boolean drainedInRenderPass;

  private ClientEvents() {}

  public static void handleClientStartedEvent(Minecraft client) {
    if (!ClientRuntimeToolkitManager.start(
        RenderFrameCapture::capture,
        MinecraftScreenInspector::inspect,
        MinecraftBlockInspector::inspect,
        config -> new MinecraftInputGateway(),
        MinecraftGameCommandSender::send,
        MinecraftClientShutdown::stop,
        new MinecraftRenderProfileController())) {
      return;
    }

    StartupWindowGuard.apply(ClientRuntimeToolkitManager.startupWindow());
    ClientScenarioRunner.start();
  }

  public static void handleClientTickEvent() {
    MouseGrabGuard.apply(
        ClientRuntimeToolkitManager.mouseGrabPolicy(),
        ClientRuntimeToolkitManager.hasAttachedSession() || ClientScenarioRunner.isActive());
    ClientScenarioRunner.tick();
    RenderProfileGuard.tick();
    if (!drainedInRenderPass) {
      ClientRuntimeToolkitManager.drainRenderFrame();
    }
    drainedInRenderPass = false;
    ClientRuntimeToolkitManager.drainClientTick();
    FocusPauseGuard.apply(
        ClientRuntimeToolkitManager.shouldSuppressPauseOnLostFocus()
            || ClientScenarioRunner.isActive()
            || MouseGrabGuard.isSuppressing());

    CaptureDemand demand = ClientRuntimeToolkitManager.captureDemand();
    if (!demand.due()) {
      return;
    }

    ClientRuntimeToolkitManager.tick(
        LocalStateCapture.captureSnapshot(demand), LocalStateCapture.captureProfileSource());
  }

  public static void handleRenderHudEvent(GuiGraphics guiGraphics) {
    MouseGrabGuard.keepGrabsSuppressed();
    if (Minecraft.getInstance().screen == null) {
      ControlOverlay.render(guiGraphics);
    }
  }

  public static void handleRenderScreenEvent(GuiGraphics guiGraphics) {
    MouseGrabGuard.keepGrabsSuppressed();
    ScreenRenderObservation.observe(guiGraphics.guiWidth(), guiGraphics.guiHeight());
    ControlOverlay.render(guiGraphics);
  }

  public static FogOverride fogOverride() {
    return RenderProfileGuard.fogOverride();
  }

  public static void handleRenderFrameEndEvent() {
    drainedInRenderPass = true;
    ClientRuntimeToolkitManager.drainRenderFrame();
  }

  public static void handleClientStoppingEvent(Minecraft client) {
    log.info("Stopping {} ...", Constants.MOD_NAME);
    ClientScenarioRunner.stop();
    MouseGrabGuard.restore();
    FocusPauseGuard.restore();
    RenderProfileGuard.restore();
    ClientRuntimeToolkitManager.stop();
  }
}
