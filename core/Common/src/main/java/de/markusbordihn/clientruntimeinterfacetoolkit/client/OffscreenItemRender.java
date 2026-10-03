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

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ItemFrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class OffscreenItemRender implements ItemFrameSource {

  private static final float ITEM_UNITS = 16.0F;
  private static final float NEAR_PLANE = 1000.0F;
  private static final float FAR_PLANE = 21000.0F;
  private static final float CAMERA_DEPTH = -11000.0F;

  private static NativeImage readColor(TextureTarget target, int size) {
    NativeImage image = new NativeImage(size, size, false);
    RenderSystem.bindTexture(target.getColorTextureId());
    // Screenshot.takeScreenshot passes skipAlpha=true, which would fill the transparent background.
    image.downloadTexture(0, false);
    image.flipY();
    return image;
  }

  @Override
  public boolean isRegisteredItem(String item) {
    ResourceLocation location = ResourceLocation.tryParse(item);
    return location != null && BuiltInRegistries.ITEM.containsKey(location);
  }

  @Override
  public CapturedFrame renderItem(String item, int size) {
    Minecraft minecraft = Minecraft.getInstance();
    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(item)));
    TextureTarget target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
    PoseStack modelViewStack = RenderSystem.getModelViewStack();
    RenderSystem.backupProjectionMatrix();
    modelViewStack.pushPose();
    try {
      target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      RenderSystem.setProjectionMatrix(
          new Matrix4f().setOrtho(0.0F, ITEM_UNITS, ITEM_UNITS, 0.0F, NEAR_PLANE, FAR_PLANE),
          VertexSorting.ORTHOGRAPHIC_Z);
      modelViewStack.setIdentity();
      modelViewStack.translate(0.0F, 0.0F, CAMERA_DEPTH);
      RenderSystem.applyModelViewMatrix();
      RenderSystem.enableDepthTest();
      Lighting.setupFor3DItems();

      new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource()).renderItem(stack, 0, 0);

      NativeImage image = readColor(target, size);
      try {
        return new CapturedFrame(
            size,
            size,
            image.makePixelArray(),
            ScreenStateCapture.captureWindow(minecraft),
            ScreenStateCapture.captureScreen(minecraft));
      } finally {
        image.close();
      }
    } finally {
      modelViewStack.popPose();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.restoreProjectionMatrix();
      minecraft.getMainRenderTarget().bindWrite(true);
      target.destroyBuffers();
    }
  }
}
