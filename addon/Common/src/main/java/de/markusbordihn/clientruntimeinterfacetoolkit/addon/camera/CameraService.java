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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ClientTickHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitLifecycleListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CameraService
    implements ToolkitLifecycleListener, RunLifecycleListener, ClientTickHook {

  public static final Capability CAPABILITY =
      new Capability(
          ToolkitAddonExtension.COMMAND_PREFIX + ".camera",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.SINGLEPLAYER,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  static final String REPLACED_BY_FIXED_VIEW = "A fixed view replaced the path.";
  static final String REPLACED_BY_PATH = "Another path replaced it.";
  static final String RELEASED = "The view was returned to the player.";

  private final CameraView view;
  private String ownerSessionId;
  private CameraPathPlayback playback;
  private long lastPathId;

  public CameraService(CameraView view) {
    this.view = Objects.requireNonNull(view, "view");
  }

  private static List<PositionSnapshot> positionsOf(CameraPath path) {
    List<PositionSnapshot> positions = new ArrayList<>();
    path.keyframes().forEach(keyframe -> positions.add(keyframe.position()));
    if (path.lookAt() != null) {
      positions.add(path.lookAt());
    }

    return positions;
  }

  public CameraView view() {
    return this.view;
  }

  public CameraShot shot() {
    return this.view.shot();
  }

  public synchronized CameraPathStatus pathStatus() {
    return this.playback == null ? null : this.playback.status();
  }

  public synchronized void detachOnClientThread(
      String sessionId, CameraPlacement placement, boolean showsPlayer) {
    this.view.showOnClientThread(
        new FixedCameraShot(placement, showsPlayer),
        List.of(new PositionSnapshot(placement.eyeX(), placement.eyeY(), placement.eyeZ())));
    this.cancelPath(REPLACED_BY_FIXED_VIEW);
    this.ownerSessionId = sessionId;
  }

  public synchronized CameraPathStatus playOnClientThread(
      String sessionId, CameraPath path, boolean showsPlayer) {
    CameraPathPlayback started = new CameraPathPlayback(this.lastPathId + 1, path, showsPlayer);
    this.view.showOnClientThread(started, positionsOf(path));
    this.cancelPath(REPLACED_BY_PATH);
    this.lastPathId = started.pathId();
    this.playback = started;
    this.ownerSessionId = sessionId;

    return started.status();
  }

  public CameraKeyframe captureOnClientThread() {
    return this.view.captureOnClientThread();
  }

  public synchronized boolean release() {
    boolean detached = this.view.shot() != null;
    this.cancelPath(RELEASED);
    this.ownerSessionId = null;
    this.view.release();

    return detached;
  }

  @Override
  public synchronized void clientTick() {
    if (this.playback != null && this.playback.isRunning() && this.view.isWorldTicking()) {
      this.playback.advance();
    }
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

  private void cancelPath(String reason) {
    if (this.playback != null) {
      this.playback.end(CameraPathState.CANCELLED, reason);
    }
  }
}
