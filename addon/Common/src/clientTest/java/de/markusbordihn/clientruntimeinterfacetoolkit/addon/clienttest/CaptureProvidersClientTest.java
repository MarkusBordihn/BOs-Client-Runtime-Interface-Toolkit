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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.CaptureStatsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStatus;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CaptureProvidersClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(CaptureProvidersClientTest::sharedConfiguration);

  static final String OBS_PROPERTY = "clientruntime.obs";
  static final String OBS_UNREACHABLE = "unreachable";

  private static final String CONNECTION_REFUSED = "Connection refused";
  private static final long CONNECTION_FAILURE_TIMEOUT_MILLIS = 15_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;

  static GameClientBuilder sharedConfiguration(GameClientBuilder builder) {
    return builder.withAllowedCommands("playsound");
  }

  static Optional<RecordingStatus> statusOf(GameClientExtension client, String providerId) {
    return client.recording().providers().providers().stream()
        .filter(status -> providerId.equals(status.provider()))
        .findFirst();
  }

  @Test
  @DisplayName("The add-on adds OBS next to the built-in provider")
  void addonAddsItsProvider() {
    Assumptions.assumeTrue(System.getProperty(OBS_PROPERTY) != null);

    List<String> providerIds =
        CLIENT.recording().providers().providers().stream().map(RecordingStatus::provider).toList();

    Assertions.assertEquals(
        Set.of(ScreenshotOnlyProvider.PROVIDER_ID, ObsWebSocketProvider.PROVIDER_ID),
        Set.copyOf(providerIds),
        providerIds.toString());
  }

  @Test
  @DisplayName("An unreachable OBS fails on the connect, so the OBS transport has loaded")
  void unreachableObsFailsOnTheConnect() throws InterruptedException {
    Assumptions.assumeTrue(OBS_UNREACHABLE.equals(System.getProperty(OBS_PROPERTY)));

    RecordingStatus status = statusOf(CLIENT, ObsWebSocketProvider.PROVIDER_ID).orElseThrow();
    long deadline = System.currentTimeMillis() + CONNECTION_FAILURE_TIMEOUT_MILLIS;
    while (!status.detail().orElse("").contains(CONNECTION_REFUSED)
        && System.currentTimeMillis() < deadline) {
      Thread.sleep(POLL_INTERVAL_MILLIS);
      status = statusOf(CLIENT, ObsWebSocketProvider.PROVIDER_ID).orElseThrow();
    }

    Assertions.assertEquals(
        RecordingState.UNAVAILABLE.wireName(), status.state(), status.toString());
    Assertions.assertTrue(
        status.detail().orElse("").contains(CONNECTION_REFUSED), status.toString());
  }

  @Test
  @DisplayName("The add-on command answers through the core and names why OBS gives no stats")
  void captureStatsWithoutObsSaysWhy() {
    Assumptions.assumeTrue(OBS_UNREACHABLE.equals(System.getProperty(OBS_PROPERTY)));

    JsonValue stats = CLIENT.run(CaptureStatsCommandHandler.COMMAND);

    Assertions.assertEquals(
        RecordingState.UNAVAILABLE.wireName(), stats.string("state"), stats.toString());
    Assertions.assertFalse(stats.optionalString("detail").orElse("").isBlank(), stats.toString());
    Assertions.assertTrue(stats.has("activeFps"), stats.toString());
    Assertions.assertTrue(stats.find("activeFps").isEmpty(), stats.toString());
  }
}
