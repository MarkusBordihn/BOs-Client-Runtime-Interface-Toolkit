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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ShapeName;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ToolkitServices;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertionResponses;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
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

  private static JsonObject errorEntry(JsonObject contract, ApiErrorCode code) {
    for (JsonElement error : contract.getAsJsonArray("errors")) {
      JsonObject described = error.getAsJsonObject();
      if (code.name().equals(described.get("code").getAsString())) {
        return described;
      }
    }

    return Assertions.fail(code.name() + " is missing from the catalog");
  }

  private static void assertMatchesShape(JsonObject shapes, String shape, JsonObject value) {
    JsonArray fields = shapes.getAsJsonArray(shape);

    Set<String> names = new TreeSet<>();
    for (JsonElement field : fields) {
      names.add(field.getAsJsonObject().get("name").getAsString());
    }
    Assertions.assertEquals(names, new TreeSet<>(value.keySet()), shape);

    for (JsonElement field : fields) {
      JsonObject described = field.getAsJsonObject();
      assertMatchesField(shapes, described, value.get(described.get("name").getAsString()));
    }
  }

  private static void assertMatchesField(JsonObject shapes, JsonObject field, JsonElement value) {
    if ("array".equals(field.get("type").getAsString())) {
      for (JsonElement item : value.getAsJsonArray()) {
        assertMatchesType(shapes, field, field.get("itemType").getAsString(), item);
      }

      return;
    }

    assertMatchesType(shapes, field, field.get("type").getAsString(), value);
  }

  private static void assertMatchesType(
      JsonObject shapes, JsonObject field, String type, JsonElement value) {
    String name = field.get("name").getAsString();
    switch (type) {
      case "boolean" -> Assertions.assertTrue(value.getAsJsonPrimitive().isBoolean(), name);
      case "integer", "number" ->
          Assertions.assertTrue(value.getAsJsonPrimitive().isNumber(), name);
      case "string" -> Assertions.assertTrue(value.getAsJsonPrimitive().isString(), name);
      case "object" ->
          assertMatchesShape(shapes, field.get("shape").getAsString(), value.getAsJsonObject());
      default -> Assertions.fail(name + " is described as " + type);
    }
  }

  private static ToolkitServices servicesWith(ConfigKey key, String value) {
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
    for (JsonElement error : contract.getAsJsonArray("errors")) {
      JsonObject described = error.getAsJsonObject();
      if (described.has("dataShape")) {
        references.add(described.get("dataShape").getAsString());
      }
    }

    Set<String> undeclared =
        references.stream().filter(reference -> !shapes.has(reference)).collect(Collectors.toSet());

    Assertions.assertEquals(Set.of(), undeclared);
  }

  @Test
  @DisplayName("Every declared shape reaches the catalog")
  void everyDeclaredShapeReachesTheCatalog() {
    Set<String> declared = new TreeSet<>();
    for (ShapeName shape : ShapeName.values()) {
      declared.add(shape.wireName());
    }

    Assertions.assertEquals(
        declared, this.services.contractCatalog().document().getAsJsonObject("shapes").keySet());
  }

  @Test
  @DisplayName("The described error payload matches what a failed assertion sends")
  void describedErrorPayloadMatchesTheFailedAssertion() {
    JsonObject contract = this.services.contractCatalog().document();
    String dataShape =
        errorEntry(contract, ApiErrorCode.ASSERTION_FAILED).get("dataShape").getAsString();

    ApiError error =
        AssertionResponses.failed(
            7L,
            true,
            List.of(
                new ConditionOutcome("screen", "minecraft:title", "none", false),
                new ConditionOutcome("playerAvailable", "true", "true", true)));

    assertMatchesShape(contract.getAsJsonObject("shapes"), dataShape, error.data());
  }

  @Test
  @DisplayName("The described error payload matches what a spent request budget sends")
  void describedErrorPayloadMatchesTheSpentRequestBudget() {
    JsonObject contract = this.services.contractCatalog().document();
    String dataShape =
        errorEntry(contract, ApiErrorCode.RATE_LIMITED).get("dataShape").getAsString();
    RequestRateLimiter limiter = new RequestRateLimiter(1, 1);
    limiter.tryAcquire();

    assertMatchesShape(contract.getAsJsonObject("shapes"), dataShape, limiter.exceeded().data());
  }

  @Test
  @DisplayName("Only the errors with a structured payload name a data shape")
  void onlyErrorsWithAPayloadNameADataShape() {
    JsonObject contract = this.services.contractCatalog().document();

    Set<String> carryingData = new TreeSet<>();
    for (JsonElement error : contract.getAsJsonArray("errors")) {
      JsonObject described = error.getAsJsonObject();
      if (described.has("dataShape")) {
        carryingData.add(described.get("code").getAsString());
      }
    }

    Assertions.assertEquals(
        Set.of(ApiErrorCode.ASSERTION_FAILED.name(), ApiErrorCode.RATE_LIMITED.name()),
        carryingData);
  }

  @Test
  @DisplayName("A named capability describes its own commands only")
  void namedCapabilityDescribesItsOwnCommands() {
    String capabilityId = ToolkitCapability.STATE_GUI.capability().id();
    JsonObject contract = this.services.contractCatalog().document(capabilityId);

    Assertions.assertEquals(Set.of(capabilityId), capabilityIds(contract));
    Assertions.assertEquals(Set.of(GuiStateCommandHandler.COMMAND), commandNames(contract));
    Assertions.assertEquals(ApiVersion.CURRENT, contract.get("apiVersion").getAsString());
    Assertions.assertEquals(
        this.services.contractCatalog().document().getAsJsonObject("shapes"),
        contract.getAsJsonObject("shapes"));
  }

  @Test
  @DisplayName("A capability the client does not offer is refused")
  void unknownCapabilityIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> this.services.contractCatalog().document("state.nothing"));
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
        servicesWith(ConfigKey.CONTROL_ACCESS, ControlAccess.NONE.wireName());
    try {
      JsonObject contract = readOnly.contractCatalog().document();

      Assertions.assertFalse(commandNames(contract).contains(GameCommandRunCommandHandler.COMMAND));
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
    ToolkitServices withoutDiagnostics = servicesWith(ConfigKey.DIAGNOSTICS_ENABLED, "false");
    try {
      JsonObject contract = withoutDiagnostics.contractCatalog().document();

      Assertions.assertFalse(
          commandNames(contract).contains(CommandContracts.DIAGNOSTICS.command()));
      Assertions.assertFalse(
          capabilityIds(contract).contains(ToolkitCapability.DIAGNOSTICS.capability().id()));
    } finally {
      withoutDiagnostics.stop();
    }
  }
}
