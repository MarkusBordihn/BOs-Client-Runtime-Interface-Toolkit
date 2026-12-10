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

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FramePixels;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class RenderFrameCapture {

  private final ContainerScreenBounds containerScreenBounds;

  public RenderFrameCapture(ContainerScreenBounds containerScreenBounds) {
    this.containerScreenBounds = containerScreenBounds;
  }

  public CapturedFrame capture() {
    Minecraft minecraft = Minecraft.getInstance();
    RenderTarget renderTarget = minecraft.getMainRenderTarget();
    int[] abgrBottomUp;
    try (NativeImage image = new NativeImage(renderTarget.width, renderTarget.height, false)) {
      RenderSystem.bindTexture(renderTarget.getColorTextureId());
      // Screenshot.takeScreenshot makes it opaque and flips it pixel by pixel, 4K stalls the frame.
      image.downloadTexture(0, false);
      abgrBottomUp = image.getPixelsRGBA();
    }

    return new CapturedFrame(
        renderTarget.width,
        renderTarget.height,
        FramePixels.toOpaqueArgbTopDown(abgrBottomUp, renderTarget.width, renderTarget.height),
        ScreenStateCapture.captureWindow(minecraft),
        ScreenStateCapture.captureScreen(minecraft),
        this.guiScreenPanel(minecraft));
  }

  private CropRegion guiScreenPanel(Minecraft minecraft) {
    WidgetBounds panel = this.panelOf(minecraft.screen);
    if (panel == null) {
      return null;
    }

    int left = Math.max(0, panel.x());
    int top = Math.max(0, panel.y());
    int right = Math.min(minecraft.getWindow().getGuiScaledWidth(), panel.x() + panel.width());
    int bottom = Math.min(minecraft.getWindow().getGuiScaledHeight(), panel.y() + panel.height());
    if (right <= left || bottom <= top) {
      return null;
    }

    return new CropRegion(left, top, right - left, bottom - top);
  }

  private WidgetBounds panelOf(Screen screen) {
    if (screen == null) {
      return null;
    }

    if (screen instanceof AbstractContainerScreen<?> containerScreen) {
      return new WidgetBounds(
          this.containerScreenBounds.left(containerScreen),
          this.containerScreenBounds.top(containerScreen),
          this.containerScreenBounds.width(containerScreen),
          this.containerScreenBounds.height(containerScreen));
    }

    return ScreenPanelFields.panelOf(screen);
  }
}
