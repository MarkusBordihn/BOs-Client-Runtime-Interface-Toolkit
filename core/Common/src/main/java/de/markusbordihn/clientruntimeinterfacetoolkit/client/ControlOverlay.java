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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayBanner;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class ControlOverlay {

  private static final String TRANSLATION_PREFIX = Constants.TEXT_PREFIX + "control_overlay.";

  private static final int TOP_MARGIN = 4;
  private static final int HORIZONTAL_PADDING = 6;
  private static final int VERTICAL_PADDING = 3;
  private static final int LINE_SPACING = 2;
  private static final int TEXT_COLOR = 0xFFFFFF;
  private static final int BACKGROUND_COLOR = 0x101010;
  private static final int BACKGROUND_OPACITY = 0xC0;
  private static final int MINIMUM_ALPHA = 4;

  private ControlOverlay() {}

  public static void render(GuiGraphics guiGraphics) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.options.hideGui) {
      return;
    }

    ControlOverlayFrame frame =
        ClientRuntimeToolkitManager.controlOverlayFrame(
            ClientRuntimeToolkitManager.hasAttachedSession() || ClientScenarioRunner.isActive(),
            MouseGrabGuard.isSuppressing());
    if (!frame.isVisible()) {
      return;
    }

    Font font = minecraft.font;
    List<Component> lines = new ArrayList<>(lines(frame));
    lines.add(disconnectHint());
    int lineHeight = font.lineHeight + LINE_SPACING;
    int widestLine = lines.stream().mapToInt(font::width).max().orElse(0);
    int left = (guiGraphics.guiWidth() - widestLine) / 2;
    int top = TOP_MARGIN + VERTICAL_PADDING;
    guiGraphics.fill(
        left - HORIZONTAL_PADDING,
        TOP_MARGIN,
        left + widestLine + HORIZONTAL_PADDING,
        top + lines.size() * lineHeight - LINE_SPACING + VERTICAL_PADDING,
        alpha(frame, BACKGROUND_OPACITY) | BACKGROUND_COLOR);

    for (int i = 0; i < lines.size(); i++) {
      Component line = lines.get(i);
      guiGraphics.drawString(
          font,
          line,
          left + (widestLine - font.width(line)) / 2,
          top + i * lineHeight,
          alpha(frame, 0xFF) | TEXT_COLOR,
          false);
    }
  }

  private static List<Component> lines(ControlOverlayFrame frame) {
    if (frame.banner() == ControlOverlayBanner.CONTROL_ACCESS) {
      return List.of(
          Component.translatable(TRANSLATION_PREFIX + "control_access.title"),
          Component.translatable(TRANSLATION_PREFIX + "control_access.hint"));
    }

    if (frame.banner() == ControlOverlayBanner.BROWSER_PAIRING) {
      return List.of(
          Component.translatable(
              TRANSLATION_PREFIX + "browser_pairing.title", frame.arguments().get(0)),
          Component.translatable(
              TRANSLATION_PREFIX + "browser_pairing.code", frame.arguments().get(1)));
    }

    if (frame.banner() == ControlOverlayBanner.BROWSER_GRANT) {
      return List.of(
          Component.translatable(TRANSLATION_PREFIX + "browser_grant", frame.arguments().get(0)));
    }

    if (frame.banner() == ControlOverlayBanner.TAKE_CONTROL) {
      return List.of(Component.translatable(TRANSLATION_PREFIX + "take_control"));
    }

    return List.of(
        Component.translatable(TRANSLATION_PREFIX + "profile." + frame.profile().wireName()));
  }

  private static Component disconnectHint() {
    return DisconnectKeyMapping.boundKeyName()
        .map(keyName -> Component.translatable(TRANSLATION_PREFIX + "disconnect_hint.key", keyName))
        .orElseGet(() -> Component.translatable(TRANSLATION_PREFIX + "disconnect_hint.menu"));
  }

  private static int alpha(ControlOverlayFrame frame, int opaqueAlpha) {
    return Math.max(MINIMUM_ALPHA, (int) (frame.opacity() * opaqueAlpha)) << 24;
  }
}
