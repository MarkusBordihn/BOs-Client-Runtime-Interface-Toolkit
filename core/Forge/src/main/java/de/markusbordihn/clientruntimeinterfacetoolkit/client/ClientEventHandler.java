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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.ModLoadingWarning;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

public final class ClientEventHandler {

  private static final Set<ResourceLocation> HUD_OVERLAYS =
      Set.of(
          VanillaGuiOverlay.HOTBAR.id(),
          VanillaGuiOverlay.PLAYER_HEALTH.id(),
          VanillaGuiOverlay.ARMOR_LEVEL.id(),
          VanillaGuiOverlay.FOOD_LEVEL.id(),
          VanillaGuiOverlay.AIR_LEVEL.id(),
          VanillaGuiOverlay.MOUNT_HEALTH.id(),
          VanillaGuiOverlay.JUMP_BAR.id(),
          VanillaGuiOverlay.EXPERIENCE_BAR.id(),
          VanillaGuiOverlay.ITEM_NAME.id(),
          VanillaGuiOverlay.POTION_ICONS.id());

  private ClientEventHandler() {}

  public static void registerClientEvents(IEventBus modEventBus) {
    modEventBus.addListener(ClientEventHandler::onLoadComplete);
    modEventBus.addListener(ClientEventHandler::onRegisterKeyMappings);
    MinecraftForge.EVENT_BUS.register(ClientEventHandler.class);
  }

  // FML skips this stage after any earlier loading error, and then never starts the Forge event
  // bus that drives the toolkit, so announcing a session before it would leave a dead session.
  private static void onLoadComplete(FMLLoadCompleteEvent event) {
    event.enqueueWork(
        () -> {
          ClientEvents.handleModLoadingWarnings(
              ModLoader.get().getWarnings().stream()
                  .map(ModLoadingWarning::formatToString)
                  .toList());
          ClientEvents.handleClientStartedEvent(
              Minecraft.getInstance(),
              new LoaderContainerScreenOrigin(),
              new LoaderUnclampedOptionWriter(),
              new LoaderMouseHandlerPositionWriter(),
              new LoaderMouseGrabFlagWriter());
        });
  }

  private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
    event.register(ClientEvents.disconnectKeyMapping());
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
  public static void onClientTick(TickEvent.ClientTickEvent event) {
    if (event.phase == TickEvent.Phase.START) {
      ClientEvents.handleClientTickStartEvent();
    } else if (event.phase == TickEvent.Phase.END) {
      ClientEvents.handleClientTickEvent();
    }
  }

  @SubscribeEvent
  public static void onRenderTick(TickEvent.RenderTickEvent event) {
    if (event.phase == TickEvent.Phase.START) {
      ClientEvents.handleRenderFrameStartEvent(event.renderTickTime);
    } else {
      ClientEvents.handleRenderFrameEndEvent();
    }
  }

  @SubscribeEvent
  public static void onRenderGuiStart(RenderGuiEvent.Pre event) {
    if (ClientEvents.shouldSkipGuiRender()) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Pre event) {
    if (isSkippedOverlay(event.getOverlay().id())) {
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
  public static void onRenderNameTag(RenderNameTagEvent event) {
    if (ClientEvents.shouldSkipNameTagRender()) {
      event.setResult(Event.Result.DENY);
    }
  }

  @SubscribeEvent
  public static void onRenderGui(RenderGuiEvent.Post event) {
    ClientEvents.handleRenderHudEvent();
  }

  @SubscribeEvent
  public static void onScreenRender(ScreenEvent.Render.Post event) {
    ClientEvents.handleRenderScreenEvent(event.getGuiGraphics(), event.getPartialTick());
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

  private static boolean isSkippedOverlay(ResourceLocation overlayId) {
    if (overlayId.equals(VanillaGuiOverlay.CROSSHAIR.id())) {
      return ClientEvents.shouldSkipCrosshairRender();
    }

    if (overlayId.equals(VanillaGuiOverlay.CHAT_PANEL.id())) {
      return ClientEvents.shouldSkipChatRender();
    }

    if (overlayId.equals(VanillaGuiOverlay.RECORD_OVERLAY.id())) {
      return ClientEvents.shouldSkipActionBarRender();
    }

    if (overlayId.equals(VanillaGuiOverlay.SCOREBOARD.id())) {
      return ClientEvents.shouldSkipScoreboardRender();
    }

    return HUD_OVERLAYS.contains(overlayId) && ClientEvents.shouldSkipHudRender();
  }
}
