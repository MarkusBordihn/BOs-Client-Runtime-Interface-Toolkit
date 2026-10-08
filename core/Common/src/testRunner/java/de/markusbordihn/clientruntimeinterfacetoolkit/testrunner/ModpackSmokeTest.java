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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ContractGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateGuiGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateScreenGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public abstract class ModpackSmokeTest {

  private static final String STABLE_CONTRACT = "stable";

  protected abstract GameClient client();

  @Test
  @DisplayName("The status names the running client")
  protected void statusNamesTheRunningClient() {
    StatusGetResult status = this.client().api().status().get();

    Assertions.assertFalse(status.apiVersion().isBlank(), status.toString());
    Assertions.assertFalse(status.toolkitVersion().isBlank(), status.toString());
    Assertions.assertFalse(status.minecraftVersion().isBlank(), status.toString());
    Assertions.assertFalse(status.loader().isBlank(), status.toString());
    Assertions.assertFalse(status.runtimeProfile().isBlank(), status.toString());
    Assertions.assertFalse(status.capabilities().isEmpty(), status.toString());
  }

  @Test
  @DisplayName("The pack loads without mod loading warnings")
  protected void thePackLoadsWithoutModLoadingWarnings() {
    List<String> warnings = this.client().api().status().get().modLoadingWarnings();

    Assertions.assertTrue(
        warnings.isEmpty(),
        "The loader reported mod loading warnings:\n  " + String.join("\n  ", warnings));
  }

  @Test
  @DisplayName("Every capability carries a version and an environment")
  protected void everyCapabilityCarriesAVersionAndAnEnvironment() {
    List<Capability> capabilities = this.client().api().status().get().capabilities();

    for (Capability capability : capabilities) {
      Assertions.assertFalse(capability.id().isBlank(), capability.toString());
      Assertions.assertFalse(capability.version().isBlank(), capability.toString());
      Assertions.assertFalse(capability.environment().isBlank(), capability.toString());
    }
  }

  @Test
  @DisplayName("The contract describes every capability the status reports")
  protected void contractDescribesEveryCapabilityOfTheStatus() {
    StatusGetResult status = this.client().api().status().get();
    ContractGetResult contract = this.client().api().contract().get();

    Assertions.assertEquals(status.apiVersion(), contract.apiVersion());
    Assertions.assertEquals(STABLE_CONTRACT, contract.stability());
    Assertions.assertFalse(contract.commands().isEmpty(), "The contract lists no command.");
    Assertions.assertTrue(
        contract.capabilities().stream()
            .map(Capability::id)
            .toList()
            .containsAll(status.capabilities().stream().map(Capability::id).toList()),
        "The contract misses a capability the status reports.");
  }

  @Test
  @DisplayName("The screen state reports a window the pack can be seen in")
  protected void screenStateReportsAWindow() {
    StateScreenGetResult state = this.client().api().state().screenGet();

    Assertions.assertTrue(state.available(), state.toString());
    Assertions.assertTrue(state.window().width() > 0L, state.toString());
    Assertions.assertTrue(state.window().height() > 0L, state.toString());
    Assertions.assertTrue(state.window().guiWidth() > 0L, state.toString());
    Assertions.assertTrue(state.window().guiHeight() > 0L, state.toString());
  }

  @Test
  @DisplayName("The screen the pack shows is scannable")
  protected void theShownScreenIsScannable() {
    StateScreenGetResult state = this.client().api().state().screenGet();
    Assumptions.assumeTrue(state.screen().open(), "The client shows no screen to scan.");

    StateGuiGetResult gui = this.client().api().state().guiGet();

    Assertions.assertTrue(gui.available(), gui.toString());
    Assertions.assertFalse(
        gui.widgets().isEmpty(), "A mod of the pack hides every widget of " + state.screen() + ".");
  }

  @Test
  @DisplayName("A screenshot of the pack arrives complete")
  protected void aScreenshotArrivesComplete() {
    Screenshot screenshot = this.client().screenshot();

    Assertions.assertTrue(screenshot.image().width() > 0L, screenshot.toString());
    Assertions.assertTrue(screenshot.image().height() > 0L, screenshot.toString());
    Assertions.assertEquals(
        screenshot.image().byteCount().orElseThrow(),
        screenshot.imageBytes().length,
        screenshot.toString());
  }
}
