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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

public final class RenderFrameCapture {

  private static final long GPU_COPY_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(5);

  private RenderFrameCapture() {}

  public static CapturedFrame capture() {
    Minecraft minecraft = Minecraft.getInstance();
    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
    NativeImage image = readColorTexture(renderTarget);
    try {
      return new CapturedFrame(
          renderTarget.width,
          renderTarget.height,
          image.makePixelArray(),
          ScreenStateCapture.captureWindow(minecraft),
          ScreenStateCapture.captureScreen(minecraft));
    } finally {
      image.close();
    }
  }

  private static NativeImage readColorTexture(RenderTarget renderTarget) {
    GpuTexture colorTexture = renderTarget.getColorTexture();
    if (colorTexture == null) {
      throw new IllegalStateException("The main render target has no color texture yet.");
    }

    return readTexture(colorTexture, false);
  }

  // Screenshot.takeScreenshot only answers through a callback on a later frame since 1.21.5, but
  // the capture has to return the frame it was asked for, so it waits for the copy on a fence.
  static NativeImage readTexture(GpuTexture colorTexture, boolean keepAlpha) {
    int width = colorTexture.getWidth(0);
    int height = colorTexture.getHeight(0);
    int alphaBits = keepAlpha ? 0 : 0xFF000000;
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

      NativeImage image = new NativeImage(width, height, false);
      try (GpuBufferSlice.MappedView mappedView = buffer.map(true, false)) {
        for (int y = 0; y < height; y++) {
          for (int x = 0; x < width; x++) {
            int color = mappedView.data().getInt((x + y * width) * pixelSize);
            image.setPixelABGR(x, height - y - 1, color | alphaBits);
          }
        }
      }
      return image;
    }
  }
}
