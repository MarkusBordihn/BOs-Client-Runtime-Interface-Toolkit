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

import de.markusbordihn.clientruntimeinterfacetoolkit.client.ClientEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// GameRenderer.render draws the HUD behind an open screen even with hideGui set.
@Mixin(Gui.class)
public class GuiMixin {

  @Inject(method = "render", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRender(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipGuiRender()) {
      callbackInfo.cancel();
    }
  }

  @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderCrosshair(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipCrosshairRender()) {
      callbackInfo.cancel();
    }
  }

  @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderItemHotbar(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderPlayerHealth", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderPlayerHealth(
      GuiGraphics guiGraphics, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderVehicleHealth", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderVehicleHealth(
      GuiGraphics guiGraphics, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderJumpMeter", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderJumpMeter(
      PlayerRideableJumping rideableJumping,
      GuiGraphics guiGraphics,
      int x,
      CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderExperienceBar(
      GuiGraphics guiGraphics, int x, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderExperienceLevel(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderSelectedItemName(
      GuiGraphics guiGraphics, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderEffects(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    this.clientruntimeinterfacetoolkit$skipHud(callbackInfo);
  }

  @Inject(method = "renderSavingIndicator", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderSavingIndicator(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipAutosaveIndicatorRender()) {
      callbackInfo.cancel();
    }
  }

  @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onDisplayScoreboardSidebar(
      GuiGraphics guiGraphics, Objective objective, CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipScoreboardRender()) {
      callbackInfo.cancel();
    }
  }

  @Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
  private void clientruntimeinterfacetoolkit$onRenderOverlayMessage(
      GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipActionBarRender()) {
      callbackInfo.cancel();
    }
  }

  private void clientruntimeinterfacetoolkit$skipHud(CallbackInfo callbackInfo) {
    if (ClientEvents.shouldSkipHudRender()) {
      callbackInfo.cancel();
    }
  }
}
