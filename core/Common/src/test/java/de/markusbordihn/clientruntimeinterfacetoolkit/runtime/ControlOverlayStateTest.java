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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControlOverlayStateTest {

  private static final long START_MILLIS = 1_000_000L;

  private ControlOverlayState state;

  @BeforeEach
  void setUp() {
    this.state = new ControlOverlayState();
  }

  @Test
  @DisplayName("A disabled overlay never draws anything")
  void disabledOverlayNeverDrawsAnything() {
    this.state.start(RuntimeProfile.OBSERVER, ControlOverlayMode.OFF, ControlAccess.NONE);

    Assertions.assertFalse(this.frame(true, true, START_MILLIS).isVisible());
  }

  @Test
  @DisplayName("A client that can be driven from outside says so while it starts")
  void aDrivableClientAnnouncesItselfAtStart() {
    this.state.start(RuntimeProfile.ATTENDED, ControlOverlayMode.HINT, ControlAccess.FULL);

    ControlOverlayFrame notice = this.frame(false, false, START_MILLIS);

    Assertions.assertEquals(ControlOverlayBanner.CONTROL_ACCESS, notice.banner());
    Assertions.assertEquals(1.0f, notice.opacity());
    Assertions.assertTrue(this.frame(false, false, START_MILLIS + 9_750L).opacity() < 1.0f);
    Assertions.assertFalse(this.frame(false, false, START_MILLIS + 10_000L).isVisible());
  }

  @Test
  @DisplayName("A read only client never claims it can be driven from outside")
  void aReadOnlyClientShowsNoControlAccessNotice() {
    this.state.start(RuntimeProfile.ATTENDED, ControlOverlayMode.HINT, ControlAccess.NONE);

    Assertions.assertFalse(this.frame(false, false, START_MILLIS).isVisible());
  }

  @Test
  @DisplayName("The control access notice reaches a player who switched the overlay off")
  void theControlAccessNoticeIgnoresTheOverlayMode() {
    this.state.start(RuntimeProfile.OBSERVER, ControlOverlayMode.OFF, ControlAccess.FULL);

    Assertions.assertEquals(
        ControlOverlayBanner.CONTROL_ACCESS, this.frame(false, false, START_MILLIS).banner());
    Assertions.assertFalse(this.frame(true, true, START_MILLIS + 10_000L).isVisible());
  }

  @Test
  @DisplayName("The introduction stays hidden until the toolkit drives the client")
  void introductionWaitsForTheToolkitToDriveTheClient() {
    this.state.start(RuntimeProfile.MOVIE, ControlOverlayMode.INTRO, ControlAccess.NONE);

    Assertions.assertFalse(this.frame(false, false, START_MILLIS).isVisible());
    Assertions.assertEquals(
        ControlOverlayBanner.PROFILE, this.frame(true, false, START_MILLIS + 60_000L).banner());
  }

  @Test
  @DisplayName("The introduction names the profile, fades out and is shown only once")
  void introductionNamesTheProfileFadesOutAndIsShownOnce() {
    this.state.start(RuntimeProfile.MOVIE, ControlOverlayMode.INTRO, ControlAccess.NONE);

    ControlOverlayFrame opening = this.frame(true, false, START_MILLIS);
    Assertions.assertEquals(ControlOverlayBanner.PROFILE, opening.banner());
    Assertions.assertEquals(RuntimeProfile.MOVIE, opening.profile());
    Assertions.assertEquals(1.0f, opening.opacity());

    ControlOverlayFrame fading = this.frame(true, false, START_MILLIS + 4_750L);
    Assertions.assertEquals(ControlOverlayBanner.PROFILE, fading.banner());
    Assertions.assertTrue(fading.opacity() > 0.0f && fading.opacity() < 1.0f);

    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 5_000L).isVisible());
    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 5_100L).isVisible());
  }

  @Test
  @DisplayName("The hint asks for a click while the toolkit keeps the mouse free")
  void hintAsksForAClickWhileTheToolkitKeepsTheMouseFree() {
    this.state.start(RuntimeProfile.ATTENDED, ControlOverlayMode.HINT, ControlAccess.NONE);
    this.frame(true, true, START_MILLIS);

    Assertions.assertEquals(
        ControlOverlayBanner.TAKE_CONTROL, this.frame(true, true, START_MILLIS + 5_000L).banner());
    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 5_100L).isVisible());
  }

  @Test
  @DisplayName("The introduction mode never asks for a click")
  void introductionModeNeverAsksForAClick() {
    this.state.start(RuntimeProfile.TEST, ControlOverlayMode.INTRO, ControlAccess.NONE);
    this.frame(true, true, START_MILLIS);

    Assertions.assertFalse(this.frame(true, true, START_MILLIS + 5_000L).isVisible());
  }

  @Test
  @DisplayName("Stopping the toolkit clears the overlay")
  void stoppingTheToolkitClearsTheOverlay() {
    this.state.start(RuntimeProfile.ATTENDED, ControlOverlayMode.HINT, ControlAccess.FULL);
    this.state.stop();

    Assertions.assertFalse(this.frame(true, true, START_MILLIS).isVisible());
  }

  @Test
  @DisplayName("A page asking for access shows its origin and the code a player has to type")
  void aPairingPageShowsItsOriginAndCode() {
    this.state.start(RuntimeProfile.OBSERVER, ControlOverlayMode.OFF, ControlAccess.NONE);

    ControlOverlayFrame notice =
        this.state.frame(
            false,
            false,
            new BrowserAccessNotice("https://overlay.example", "123456", List.of()),
            START_MILLIS);

    Assertions.assertEquals(ControlOverlayBanner.BROWSER_PAIRING, notice.banner());
    Assertions.assertEquals(List.of("https://overlay.example", "123456"), notice.arguments());
    Assertions.assertTrue(notice.isVisible());
  }

  @Test
  @DisplayName("A page that may read the client stays named on screen")
  void aGrantedPageStaysNamedOnScreen() {
    this.state.start(RuntimeProfile.OBSERVER, ControlOverlayMode.OFF, ControlAccess.NONE);

    ControlOverlayFrame notice =
        this.state.frame(
            false,
            false,
            new BrowserAccessNotice(null, null, List.of("https://overlay.example")),
            START_MILLIS + 600_000L);

    Assertions.assertEquals(ControlOverlayBanner.BROWSER_GRANT, notice.banner());
    Assertions.assertEquals(List.of("https://overlay.example"), notice.arguments());
    Assertions.assertTrue(notice.isVisible());
  }

  @Test
  @DisplayName("A new session label replays the introduction and names the label")
  void newSessionLabelReplaysTheIntroduction() {
    this.state.start(RuntimeProfile.TEST, ControlOverlayMode.INTRO, ControlAccess.NONE);
    this.frame(true, false, START_MILLIS);
    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 5_000L).isVisible());

    this.state.showSessionLabel(Optional.of("Easy NPC config-ui"));

    ControlOverlayFrame replayed = this.frame(true, false, START_MILLIS + 6_000L);
    Assertions.assertEquals(ControlOverlayBanner.PROFILE, replayed.banner());
    Assertions.assertEquals(List.of("Easy NPC config-ui"), replayed.arguments());
  }

  @Test
  @DisplayName("The same session label does not replay the introduction")
  void sameSessionLabelDoesNotReplay() {
    this.state.start(RuntimeProfile.TEST, ControlOverlayMode.INTRO, ControlAccess.NONE);
    this.state.showSessionLabel(Optional.of("suite"));
    this.frame(true, false, START_MILLIS);
    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 5_000L).isVisible());

    this.state.showSessionLabel(Optional.of("suite"));

    Assertions.assertFalse(this.frame(true, false, START_MILLIS + 6_000L).isVisible());
  }

  private ControlOverlayFrame frame(
      boolean toolkitDrivesClient, boolean toolkitHoldsMouse, long nowMillis) {
    return this.state.frame(
        toolkitDrivesClient, toolkitHoldsMouse, BrowserAccessNotice.NONE, nowMillis);
  }
}
