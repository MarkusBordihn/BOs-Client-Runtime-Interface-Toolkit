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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CameraClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final double HEIGHT_ABOVE_PLAYER = 12.0d;
  private static final double STRAIGHT_DOWN_DEGREES = 90.0d;
  private static final double UNLOADED_COORDINATE = 1_000_000.5d;

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static Player player() {
    return CLIENT.state().playerGet().player().orElseThrow();
  }

  private static Parameters placementAt(double x, double y, double z) {
    return Parameters.of()
        .with("position", Parameters.of().with("x", x).with("y", y).with("z", z))
        .with("pitch", STRAIGHT_DOWN_DEGREES);
  }

  @AfterEach
  void releaseTheView() {
    if (ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    }
  }

  @Test
  @DisplayName("A detached view shows another picture and leaves the player where it was")
  void aDetachedViewShowsAnotherPicture() {
    assumeInputScenario();
    Player before = player();
    Position standing = before.position();
    byte[] playerView = CLIENT.screenshot().imageBytes();

    JsonValue detached =
        CLIENT.run(
            CameraDetachCommandHandler.COMMAND,
            placementAt(standing.x(), standing.y() + HEIGHT_ABOVE_PLAYER, standing.z()));
    byte[] detachedView = CLIENT.screenshot().imageBytes();
    JsonValue state = CLIENT.run(CameraStateCommandHandler.COMMAND);
    Player during = player();

    Assertions.assertTrue(detached.flag("detached"), detached.toString());
    Assertions.assertTrue(state.flag("detached"), state.toString());
    Assertions.assertEquals(
        standing.y() + HEIGHT_ABOVE_PLAYER, state.get("position").number("y"), 1.0e-6, state.toString());
    Assertions.assertFalse(
        Arrays.equals(playerView, detachedView), "The detached view shows the player's picture.");
    Assertions.assertEquals(before.position(), during.position());
    Assertions.assertEquals(before.rotation(), during.rotation());
  }

  @Test
  @DisplayName("Release returns the view once and the state follows")
  void releaseReturnsTheViewOnce() {
    assumeInputScenario();
    Position standing = player().position();
    CLIENT.run(
        CameraDetachCommandHandler.COMMAND,
        placementAt(standing.x(), standing.y() + HEIGHT_ABOVE_PLAYER, standing.z()));

    JsonValue firstRelease = CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    JsonValue secondRelease = CLIENT.run(CameraReleaseCommandHandler.COMMAND);
    JsonValue state = CLIENT.run(CameraStateCommandHandler.COMMAND);

    Assertions.assertTrue(firstRelease.flag("released"), firstRelease.toString());
    Assertions.assertFalse(secondRelease.flag("released"), secondRelease.toString());
    Assertions.assertFalse(state.flag("detached"), state.toString());
    Assertions.assertTrue(state.find("position").isEmpty(), state.toString());
  }

  @Test
  @DisplayName("A position outside the loaded chunks is refused")
  void aPositionOutsideTheLoadedChunksIsRefused() {
    assumeInputScenario();
    Parameters farAway = placementAt(UNLOADED_COORDINATE, 80.0d, UNLOADED_COORDINATE);

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class,
            () -> CLIENT.run(CameraDetachCommandHandler.COMMAND, farAway));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
    Assertions.assertFalse(
        CLIENT.run(CameraStateCommandHandler.COMMAND).flag("detached"), refused.getMessage());
  }
}
