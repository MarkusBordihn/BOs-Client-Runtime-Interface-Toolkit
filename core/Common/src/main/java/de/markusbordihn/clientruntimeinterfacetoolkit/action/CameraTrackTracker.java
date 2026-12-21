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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerView;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public final class CameraTrackTracker {

  private final Map<String, TrackInProgress> tracksBySession = new LinkedHashMap<>();

  public void start(String sessionId, CameraTrackAction track) {
    this.tracksBySession.put(sessionId, new TrackInProgress(track));
  }

  public void advance() {
    Iterator<TrackInProgress> tracks = this.tracksBySession.values().iterator();
    while (tracks.hasNext()) {
      TrackInProgress track = tracks.next();
      track.elapsedTicks++;
      if (!track.action.endless() && track.elapsedTicks >= track.action.durationTicks()) {
        tracks.remove();
      }
    }
  }

  public void frame(float partialTick, InputGateway gateway, Consumer<InputDelivery> deliver) {
    if (this.tracksBySession.isEmpty()) {
      return;
    }

    Optional<PlayerView> playerView = gateway.playerView(partialTick);
    if (playerView.isEmpty()) {
      return;
    }

    Iterator<TrackInProgress> tracks = this.tracksBySession.values().iterator();
    while (tracks.hasNext()) {
      TrackInProgress track = tracks.next();
      Optional<PositionSnapshot> target = track.targetAt(partialTick, gateway);
      if (target.isEmpty()) {
        tracks.remove();
        continue;
      }

      track.turnTowards(playerView.get(), target.get(), partialTick, deliver);
    }
  }

  public void stop(String sessionId) {
    this.tracksBySession.remove(sessionId);
  }

  public void cancelAll() {
    this.tracksBySession.clear();
  }

  private static final class TrackInProgress {

    private final CameraTrackAction action;
    private int elapsedTicks;
    private double reachedTicks;

    private TrackInProgress(CameraTrackAction action) {
      this.action = action;
    }

    private Optional<PositionSnapshot> targetAt(float partialTick, InputGateway gateway) {
      if (this.action.point() != null) {
        return Optional.of(this.action.point());
      }

      return gateway.entityEyePosition(this.action.entity(), partialTick);
    }

    private void turnTowards(
        PlayerView playerView,
        PositionSnapshot target,
        float partialTick,
        Consumer<InputDelivery> deliver) {
      double ticks = this.elapsedTicks + (double) partialTick;
      double frameTicks = Math.max(0.0d, ticks - this.reachedTicks);
      this.reachedTicks = Math.max(this.reachedTicks, ticks);
      double share =
          this.action.smoothingTicks() == 0
              ? 1.0d
              : 1.0d - Math.exp(-frameTicks / this.action.smoothingTicks());
      if (share <= 0.0d) {
        return;
      }

      PositionSnapshot eye = playerView.eyePosition();
      double yawDelta =
          CameraTurn.normalizedDegrees(
              CameraTurn.yawDegreesTowards(eye, target) - playerView.yawDegrees());
      double pitchDelta = CameraTurn.pitchDegreesTowards(eye, target) - playerView.pitchDegrees();
      deliver.accept(
          new InputDelivery.TurnPlayer(
              CameraTurn.turnUnitsForDegrees(yawDelta * share),
              CameraTurn.turnUnitsForDegrees(pitchDelta * share)));
    }
  }
}
