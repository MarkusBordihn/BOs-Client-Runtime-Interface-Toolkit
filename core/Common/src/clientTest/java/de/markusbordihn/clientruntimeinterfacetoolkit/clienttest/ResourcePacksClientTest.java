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

import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ResourcesApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcePack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesPacksGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesPacksSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ResourcesReloadResult;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ResourcePacksClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final String PARAMETER_PACKS = "packs";
  private static final String VANILLA_PACK = "vanilla";
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);

  @BeforeAll
  static void awaitTheScenarioWorld() {
    if (ClientScenarios.isRequested()) {
      CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    }
  }

  private static ResourcesApi resources() {
    return CLIENT.api().resources();
  }

  private static Set<String> packIdsOf(List<ResourcePack> packs) {
    return packs.stream().map(ResourcePack::id).collect(Collectors.toSet());
  }

  @Test
  @DisplayName("The pack listing selects the vanilla pack and only packs it lists")
  void packListingSelectsOnlyListedPacks() {
    ResourcesPacksGetResult listing = resources().packsGet();
    Set<String> listed = packIdsOf(listing.packs());

    Assertions.assertTrue(listing.selected().contains(VANILLA_PACK), listing.toString());
    Assertions.assertTrue(listed.containsAll(listing.selected()), listing.toString());
  }

  @Test
  @DisplayName("Selecting the current packs again keeps the selection and its order")
  void selectingTheCurrentPacksKeepsTheSelection() {
    List<String> selected = resources().packsGet().selected();

    ResourcesPacksSelectResult result =
        resources().packsSelect(Parameters.EMPTY.withStrings(PARAMETER_PACKS, selected));

    Assertions.assertEquals(selected, result.selected(), result.toString());
  }

  @Test
  @DisplayName("A resource reload keeps the selected packs")
  void reloadKeepsTheSelectedPacks() {
    List<String> selected = resources().packsGet().selected();

    ResourcesReloadResult result = resources().reload();

    Assertions.assertEquals(selected, result.selected(), result.toString());
  }
}
