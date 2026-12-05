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
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.SystemMessageReceivedEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.ModLoadingWarning;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

public final class ClientEventHandler {

  // Forge 64 nests the hotbar as its own stack, and addConditionTo only reaches plain layers.
  private static final List<Identifier> HOTBAR_LAYERS =
      List.of(
          ForgeLayeredDraw.SPECTATOR_HOTBAR,
          ForgeLayeredDraw.ITEM_HOTBAR,
          ForgeLayeredDraw.HEALTH_BAR,
          ForgeLayeredDraw.VEHICLE_HEALTH,
          ForgeLayeredDraw.BACKGROUND,
          ForgeLayeredDraw.EXPERIENCE_LEVEL,
          ForgeLayeredDraw.CONTEXTUAL_INFO,
          ForgeLayeredDraw.SELECTED_ITEM_NAME,
          ForgeLayeredDraw.SPECTATOR_ACTION);

  private ClientEventHandler() {}

  public static void registerClientEvents(BusGroup modBusGroup) {
    FMLLoadCompleteEvent.getBus(modBusGroup).addListener(ClientEventHandler::onLoadComplete);
    AddGuiOverlayLayersEvent.BUS.addListener(ClientEventHandler::onAddGuiOverlayLayers);
    RegisterKeyMappingsEvent.BUS.addListener(ClientEventHandler::onRegisterKeyMappings);
    ScreenEvent.Opening.BUS.addListener(ClientEventHandler::onScreenOpening);
    ScreenEvent.Init.Post.BUS.addListener(ClientEventHandler::onScreenInit);
    RenderHandEvent.BUS.addListener(ClientEventHandler::onRenderHand);
    ScreenEvent.Render.Post.BUS.addListener(ClientEventHandler::onScreenRender);
    RenderNameTagEvent.BUS.addListener(ClientEventHandler::onRenderNameTag);
    ClientChatReceivedEvent.BUS.addListener(Priority.LOWEST, ClientEventHandler::onChatReceived);
    SystemMessageReceivedEvent.BUS.addListener(
        Priority.LOWEST, ClientEventHandler::onSystemMessageReceived);
    TickEvent.ClientTickEvent.Pre.BUS.addListener(
        event -> ClientEvents.handleClientTickStartEvent());
    TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientEvents.handleClientTickEvent());
    TickEvent.RenderTickEvent.Post.BUS.addListener(
        event -> ClientEvents.handleRenderFrameEndEvent());
    ViewportEvent.RenderFog.BUS.addListener(ClientEventHandler::onRenderFog);
    GameShuttingDownEvent.BUS.addListener(
        event -> ClientEvents.handleClientStoppingEvent(Minecraft.getInstance()));
  }

  // FML skips this stage after any earlier loading error, and then never starts the Forge event
  // bus that drives the toolkit, so announcing a session before it would leave a dead session.
  private static void onLoadComplete(FMLLoadCompleteEvent event) {
    event.enqueueWork(
        () -> {
          ClientEvents.handleModLoadingWarnings(
              ModLoader.getWarnings().stream()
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

  // Forge 61 has no key category registration of its own, and an unregistered category sorts
  // before every vanilla category in the controls screen.
  private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
    KeyMapping keyMapping = ClientEvents.disconnectKeyMapping();
    KeyMapping.Category.register(keyMapping.getCategory().id());
    event.register(keyMapping);
  }

  private static void onScreenOpening(ScreenEvent.Opening event) {
    ClientEvents.handleScreenOpening();
  }

  private static void onScreenInit(ScreenEvent.Init.Post event) {
    ClientEvents.pauseScreenDisconnectButton(event.getScreen()).ifPresent(event::addListener);
  }

  private static void onChatReceived(ClientChatReceivedEvent event) {
    ClientEvents.handleChatMessage(event.getMessage(), false);
  }

  private static void onSystemMessageReceived(SystemMessageReceivedEvent event) {
    ClientEvents.handleChatMessage(event.getMessage(), event.isOverlay());
  }

  // Forge 52 dropped RenderGuiEvent and RenderGuiOverlayEvent; conditions on the ForgeLayeredDraw
  // layers and a layer appended last replace them. Both vanilla stacks already follow hideGui, only
  // the sleep overlay is drawn regardless.
  private static void onAddGuiOverlayLayers(AddGuiOverlayLayersEvent event) {
    ForgeLayeredDraw layeredDraw = event.getLayeredDraw();
    for (Identifier hotbarLayer : HOTBAR_LAYERS) {
      layeredDraw.addConditionTo(
          ForgeLayeredDraw.HOTBAR_AND_DECOS, hotbarLayer, () -> !ClientEvents.shouldSkipHudRender());
    }
    layeredDraw
        .addConditionTo(ForgeLayeredDraw.SLEEP_OVERLAY, () -> !ClientEvents.shouldSkipGuiRender())
        .addConditionTo(
            ForgeLayeredDraw.PRE_SLEEP_STACK,
            ForgeLayeredDraw.CROSSHAIR,
            () -> !ClientEvents.shouldSkipCrosshairRender())
        .addConditionTo(
            ForgeLayeredDraw.PRE_SLEEP_STACK,
            ForgeLayeredDraw.POTION_EFFECTS,
            () -> !ClientEvents.shouldSkipHudRender())
        .addConditionTo(
            ForgeLayeredDraw.POST_SLEEP_STACK,
            ForgeLayeredDraw.CHAT_OVERLAY,
            () -> !ClientEvents.shouldSkipChatRender())
        .addConditionTo(
            ForgeLayeredDraw.POST_SLEEP_STACK,
            ForgeLayeredDraw.SCOREBOARD,
            () -> !ClientEvents.shouldSkipScoreboardRender())
        .addConditionTo(
            ForgeLayeredDraw.POST_SLEEP_STACK,
            ForgeLayeredDraw.HOTBAR_MESSAGE,
            () -> !ClientEvents.shouldSkipActionBarRender())
        .add(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "hud"),
            (guiGraphics, deltaTracker) -> ClientEvents.handleRenderHudEvent());
  }

  private static boolean onRenderHand(RenderHandEvent event) {
    return ClientEvents.shouldSkipHandRender();
  }

  private static void onRenderNameTag(RenderNameTagEvent event) {
    if (ClientEvents.shouldSkipNameTagRender()) {
      event.setContent(null);
      event.setScoreContent(null);
    }
  }

  private static void onScreenRender(ScreenEvent.Render.Post event) {
    ClientEvents.handleRenderScreenEvent(event.getGuiGraphics(), event.getPartialTick());
  }

  private static void onRenderFog(ViewportEvent.RenderFog event) {
    ClientEvents.handleRenderFogEvent(event.getData());
  }
}
