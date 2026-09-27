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

package de.markusbordihn.clientruntimeinterfacetoolkit.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import de.markusbordihn.clientruntimeinterfacetoolkit.client.ClientEvents;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

  @Inject(
      method =
          "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V",
      at = @At("TAIL"))
  private static void clientruntimeinterfacetoolkit$onSetupFog(
      Camera camera,
      FogRenderer.FogMode fogMode,
      float farPlaneDistance,
      boolean thickFog,
      float partialTick,
      CallbackInfo callbackInfo) {
    FogOverride fogOverride = ClientEvents.fogOverride();
    if (!fogOverride.suppressed()) {
      return;
    }

    RenderSystem.setShaderFogStart(fogOverride.nearPlaneDistance());
    RenderSystem.setShaderFogEnd(fogOverride.farPlaneDistance());
  }
}
