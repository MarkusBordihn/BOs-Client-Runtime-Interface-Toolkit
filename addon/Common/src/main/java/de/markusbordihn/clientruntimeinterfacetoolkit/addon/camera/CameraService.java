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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitLifecycleListener;
import java.util.Objects;

public final class CameraService implements ToolkitLifecycleListener, RunLifecycleListener {

  public static final Capability CAPABILITY =
      new Capability(
          ToolkitAddonExtension.COMMAND_PREFIX + ".camera",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.SINGLEPLAYER,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  private final CameraView view;
  private String ownerSessionId;

  public CameraService(CameraView view) {
    this.view = Objects.requireNonNull(view, "view");
  }

  public CameraView view() {
    return this.view;
  }

  public CameraPlacement placement() {
    return this.view.placement();
  }

  public synchronized void detachOnClientThread(String sessionId, CameraPlacement placement) {
    this.view.detachOnClientThread(placement);
    this.ownerSessionId = sessionId;
  }

  public synchronized boolean release() {
    boolean detached = this.view.placement() != null;
    this.ownerSessionId = null;
    this.view.release();

    return detached;
  }

  @Override
  public synchronized void sessionClosed(String sessionId) {
    if (sessionId.equals(this.ownerSessionId)) {
      this.release();
    }
  }

  @Override
  public void toolkitStopping() {
    this.release();
  }

  @Override
  public synchronized void runEnded(RunDescriptor descriptor, RunStatus status) {
    if (status != RunStatus.PASS && descriptor.sessionId().equals(this.ownerSessionId)) {
      this.release();
    }
  }
}
