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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ReplayModProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingProvidersResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStartResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RecordingProvidersClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_PROVIDER = "provider";
  private static final String PARAMETER_NAME = "name";
  private static final String PARAMETER_STATUS = "status";

  private static final String RUN_NAME = "recording providers";
  private static final String UNKNOWN_PROVIDER = "clientruntimeinterfacetoolkit:nowhere";

  private static final List<String> STATES =
      List.of(
          RecordingState.IDLE.wireName(),
          RecordingState.ACTIVE.wireName(),
          RecordingState.UNAVAILABLE.wireName());

  private static RecordingProvidersResult providers() {
    return CLIENT.recording().providers();
  }

  private static RecordingStatus provider(String providerId) {
    return providers().providers().stream()
        .filter(status -> providerId.equals(status.provider()))
        .findFirst()
        .orElseGet(() -> Assertions.fail("The client knows no recording provider " + providerId));
  }

  private static RecordingSelectResult select(String providerId) {
    return CLIENT.recording().select(Parameters.of(PARAMETER_PROVIDER, providerId));
  }

  @AfterEach
  void leaveTheBuiltInProviderSelected() {
    CLIENT.recording().stop();

    try {
      CLIENT.api().run().end(Parameters.of(PARAMETER_STATUS, RunStatus.PASS.name()));
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }

    select(ScreenshotOnlyProvider.PROVIDER_ID);
  }

  @Test
  @DisplayName("The provider list names the built-in provider and a state for every provider")
  void providerListNamesEveryProviderWithItsState() {
    RecordingProvidersResult result = providers();

    Assertions.assertEquals(ScreenshotOnlyProvider.PROVIDER_ID, result.builtIn());
    Assertions.assertTrue(
        result.providers().stream()
            .map(RecordingStatus::provider)
            .anyMatch(ScreenshotOnlyProvider.PROVIDER_ID::equals),
        result.toString());

    for (RecordingStatus status : result.providers()) {
      Assertions.assertTrue(STATES.contains(status.state()), status.toString());
      Assertions.assertTrue(status.markers() >= 0L, status.toString());
    }
  }

  @Test
  @DisplayName("A provider that cannot record explains itself instead of failing the request")
  void unavailableProviderExplainsItself() {
    for (RecordingStatus status : providers().providers()) {
      if (!RecordingState.UNAVAILABLE.wireName().equals(status.state())) {
        continue;
      }

      Assertions.assertTrue(status.detail().isPresent(), status.toString());
      Assertions.assertFalse(status.detail().orElseThrow().isBlank(), status.toString());
    }
  }

  @Test
  @DisplayName("The ReplayMod provider is listed even when ReplayMod is not installed")
  void replayModProviderIsAlwaysListed() {
    RecordingStatus status = provider(ReplayModProvider.PROVIDER_ID);

    Assertions.assertTrue(STATES.contains(status.state()), status.toString());
  }

  @Test
  @DisplayName("Selecting a provider makes it the one the provider list reports as selected")
  void selectingAProviderIsReportedBack() {
    RecordingSelectResult selected = select(ReplayModProvider.PROVIDER_ID);

    Assertions.assertEquals(ReplayModProvider.PROVIDER_ID, selected.provider());
    Assertions.assertEquals(
        Optional.of(ReplayModProvider.PROVIDER_ID), providers().selected(), selected.toString());
  }

  @Test
  @DisplayName("An unknown provider cannot be selected")
  void unknownProviderCannotBeSelected() {
    CommandFailedException refused =
        Assertions.assertThrows(CommandFailedException.class, () -> select(UNKNOWN_PROVIDER));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.CAPABILITY_UNAVAILABLE),
        refused.errorCode(),
        refused.getMessage());
  }

  @Test
  @DisplayName("A provider cannot be selected while a recording is running")
  void providerCannotBeSelectedDuringARecording() {
    CLIENT.api().run().begin(Parameters.of(PARAMETER_NAME, RUN_NAME));

    RecordingStartResult started =
        CLIENT
            .recording()
            .start(Parameters.of(PARAMETER_PROVIDER, ScreenshotOnlyProvider.PROVIDER_ID));
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> select(ReplayModProvider.PROVIDER_ID));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), refused.errorCode(), refused.getMessage());
  }
}
