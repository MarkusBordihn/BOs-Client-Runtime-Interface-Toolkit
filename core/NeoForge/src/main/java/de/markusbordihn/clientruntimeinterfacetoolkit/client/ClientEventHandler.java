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

import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.i18n.FMLTranslations;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

public final class ClientEventHandler {

  private static final Set<Identifier> HUD_LAYERS =
      Set.of(
          VanillaHudLayers.HOTBAR,
          VanillaHudLayers.PLAYER_HEALTH,
          VanillaHudLayers.ARMOR_LEVEL,
          VanillaHudLayers.FOOD_LEVEL,
          VanillaHudLayers.AIR_LEVEL,
          VanillaHudLayers.VEHICLE_HEALTH,
          VanillaHudLayers.CONTEXTUAL_INFO_BAR_BACKGROUND,
          VanillaHudLayers.CONTEXTUAL_INFO_BAR,
          VanillaHudLayers.EXPERIENCE_LEVEL,
          VanillaHudLayers.SELECTED_ITEM_NAME,
          VanillaHudLayers.SPECTATOR_TOOLTIP,
          VanillaHudLayers.EFFECTS);

  private ClientEventHandler() {}

  public static void registerClientEvents(IEventBus modEventBus) {
    modEventBus.addListener(ClientEventHandler::onLoadComplete);
    modEventBus.addListener(ClientEventHandler::onRegisterKeyMappings);
    NeoForge.EVENT_BUS.register(ClientEventHandler.class);
  }

  // FML skips this stage after any earlier loading error, and then never starts the NeoForge event
  // bus that drives the toolkit, so announcing a session before it would leave a dead session.
  private static void onLoadComplete(FMLLoadCompleteEvent event) {
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.execute(
        () -> {
          ClientEvents.handleModLoadingWarnings(
              ModLoader.getLoadingWarnings().stream()
                  .map(FMLTranslations::translateIssueEnglish)
                  .toList());
          ClientEvents.handleClientStartedEvent(
              minecraft,
              new LoaderContainerScreenBounds(),
              new LoaderUnclampedOptionWriter(),
              new LoaderMouseHandlerPositionWriter(),
              new LoaderMouseGrabFlagWriter());
        });
  }

  private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
    KeyMapping keyMapping = ClientEvents.disconnectKeyMapping();
    event.registerCategory(keyMapping.getCategory());
    event.register(keyMapping);
  }

  @SubscribeEvent
  public static void onScreenOpening(ScreenEvent.Opening event) {
    ClientEvents.handleScreenOpening();
  }

  @SubscribeEvent
  public static void onScreenInit(ScreenEvent.Init.Post event) {
    ClientEvents.pauseScreenDisconnectButton(event.getScreen()).ifPresent(event::addListener);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onChatReceived(ClientChatReceivedEvent event) {
    ClientEvents.handleChatMessage(
        event.getMessage(),
        event instanceof ClientChatReceivedEvent.System system && system.isOverlay());
  }

  @SubscribeEvent
  public static void onClientTickStart(ClientTickEvent.Pre event) {
    ClientEvents.handleClientTickStartEvent();
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    ClientEvents.handleClientTickEvent();
  }

  @SubscribeEvent
  public static void onRenderFrameEnd(RenderFrameEvent.Post event) {
    ClientEvents.handleRenderFrameEndEvent();
  }

  @SubscribeEvent
  public static void onRenderGuiStart(RenderHudEvent.Pre event) {
    if (ClientEvents.shouldSkipGuiRender()) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  public static void onRenderGuiLayer(RenderHudLayerEvent.Pre event) {
    if (isSkippedLayer(event.getName())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  public static void onRenderHand(RenderHandEvent event) {
    if (ClientEvents.shouldSkipHandRender()) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  public static void onRenderNameTag(RenderNameTagEvent.DoRender event) {
    if (ClientEvents.shouldSkipNameTagRender()) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  public static void onRenderGui(RenderHudEvent.Post event) {
    ClientEvents.handleRenderHudEvent();
  }

  @SubscribeEvent
  public static void onScreenRender(ScreenEvent.Render.Post event) {
    ClientEvents.handleRenderScreenEvent(
        event.getGuiGraphics(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaTicks());
  }

  @SubscribeEvent
  public static void onRenderFog(ViewportEvent.RenderFog event) {
    ClientEvents.handleRenderFogEvent(event.getFogData());
  }

  @SubscribeEvent
  public static void onGameShuttingDown(GameShuttingDownEvent event) {
    ClientEvents.handleClientStoppingEvent(Minecraft.getInstance());
  }

  private static boolean isSkippedLayer(Identifier layerName) {
    if (layerName.equals(VanillaHudLayers.CROSSHAIR)) {
      return ClientEvents.shouldSkipCrosshairRender();
    }

    if (layerName.equals(VanillaHudLayers.CHAT)) {
      return ClientEvents.shouldSkipChatRender();
    }

    if (layerName.equals(VanillaHudLayers.OVERLAY_MESSAGE)) {
      return ClientEvents.shouldSkipActionBarRender();
    }

    if (layerName.equals(VanillaHudLayers.SCOREBOARD_SIDEBAR)) {
      return ClientEvents.shouldSkipScoreboardRender();
    }

    return HUD_LAYERS.contains(layerName) && ClientEvents.shouldSkipHudRender();
  }
}
