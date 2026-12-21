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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraFollow;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMove;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightSample;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTaggedTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class CameraService
    implements ToolkitLifecycleListener, RunLifecycleListener, ClientTickHook {

  public static final Capability CAPABILITY =
      new Capability(
          ToolkitAddonExtension.COMMAND_PREFIX + ".camera",
          "1.1",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.SINGLEPLAYER,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  static final String REPLACED_BY_FIXED_VIEW = "A fixed view replaced the path.";
  static final String REPLACED_BY_FOLLOWING_VIEW = "A following view replaced the path.";
  static final String REPLACED_BY_PATH = "Another path replaced it.";
  static final String RELEASED = "The view was returned to the player.";
  private static final long TAG_LOOKUP_TIMEOUT_SECONDS = 5;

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
    addPointOf(path.lookAt(), positions);

    return positions;
  }

  private static List<PositionSnapshot> positionsOf(
      CameraPlacement placement, CameraTarget lookAt) {
    List<PositionSnapshot> positions = new ArrayList<>();
    positions.add(eyeOf(placement));
    addPointOf(lookAt, positions);

    return positions;
  }

  private static void addPointOf(CameraTarget target, List<PositionSnapshot> positions) {
    if (target instanceof CameraPointTarget pointTarget) {
      positions.add(pointTarget.position());
    }
  }

  private static PositionSnapshot eyeOf(CameraPlacement placement) {
    return new PositionSnapshot(placement.eyeX(), placement.eyeY(), placement.eyeZ());
  }

  public CameraView view() {
    return this.view;
  }

  public CompletableFuture<CameraTarget> resolved(CameraTarget target) {
    if (!(target instanceof CameraTaggedTarget taggedTarget)) {
      return CompletableFuture.completedFuture(target);
    }

    return this.view
        .findEntityTagged(taggedTarget.tag())
        .orTimeout(TAG_LOOKUP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .thenApply(entity -> new CameraEntityTarget(entity, taggedTarget.anchor()));
  }

  public CameraShot shot() {
    return this.view.shot();
  }

  public synchronized CameraPathStatus pathStatus() {
    return this.playback == null ? null : this.playback.status();
  }

  public synchronized void detachOnClientThread(
      String sessionId, CameraPlacement placement, CameraTarget lookAt, boolean showsPlayer) {
    this.view.showOnClientThread(
        new FixedCameraShot(placement, this.trackerOf(lookAt), showsPlayer),
        positionsOf(placement, lookAt));
    this.cancelPath(REPLACED_BY_FIXED_VIEW);
    this.ownerSessionId = sessionId;
  }

  public synchronized void followOnClientThread(
      String sessionId, CameraFollow follow, CameraTarget lookAt, boolean showsPlayer) {
    CameraTargetTracker followed = CameraTargetTracker.of(follow.target(), this.view);
    FollowCameraShot shot =
        new FollowCameraShot(
            follow,
            followed,
            lookAt == null ? followed : this.trackerOf(lookAt),
            showsPlayer,
            this.view);
    this.view.showOnClientThread(shot, positionsOf(shot.lastKnownPlacement(), lookAt));
    this.cancelPath(REPLACED_BY_FOLLOWING_VIEW);
    this.ownerSessionId = sessionId;
  }

  public synchronized CameraPathStatus playOnClientThread(
      String sessionId, CameraPath path, boolean showsPlayer, double shakeStrength) {
    return this.startOnClientThread(
        sessionId, CameraMotion.of(path), positionsOf(path), showsPlayer, shakeStrength);
  }

  public CameraMove moveOnClientThread(CameraMoveRequest request) {
    return CameraMoveDefaults.resolve(
        request,
        this.view.captureOnClientThread().position(),
        CameraTargetTracker.positionOf(request.lookAt(), this.view));
  }

  public CameraKeyframe poseOnClientThread(CameraMove move, double elapsedTicks) {
    CameraPlacement placement =
        CameraMoveSampler.sample(
            move, elapsedTicks, CameraTargetTracker.positionOf(move.lookAt(), this.view));
    return new CameraKeyframe(eyeOf(placement), placement.yawDegrees(), placement.pitchDegrees());
  }

  public synchronized CameraPathStatus playOnClientThread(
      String sessionId, CameraMove move, boolean showsPlayer, double shakeStrength) {
    List<PositionSnapshot> positions = new ArrayList<>();
    positions.add(this.poseOnClientThread(move, 0.0d).position());
    positions.add(this.poseOnClientThread(move, move.totalTicks()).position());
    addPointOf(move.lookAt(), positions);

    return this.startOnClientThread(
        sessionId, CameraMotion.of(move), positions, showsPlayer, shakeStrength);
  }

  private CameraPathStatus startOnClientThread(
      String sessionId,
      CameraMotion motion,
      List<PositionSnapshot> requiredPositions,
      boolean showsPlayer,
      double shakeStrength) {
    CameraPathPlayback started =
        new CameraPathPlayback(
            this.lastPathId + 1,
            motion,
            this.trackerOf(motion.lookAt()),
            showsPlayer,
            shakeStrength);
    this.view.showOnClientThread(started, requiredPositions);
    this.cancelPath(REPLACED_BY_PATH);
    this.lastPathId = started.pathId();
    this.playback = started;
    this.ownerSessionId = sessionId;

    return started.status();
  }

  public List<CameraSightSample> checkOnClientThread(CameraPath path, int samples) {
    PositionSnapshot target = CameraTargetTracker.positionOf(path.lookAt(), this.view);
    List<CameraSightSample> sightSamples = new ArrayList<>(samples);
    for (int i = 0; i < samples; i++) {
      double tick = path.holdBeforeTicks() + (double) path.durationTicks() * i / (samples - 1);
      PositionSnapshot eye = eyeOf(CameraPathSampler.sample(path, tick, target));
      sightSamples.add(
          new CameraSightSample(tick, eye, this.view.blocksBetweenOnClientThread(eye, target)));
    }

    return sightSamples;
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
    if (!this.view.isWorldTicking()) {
      return;
    }

    if (this.playback != null && this.playback.isRunning()) {
      this.playback.advance();
    }
    CameraShot shot = this.view.shot();
    if (shot != null) {
      shot.tick(this.view);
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

  private CameraTargetTracker trackerOf(CameraTarget target) {
    return target == null ? null : CameraTargetTracker.of(target, this.view);
  }

  private void cancelPath(String reason) {
    if (this.playback != null) {
      this.playback.end(CameraPathState.CANCELLED, reason);
    }
  }
}
