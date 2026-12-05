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
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingProvidersResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStatus;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RecordingProvidersClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final String PARAMETER_PROVIDER = "provider";

  private static final List<String> STATES =
      List.of(
          RecordingState.IDLE.wireName(),
          RecordingState.ACTIVE.wireName(),
          RecordingState.UNAVAILABLE.wireName());

  private static RecordingProvidersResult providers() {
    return CLIENT.recording().providers();
  }

  private static RecordingSelectResult select(String providerId) {
    return CLIENT.recording().select(Parameters.of(PARAMETER_PROVIDER, providerId));
  }

  @AfterEach
  void leaveTheBuiltInProviderSelected() {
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
  @DisplayName("Without an add-on the toolkit lists only the built-in provider")
  void coreListsOnlyTheBuiltInProvider() {
    RecordingProvidersResult result = providers();

    Assertions.assertEquals(
        List.of(ScreenshotOnlyProvider.PROVIDER_ID),
        result.providers().stream().map(RecordingStatus::provider).toList(),
        result.toString());
  }

  @Test
  @DisplayName("Selecting a provider makes it the one the provider list reports as selected")
  void selectingAProviderIsReportedBack() {
    RecordingSelectResult selected = select(ScreenshotOnlyProvider.PROVIDER_ID);

    Assertions.assertEquals(ScreenshotOnlyProvider.PROVIDER_ID, selected.provider());
    Assertions.assertEquals(
        Optional.of(ScreenshotOnlyProvider.PROVIDER_ID),
        providers().selected(),
        selected.toString());
  }
}
