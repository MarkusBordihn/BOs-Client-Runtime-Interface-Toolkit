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
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class DisconnectButton {

  private static final String TRANSLATION_PREFIX = Constants.TEXT_PREFIX + "disconnect.";

  private static final int MARGIN = 4;
  private static final int HEIGHT = 20;
  private static final int LABEL_PADDING = 12;

  private DisconnectButton() {}

  static Optional<Button> forScreen(Screen screen) {
    if (!(screen instanceof PauseScreen) || !ClientRuntimeToolkitManager.isRunning()) {
      return Optional.empty();
    }

    Component label = Component.translatable(TRANSLATION_PREFIX + "button");
    Component disconnectedLabel =
        Component.translatable(TRANSLATION_PREFIX + "button.disconnected");
    Font font = Minecraft.getInstance().font;
    int width = Math.max(font.width(label), font.width(disconnectedLabel)) + LABEL_PADDING;

    return Optional.of(
        Button.builder(
                label,
                button -> {
                  ClientEvents.disconnectByPlayer();
                  button.setMessage(disconnectedLabel);
                  button.active = false;
                })
            .bounds(MARGIN, screen.height - HEIGHT - MARGIN, width, HEIGHT)
            .build());
  }
}
