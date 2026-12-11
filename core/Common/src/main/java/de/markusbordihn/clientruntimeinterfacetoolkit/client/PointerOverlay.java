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
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public final class PointerOverlay {

  private static final Identifier POINTER_TEXTURE =
      Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/pointer.png");
  private static final Identifier PULSE_TEXTURE =
      Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/pointer_pulse.png");
  private static final int TEXTURE_SIZE = 16;
  private static final int MINIMUM_WINDOW_PIXELS_PER_TEXTURE_PIXEL = 2;
  private static final float WINDOW_HEIGHT_PER_TEXTURE_PIXEL_STEP = 384.0f;
  private static final float PULSE_START_SCALE = 0.5f;
  private static final float PULSE_END_SCALE = 2.0f;

  private PointerOverlay() {}

  public static void render(
      GuiGraphicsExtractor guiGraphics, PointerFrame frame, float partialTick) {
    CursorSnapshot current = frame.current();
    if (!frame.visible() || current.space() != CoordinateSpace.GUI) {
      return;
    }

    float pointerSize = pointerSize();
    // GuiGraphicsExtractor.extractDeferredElements draws tooltips in a stratum of their own.
    guiGraphics.nextStratum();
    if (frame.pulsing() && frame.pulse().space() == CoordinateSpace.GUI) {
      renderPulse(guiGraphics, frame.pulse(), frame.pulseAgeTicks(), partialTick, pointerSize);
    }
    CursorSnapshot previous = frame.previous();
    if (previous.space() != CoordinateSpace.GUI) {
      previous = current;
    }
    renderTexture(
        guiGraphics,
        POINTER_TEXTURE,
        Mth.lerp(partialTick, previous.x(), current.x()),
        Mth.lerp(partialTick, previous.y(), current.y()),
        pointerSize,
        1.0f);
  }

  private static float pointerSize() {
    Window window = Minecraft.getInstance().getWindow();
    int windowPixelsPerTexturePixel =
        Math.max(
            MINIMUM_WINDOW_PIXELS_PER_TEXTURE_PIXEL,
            Math.round(window.getHeight() / WINDOW_HEIGHT_PER_TEXTURE_PIXEL_STEP));

    return (float) (windowPixelsPerTexturePixel * TEXTURE_SIZE / window.getGuiScale());
  }

  private static void renderPulse(
      GuiGraphicsExtractor guiGraphics,
      CursorSnapshot pulse,
      int pulseAgeTicks,
      float partialTick,
      float pointerSize) {
    float progress = Math.min(1.0f, (pulseAgeTicks + partialTick) / PointerFrame.PULSE_TICKS);
    float size =
        Mth.lerp(progress, pointerSize * PULSE_START_SCALE, pointerSize * PULSE_END_SCALE);
    renderTexture(
        guiGraphics,
        PULSE_TEXTURE,
        pulse.x() - size / 2.0f,
        pulse.y() - size / 2.0f,
        size,
        1.0f - progress * progress);
  }

  private static void renderTexture(
      GuiGraphicsExtractor guiGraphics,
      Identifier texture,
      double x,
      double y,
      float size,
      float alpha) {
    Matrix3x2fStack pose = guiGraphics.pose();
    pose.pushMatrix();
    pose.translate((float) x, (float) y);
    pose.scale(size / TEXTURE_SIZE, size / TEXTURE_SIZE);
    guiGraphics.blit(
        GuiPipeline.TEXTURED,
        texture,
        0,
        0,
        0.0f,
        0.0f,
        TEXTURE_SIZE,
        TEXTURE_SIZE,
        TEXTURE_SIZE,
        TEXTURE_SIZE,
        TEXTURE_SIZE,
        TEXTURE_SIZE,
        ARGB.white(alpha));
    pose.popMatrix();
  }
}
