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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.client;

import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;

public final class CameraRenderEventHandler {

  private final MinecraftCameraView cameraView;

  private CameraRenderEventHandler(MinecraftCameraView cameraView) {
    this.cameraView = cameraView;
  }

  public static void register(MinecraftCameraView cameraView) {
    CameraRenderEventHandler handler = new CameraRenderEventHandler(cameraView);
    NeoForge.EVENT_BUS.addListener(handler::onRenderPlayer);
    NeoForge.EVENT_BUS.addListener(handler::onRenderNameTag);
  }

  // NeoForge draws the shadow after this event, so a hidden player still casts it.
  private void onRenderPlayer(RenderPlayerEvent.Pre event) {
    if (this.cameraView.hidesFromView(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  private void onRenderNameTag(RenderNameTagEvent event) {
    if (this.cameraView.hidesNameTagOf(event.getEntity())) {
      event.setCanRender(TriState.FALSE);
    }
  }
}
