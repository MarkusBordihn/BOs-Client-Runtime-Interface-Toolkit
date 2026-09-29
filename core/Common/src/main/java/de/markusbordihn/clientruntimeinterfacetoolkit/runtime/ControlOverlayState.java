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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.BrowserAccessNotice;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayBanner;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.util.List;
import java.util.Optional;

public final class ControlOverlayState {

  private static final long CONTROL_ACCESS_DURATION_MILLIS = 10000L;
  private static final long INTRODUCTION_DURATION_MILLIS = 5000L;
  private static final long FADE_OUT_DURATION_MILLIS = 750L;
  private final BannerTimer controlAccessTimer = new BannerTimer(CONTROL_ACCESS_DURATION_MILLIS);
  private final BannerTimer introductionTimer = new BannerTimer(INTRODUCTION_DURATION_MILLIS);
  private volatile ControlOverlayMode mode = ControlOverlayMode.OFF;
  private volatile RuntimeProfile profile = RuntimeProfile.ATTENDED;
  private volatile ControlAccess controlAccess = ControlAccess.NONE;
  private volatile Optional<String> sessionLabel = Optional.empty();

  public void start(RuntimeProfile profile, ControlOverlayMode mode, ControlAccess controlAccess) {
    this.profile = profile;
    this.mode = mode;
    this.controlAccess = controlAccess;
    this.sessionLabel = Optional.empty();
    this.controlAccessTimer.reset();
    this.introductionTimer.reset();
  }

  public void stop() {
    this.start(RuntimeProfile.ATTENDED, ControlOverlayMode.OFF, ControlAccess.NONE);
  }

  public void showSessionLabel(Optional<String> sessionLabel) {
    if (sessionLabel.equals(this.sessionLabel)) {
      return;
    }

    this.sessionLabel = sessionLabel;
    if (sessionLabel.isPresent()) {
      this.introductionTimer.reset();
    }
  }

  public ControlOverlayFrame frame(
      boolean toolkitDrivesClient,
      boolean toolkitHoldsMouse,
      BrowserAccessNotice browserAccess,
      long nowMillis) {
    ControlOverlayFrame controlAccessNotice = this.controlAccessFrame(nowMillis);
    if (controlAccessNotice.isVisible()) {
      return controlAccessNotice;
    }

    if (browserAccess.hasPairingCode()) {
      return new ControlOverlayFrame(
          ControlOverlayBanner.BROWSER_PAIRING,
          this.profile,
          1.0f,
          List.of(browserAccess.pairingOrigin(), browserAccess.pairingCode()));
    }

    if (browserAccess.hasGrantedOrigins()) {
      return new ControlOverlayFrame(
          ControlOverlayBanner.BROWSER_GRANT,
          this.profile,
          1.0f,
          List.of(String.join(", ", browserAccess.grantedOrigins())));
    }

    if (this.mode == ControlOverlayMode.OFF) {
      return ControlOverlayFrame.NONE;
    }

    ControlOverlayFrame introduction = this.introductionFrame(toolkitDrivesClient, nowMillis);
    if (introduction.isVisible()) {
      return introduction;
    }

    if (this.mode == ControlOverlayMode.HINT && toolkitHoldsMouse) {
      return new ControlOverlayFrame(ControlOverlayBanner.TAKE_CONTROL, this.profile, 1.0f);
    }

    return ControlOverlayFrame.NONE;
  }

  private ControlOverlayFrame controlAccessFrame(long nowMillis) {
    if (this.controlAccess != ControlAccess.FULL) {
      return ControlOverlayFrame.NONE;
    }

    return this.controlAccessTimer.frame(
        ControlOverlayBanner.CONTROL_ACCESS, this.profile, List.of(), nowMillis);
  }

  private ControlOverlayFrame introductionFrame(boolean toolkitDrivesClient, long nowMillis) {
    if (!toolkitDrivesClient) {
      return ControlOverlayFrame.NONE;
    }

    return this.introductionTimer.frame(
        ControlOverlayBanner.PROFILE, this.profile, this.sessionLabel.stream().toList(), nowMillis);
  }

  private static final class BannerTimer {

    private final long durationMillis;
    private volatile boolean started;
    private volatile boolean finished;
    private volatile long startMillis;

    private BannerTimer(long durationMillis) {
      this.durationMillis = durationMillis;
    }

    private void reset() {
      this.started = false;
      this.finished = false;
      this.startMillis = 0L;
    }

    private ControlOverlayFrame frame(
        ControlOverlayBanner banner,
        RuntimeProfile profile,
        List<String> arguments,
        long nowMillis) {
      if (this.finished) {
        return ControlOverlayFrame.NONE;
      }

      if (!this.started) {
        this.started = true;
        this.startMillis = nowMillis;
      }

      long remainingMillis = this.durationMillis - (nowMillis - this.startMillis);
      if (remainingMillis <= 0L) {
        this.finished = true;
        return ControlOverlayFrame.NONE;
      }

      return new ControlOverlayFrame(
          banner, profile, this.fadeOutOpacity(remainingMillis), arguments);
    }

    private float fadeOutOpacity(long remainingMillis) {
      if (remainingMillis >= FADE_OUT_DURATION_MILLIS) {
        return 1.0f;
      }

      return (float) remainingMillis / FADE_OUT_DURATION_MILLIS;
    }
  }
}
