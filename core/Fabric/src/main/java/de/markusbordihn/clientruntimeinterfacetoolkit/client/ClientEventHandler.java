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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class ClientEventHandler {

  private ClientEventHandler() {}

  public static void registerClientEvents() {
    // Fabric API registers key mappings but not their category, and an unregistered category
    // sorts before every vanilla category in the controls screen.
    KeyMapping keyMapping = ClientEvents.disconnectKeyMapping();
    KeyMapping.Category.register(keyMapping.getCategory().id());
    KeyMappingHelper.registerKeyMapping(keyMapping);
    ClientLifecycleEvents.CLIENT_STARTED.register(
        client ->
            ClientEvents.handleClientStartedEvent(
                client,
                new LoaderContainerScreenBounds(),
                new LoaderUnclampedOptionWriter(),
                new LoaderMouseHandlerPositionWriter(),
                new LoaderMouseGrabFlagWriter()));
    ClientTickEvents.START_CLIENT_TICK.register(
        client -> ClientEvents.handleClientTickStartEvent());
    ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.handleClientTickEvent());
    ClientLifecycleEvents.CLIENT_STOPPING.register(ClientEvents::handleClientStoppingEvent);
    ClientReceiveMessageEvents.GAME.register(ClientEvents::handleChatMessage);
    ClientReceiveMessageEvents.CHAT.register(
        (message, signedMessage, sender, chatType, receivedAt) ->
            ClientEvents.handleChatMessage(message, false));

    HudElementRegistry.addLast(
        Identifier.fromNamespaceAndPath(Constants.MOD_ID, "hud"),
        guiGraphics -> ClientEvents.handleRenderHudEvent());
    ScreenEvents.AFTER_INIT.register(
        (client, screen, scaledWidth, scaledHeight) -> {
          ClientEvents.pauseScreenDisconnectButton(screen)
              .ifPresent(button -> Screens.getWidgets(screen).add(button));
          ScreenEvents.afterExtract(screen)
              .register(
                  (renderedScreen, guiGraphics) ->
                      ClientEvents.handleRenderScreenEvent(
                          guiGraphics, client.getDeltaTracker().getGameTimeDeltaTicks()));
        });
  }
}
