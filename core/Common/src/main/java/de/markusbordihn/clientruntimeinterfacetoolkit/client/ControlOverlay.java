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

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayBanner;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientRuntimeToolkitManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

public final class ControlOverlay {

  private static final String TRANSLATION_PREFIX = Constants.TEXT_PREFIX + "control_overlay.";
  private static final String PART_SEPARATOR = " · ";

  private static final int TOP_MARGIN = 4;
  private static final int SIDE_MARGIN = 4;
  private static final int HORIZONTAL_PADDING = 6;
  private static final int VERTICAL_PADDING = 3;
  private static final int LINE_SPACING = 2;
  private static final int ACCENT_WIDTH = 2;
  private static final float TEXT_SIZE_STEP = 0.75F;
  private static final int TITLE_COLOR = 0xFFFFFF;
  private static final int DETAIL_COLOR = 0xB0B0B0;
  private static final int CONTROL_ACCENT_COLOR = 0x4CAF50;
  private static final int NOTICE_ACCENT_COLOR = 0xF0A030;
  private static final int BACKGROUND_COLOR = 0x101010;
  private static final int BACKGROUND_OPACITY = 0xC0;
  private static final int MINIMUM_ALPHA = 4;
  private static final float GUI_NEAR_PLANE = 1000.0F;
  private static final float GUI_FAR_PLANE = 21000.0F;
  private static final float GUI_DEPTH_OFFSET = -11000.0F;

  private ControlOverlay() {}

  // Drawn after the frame captures ran, so the overlay never reaches a toolkit screenshot. A screen
  // recorder like OBS still records it.
  public static void renderAtFrameEnd() {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.noRender || minecraft.getOverlay() != null) {
      return;
    }

    ControlOverlayFrame frame =
        ClientRuntimeToolkitManager.controlOverlayFrame(
            ClientEvents.isToolkitAttached(), MouseGrabGuard.isSuppressing());
    if (!frame.isVisible() || isHiddenWithHud(minecraft, frame)) {
      return;
    }

    Window window = minecraft.getWindow();
    RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    RenderSystem.setProjectionMatrix(
        new Matrix4f()
            .setOrtho(
                0.0F,
                (float) (window.getWidth() / window.getGuiScale()),
                (float) (window.getHeight() / window.getGuiScale()),
                0.0F,
                GUI_NEAR_PLANE,
                GUI_FAR_PLANE),
        VertexSorting.ORTHOGRAPHIC_Z);
    Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
    modelViewStack.pushMatrix();
    modelViewStack.translation(0.0F, 0.0F, GUI_DEPTH_OFFSET);
    RenderSystem.applyModelViewMatrix();
    GuiGraphics guiGraphics = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
    render(guiGraphics, minecraft.font, frame, window.getGuiScale());
    guiGraphics.flush();
    modelViewStack.popMatrix();
    RenderSystem.applyModelViewMatrix();
  }

  // Options.hideGui set by render settings must not hide an access notice, only F1 of the player.
  private static boolean isHiddenWithHud(Minecraft minecraft, ControlOverlayFrame frame) {
    return minecraft.options.hideGui
        && !(frame.banner().accessNotice() && RenderSettingsGuard.hidesGui());
  }

  private static void render(
      GuiGraphics guiGraphics, Font font, ControlOverlayFrame frame, double guiScale) {
    List<Component> lines = lines(frame);
    long titlePixelSize = smallerPixelSize(guiScale);
    float panelScale = (float) (titlePixelSize / guiScale);
    float detailScale = (float) smallerPixelSize(titlePixelSize) / titlePixelSize;
    int textLeft = SIDE_MARGIN + ACCENT_WIDTH + HORIZONTAL_PADDING;
    int maximumLineWidth =
        (int) (guiGraphics.guiWidth() / panelScale) - textLeft - HORIZONTAL_PADDING - SIDE_MARGIN;
    List<FormattedCharSequence> titleLines = font.split(lines.get(0), maximumLineWidth);
    List<FormattedCharSequence> detailLines =
        lines.subList(1, lines.size()).stream()
            .flatMap(line -> font.split(line, (int) (maximumLineWidth / detailScale)).stream())
            .toList();
    int lineHeight = font.lineHeight + LINE_SPACING;
    int widestLine =
        Math.max(
            titleLines.stream().mapToInt(font::width).max().orElse(0),
            (int)
                Math.ceil(
                    detailLines.stream().mapToInt(font::width).max().orElse(0) * detailScale));
    int top = TOP_MARGIN + VERTICAL_PADDING;
    int detailTop = top + titleLines.size() * lineHeight;
    int bottom =
        (int) Math.ceil(detailTop + detailLines.size() * lineHeight * detailScale)
            - LINE_SPACING
            + VERTICAL_PADDING;
    PoseStack poseStack = guiGraphics.pose();
    poseStack.pushPose();
    poseStack.scale(panelScale, panelScale, 1.0F);
    guiGraphics.fill(
        SIDE_MARGIN,
        TOP_MARGIN,
        textLeft + widestLine + HORIZONTAL_PADDING,
        bottom,
        alpha(frame, BACKGROUND_OPACITY) | BACKGROUND_COLOR);
    guiGraphics.fill(
        SIDE_MARGIN,
        TOP_MARGIN,
        SIDE_MARGIN + ACCENT_WIDTH,
        bottom,
        alpha(frame, 0xFF)
            | (frame.banner().accessNotice() ? NOTICE_ACCENT_COLOR : CONTROL_ACCENT_COLOR));

    for (int i = 0; i < titleLines.size(); i++) {
      guiGraphics.drawString(
          font,
          titleLines.get(i),
          textLeft,
          top + i * lineHeight,
          alpha(frame, 0xFF) | TITLE_COLOR,
          false);
    }

    poseStack.pushPose();
    poseStack.translate(textLeft, detailTop, 0.0F);
    poseStack.scale(detailScale, detailScale, 1.0F);
    for (int i = 0; i < detailLines.size(); i++) {
      guiGraphics.drawString(
          font, detailLines.get(i), 0, i * lineHeight, alpha(frame, 0xFF) | DETAIL_COLOR, false);
    }
    poseStack.popPose();
    poseStack.popPose();
  }

  // Font glyphs are pixel art; PoseStack#scale by a fractional screen pixel blurs them.
  private static long smallerPixelSize(double screenPixelsPerTextPixel) {
    return Math.max(1L, Math.round(screenPixelsPerTextPixel * TEXT_SIZE_STEP));
  }

  private static List<Component> lines(ControlOverlayFrame frame) {
    if (frame.banner() == ControlOverlayBanner.CONTROL_ACCESS) {
      return List.of(
          bold(Component.translatable(TRANSLATION_PREFIX + "control_access.title")),
          Component.translatable(TRANSLATION_PREFIX + "control_access.hint"),
          disconnectHint());
    }

    if (frame.banner() == ControlOverlayBanner.BROWSER_PAIRING) {
      return List.of(
          bold(
              Component.translatable(
                  TRANSLATION_PREFIX + "browser_pairing.title", frame.arguments().get(0))),
          Component.translatable(
              TRANSLATION_PREFIX + "browser_pairing.code", frame.arguments().get(1)),
          disconnectHint());
    }

    if (frame.banner() == ControlOverlayBanner.BROWSER_GRANT) {
      return List.of(
          bold(
              Component.translatable(
                  TRANSLATION_PREFIX + "browser_grant", frame.arguments().get(0))),
          disconnectHint());
    }

    if (frame.banner() == ControlOverlayBanner.TAKE_CONTROL) {
      return List.of(
          bold(Component.translatable(TRANSLATION_PREFIX + "take_control")), disconnectHint());
    }

    Component activity = activity(frame.profile());
    if (frame.arguments().isEmpty()) {
      return List.of(bold(withProfileName(frame.profile(), activity)), disconnectHint());
    }

    return List.of(
        titleWithBoldCategory(frame.arguments().get(0)),
        withProfileName(frame.profile(), joined(activity, disconnectHint())));
  }

  private static Component titleWithBoldCategory(String label) {
    int separatorIndex = label.lastIndexOf(PART_SEPARATOR);
    if (separatorIndex < 0) {
      return bold(Component.literal(label));
    }

    return Component.empty()
        .append(bold(Component.literal(label.substring(0, separatorIndex))))
        .append(label.substring(separatorIndex));
  }

  private static Component bold(Component component) {
    return component.copy().withStyle(ChatFormatting.BOLD);
  }

  private static Component withProfileName(RuntimeProfile profile, Component line) {
    if (profile == RuntimeProfile.ATTENDED) {
      return line;
    }

    return joined(
        Component.translatable(TRANSLATION_PREFIX + "profile." + profile.wireName()), line);
  }

  private static Component activity(RuntimeProfile profile) {
    if (profile == RuntimeProfile.OBSERVER) {
      return Component.translatable(TRANSLATION_PREFIX + "activity.observe");
    }

    return Component.translatable(TRANSLATION_PREFIX + "activity.control");
  }

  private static Component joined(Component first, Component second) {
    return Component.empty().append(first).append(PART_SEPARATOR).append(second);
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
