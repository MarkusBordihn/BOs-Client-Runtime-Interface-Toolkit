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
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

public final class ClientEventHandler {

  private ClientEventHandler() {}

  public static void registerClientEvents(IEventBus modEventBus) {
    modEventBus.addListener(ClientEventHandler::onClientSetup);
    modEventBus.addListener(ClientEventHandler::onRegisterGuiLayers);
    modEventBus.addListener(ClientEventHandler::onRegisterKeyMappings);
    NeoForge.EVENT_BUS.register(ClientEventHandler.class);
  }

  private static void onClientSetup(FMLClientSetupEvent event) {
    event.enqueueWork(() -> ClientEvents.handleClientStartedEvent(Minecraft.getInstance()));
  }

  private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
    event.register(ClientEvents.disconnectKeyMapping());
  }

  @SubscribeEvent
  public static void onScreenInit(ScreenEvent.Init.Post event) {
    ClientEvents.pauseScreenDisconnectButton(event.getScreen()).ifPresent(event::addListener);
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    ClientEvents.handleClientTickEvent();
  }

  @SubscribeEvent
  public static void onRenderFrameStart(RenderFrameEvent.Pre event) {
    ClientEvents.handleRenderFrameStartEvent(
        event.getPartialTick().getGameTimeDeltaPartialTick(true));
  }

  @SubscribeEvent
  public static void onRenderFrameEnd(RenderFrameEvent.Post event) {
    ClientEvents.handleRenderFrameEndEvent();
  }

  private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
    event.registerAboveAll(
        ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "hud"),
        (guiGraphics, deltaTracker) -> ClientEvents.handleRenderHudEvent(guiGraphics));
  }

  @SubscribeEvent
  public static void onScreenRender(ScreenEvent.Render.Post event) {
    ClientEvents.handleRenderScreenEvent(event.getGuiGraphics());
  }

  @SubscribeEvent
  public static void onRenderFog(ViewportEvent.RenderFog event) {
    FogOverride fogOverride = ClientEvents.fogOverride();
    if (!fogOverride.suppressed()) {
      return;
    }

    event.setNearPlaneDistance(fogOverride.nearPlaneDistance());
    event.setFarPlaneDistance(fogOverride.farPlaneDistance());
    event.setCanceled(true);
  }

  @SubscribeEvent
  public static void onGameShuttingDown(GameShuttingDownEvent event) {
    ClientEvents.handleClientStoppingEvent(Minecraft.getInstance());
  }
}
