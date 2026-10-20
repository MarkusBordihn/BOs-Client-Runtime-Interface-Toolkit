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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.client.MinecraftCameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtensions;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;

public class ClientRuntimeInterfaceToolkitAddonClient {

  private final MinecraftCameraView cameraView = new MinecraftCameraView(false);

  public ClientRuntimeInterfaceToolkitAddonClient() {
    ToolkitExtensions.INSTANCE.register(new ToolkitAddonExtension(this.cameraView));
    RenderHandEvent.BUS.addListener(this::onRenderHand);
    // Forge 65 has no event after the level extraction; this one fires between it and the render.
    ViewportEvent.ComputeCameraAngles.BUS.addListener(event -> this.cameraView.levelExtracted());
  }

  private boolean onRenderHand(RenderHandEvent event) {
    return this.cameraView.hidesHand();
  }
}
