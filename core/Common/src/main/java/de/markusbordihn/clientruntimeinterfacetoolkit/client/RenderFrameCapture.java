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
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FramePixels;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class RenderFrameCapture {

  private static final long GPU_COPY_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(5);

  private final ContainerScreenBounds containerScreenBounds;

  public RenderFrameCapture(ContainerScreenBounds containerScreenBounds) {
    this.containerScreenBounds = containerScreenBounds;
  }

  public CapturedFrame capture() {
    Minecraft minecraft = Minecraft.getInstance();
    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
    GpuTexture colorTexture = renderTarget.getColorTexture();
    if (colorTexture == null) {
      throw new IllegalStateException("The main render target has no color texture yet.");
    }

    int width = colorTexture.getWidth(0);
    int height = colorTexture.getHeight(0);
    return new CapturedFrame(
        width,
        height,
        FramePixels.toOpaqueArgbTopDown(readAbgrBottomUp(colorTexture), width, height),
        ScreenStateCapture.captureWindow(minecraft),
        ScreenStateCapture.captureScreen(minecraft),
        this.guiScreenPanel(minecraft));
  }

  private CropRegion guiScreenPanel(Minecraft minecraft) {
    WidgetBounds panel = this.panelOf(minecraft.gui.screen());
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

  static NativeImage readTexture(GpuTexture colorTexture, boolean keepAlpha) {
    int width = colorTexture.getWidth(0);
    int height = colorTexture.getHeight(0);
    int alphaBits = keepAlpha ? 0 : 0xFF000000;
    int[] abgrBottomUp = readAbgrBottomUp(colorTexture);
    NativeImage image = new NativeImage(width, height, false);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        image.setPixelABGR(x, height - y - 1, abgrBottomUp[x + y * width] | alphaBits);
      }
    }
    return image;
  }

  // Screenshot.takeScreenshot only answers through a callback on a later frame since 1.21.5, but
  // the capture has to return the frame it was asked for, so it waits for the copy on a fence.
  private static int[] readAbgrBottomUp(GpuTexture colorTexture) {
    int width = colorTexture.getWidth(0);
    int height = colorTexture.getHeight(0);
    int pixelSize = colorTexture.getFormat().blockSize();
    GpuDevice device = RenderSystem.getDevice();
    CommandEncoder commandEncoder = device.createCommandEncoder();
    try (GpuBuffer buffer =
        device.createBuffer(
            () -> "Frame capture buffer",
            GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
            (long) width * height * pixelSize)) {
      commandEncoder.copyTextureToBuffer(colorTexture, buffer, 0L, () -> {}, 0);
      try (GpuFence fence = commandEncoder.createFence()) {
        // 26.2 GlCommandEncoder.awaitSubmit refuses a fence on work that was not submitted yet.
        commandEncoder.submit();
        if (!fence.awaitCompletion(GPU_COPY_TIMEOUT_NANOS)) {
          throw new IllegalStateException("The GPU did not finish copying the frame in time.");
        }
      }

      int[] abgrBottomUp = new int[width * height];
      try (GpuBufferSlice.MappedView mappedView = buffer.map(true, false)) {
        ByteBuffer data = mappedView.data();
        for (int pixel = 0; pixel < abgrBottomUp.length; pixel++) {
          abgrBottomUp[pixel] = data.getInt(pixel * pixelSize);
        }
      }
      return abgrBottomUp;
    }
  }
}
