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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ToolkitServices;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContractCatalogTest {

  private final ToolkitServices services =
      ToolkitServices.create(ToolkitConfig.DEFAULT, CaptureFixtures::frame);

  private static JsonObject shippedContract() {
    try (InputStream resource = ContractResource.open()) {
      Assertions.assertNotNull(resource, ContractResource.PATH + " is missing from the resources");
      return JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static Set<String> commandNames(JsonObject contract) {
    Set<String> names = new TreeSet<>();
    for (JsonElement command : contract.getAsJsonArray("commands")) {
      names.add(command.getAsJsonObject().get("command").getAsString());
    }

    return names;
  }

  private static Set<String> capabilityIds(JsonObject contract) {
    Set<String> ids = new TreeSet<>();
    for (JsonElement capability : contract.getAsJsonArray("capabilities")) {
      ids.add(capability.getAsJsonObject().get("id").getAsString());
    }

    return ids;
  }

  private static void collectShapeReferences(JsonArray fields, Set<String> references) {
    for (JsonElement field : fields) {
      JsonObject described = field.getAsJsonObject();
      if (described.has("shape")) {
        references.add(described.get("shape").getAsString());
      }
    }
  }

  private static ToolkitServices servicesWith(String key, String value) {
    return ToolkitServices.create(ToolkitConfig.DEFAULT.with(key, value), CaptureFixtures::frame);
  }

  @AfterEach
  void stopServices() {
    this.services.stop();
  }

  @Test
  @DisplayName("The catalog describes exactly the commands the dispatcher knows")
  void catalogDescribesEveryRegisteredCommand() {
    Assertions.assertEquals(
        this.services.commandDispatcher().commands(),
        commandNames(this.services.contractCatalog().document()));
  }

  @Test
  @DisplayName("Every described command names a capability the client offers")
  void everyCommandNamesAnOfferedCapability() {
    JsonObject contract = this.services.contractCatalog().document();
    Set<String> offered = capabilityIds(contract);

    for (JsonElement command : contract.getAsJsonArray("commands")) {
      JsonObject described = command.getAsJsonObject();
      Assertions.assertTrue(
          offered.contains(described.get("capability").getAsString()),
          described.get("command").getAsString());
    }
  }

  @Test
  @DisplayName("Every shape a field refers to is declared in the catalog")
  void everyShapeReferenceIsDeclared() {
    JsonObject contract = this.services.contractCatalog().document();
    JsonObject shapes = contract.getAsJsonObject("shapes");

    Set<String> references = new TreeSet<>();
    for (JsonElement command : contract.getAsJsonArray("commands")) {
      JsonObject described = command.getAsJsonObject();
      collectShapeReferences(described.getAsJsonArray("params"), references);
      collectShapeReferences(described.getAsJsonArray("result"), references);
    }
    for (String shape : shapes.keySet()) {
      collectShapeReferences(shapes.getAsJsonArray(shape), references);
    }

    Set<String> undeclared =
        references.stream().filter(reference -> !shapes.has(reference)).collect(Collectors.toSet());

    Assertions.assertEquals(Set.of(), undeclared);
  }

  @Test
  @DisplayName("The shipped contract resource still matches the generated catalog")
  void shippedContractMatchesTheGeneratedCatalog() {
    Assertions.assertEquals(shippedContract(), this.services.contractCatalog().document());
  }

  @Test
  @DisplayName("The shipped contract resource carries the current api version")
  void shippedContractCarriesTheCurrentApiVersion() {
    Assertions.assertEquals(ApiVersion.CURRENT, shippedContract().get("apiVersion").getAsString());
  }

  @Test
  @DisplayName("A read only client documents no control command")
  void readOnlyClientDocumentsNoControlCommand() {
    ToolkitServices readOnly =
        servicesWith(ToolkitConfig.KEY_CONTROL_ACCESS, ControlAccess.NONE.wireName());
    try {
      JsonObject contract = readOnly.contractCatalog().document();

      Assertions.assertFalse(commandNames(contract).contains(GameCommandRunHandler.COMMAND));
      Assertions.assertEquals(
          ToolkitCapability.OBSERVING.stream()
              .map(Capability::id)
              .collect(Collectors.toCollection(TreeSet::new)),
          capabilityIds(contract));
    } finally {
      readOnly.stop();
    }
  }

  @Test
  @DisplayName("Disabled diagnostics remove the command and the capability alike")
  void disabledDiagnosticsRemoveCommandAndCapability() {
    ToolkitServices withoutDiagnostics =
        servicesWith(ToolkitConfig.KEY_DIAGNOSTICS_ENABLED, "false");
    try {
      JsonObject contract = withoutDiagnostics.contractCatalog().document();

      Assertions.assertFalse(commandNames(contract).contains(DiagnosticsCommandHandler.COMMAND));
      Assertions.assertFalse(
          capabilityIds(contract).contains(ToolkitCapability.DIAGNOSTICS.capability().id()));
    } finally {
      withoutDiagnostics.stop();
    }
  }
}
