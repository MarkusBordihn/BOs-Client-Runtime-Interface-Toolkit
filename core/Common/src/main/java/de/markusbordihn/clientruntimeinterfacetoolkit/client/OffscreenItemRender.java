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

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ItemFrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class OffscreenItemRender implements ItemFrameSource {

  private static final float NEAR_PLANE = -1000.0F;
  private static final float FAR_PLANE = 1000.0F;

  private static void renderItem(
      Minecraft minecraft,
      ItemStackRenderState renderState,
      int size,
      GpuTextureView colorView,
      GpuTextureView depthView) {
    PoseStack poseStack = new PoseStack();
    poseStack.translate(size / 2.0F, size / 2.0F, 0.0F);
    poseStack.scale(size, -size, size);
    Lighting.Entry lighting =
        renderState.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT;
    minecraft.gameRenderer.lighting().setupFor(lighting);
    SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
    renderState.submit(
        poseStack, submitNodeStorage, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    try (FeatureRenderDispatcher.PreparedFrame preparedFrame =
            minecraft.gameRenderer.featureRenderDispatcher().prepareFrame(submitNodeStorage);
        RenderPass renderPass =
            RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(
                    () -> "Item capture",
                    RenderPassLayouts.COLOR_DEPTH,
                    colorView,
                    Optional.empty(),
                    depthView,
                    OptionalDouble.empty())) {
      RenderSystem.bindDefaultUniforms(renderPass);
      FeatureRenderDispatcher.renderAllFeatures(renderPass, preparedFrame);
    }
  }

  @Override
  public boolean isRegisteredItem(String item) {
    Identifier itemId = Identifier.tryParse(item);
    return itemId != null && BuiltInRegistries.ITEM.containsKey(itemId);
  }

  @Override
  public CapturedFrame renderItem(String item, int size) {
    Minecraft minecraft = Minecraft.getInstance();
    ItemStackRenderState renderState = new ItemStackRenderState();
    minecraft
        .getItemModelResolver()
        .updateForTopItem(
            renderState,
            new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item))),
            ItemDisplayContext.GUI,
            minecraft.level,
            null,
            0);
    GpuDevice device = RenderSystem.getDevice();
    GpuTexture colorTexture =
        device.createTexture(
            () -> "Item capture texture",
            GpuTexture.USAGE_RENDER_ATTACHMENT
                | GpuTexture.USAGE_COPY_SRC
                | GpuTexture.USAGE_COPY_DST,
            GpuFormat.RGBA8_UNORM,
            size,
            size,
            1,
            1);
    GpuTexture depthTexture =
        device.createTexture(
            () -> "Item capture depth texture",
            GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_DST,
            GpuFormat.D32_FLOAT,
            size,
            size,
            1,
            1);
    try (GpuTextureView colorView = device.createTextureView(colorTexture);
        GpuTextureView depthView = device.createTextureView(depthTexture);
        ProjectionMatrixBuffer projectionBuffer = new ProjectionMatrixBuffer("Item capture")) {
      // 26.2 renders with reversed depth, so the far plane clears to 0 like GuiItemAtlas does.
      device
          .createCommandEncoder()
          .clearColorAndDepthTextures(colorTexture, GuiRenderer.CLEAR_COLOR, depthTexture, 0.0);
      RenderSystem.backupProjectionMatrix();
      try {
        Projection projection = new Projection();
        projection.setupOrtho(NEAR_PLANE, FAR_PLANE, size, size, true);
        RenderSystem.setProjectionMatrix(
            projectionBuffer.getBuffer(projection), ProjectionType.ORTHOGRAPHIC);
        renderItem(minecraft, renderState, size, colorView, depthView);
      } finally {
        RenderSystem.restoreProjectionMatrix();
      }

      NativeImage image = RenderFrameCapture.readTexture(colorTexture, true);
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
      colorTexture.close();
      depthTexture.close();
    }
  }
}
