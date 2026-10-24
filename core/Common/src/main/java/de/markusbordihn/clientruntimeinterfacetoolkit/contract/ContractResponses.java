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
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ExtensionEventDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ObjectShape;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class ContractResponses {

  public static final List<ApiErrorCode> COMMON_ERRORS =
      List.of(
          ApiErrorCode.UNAUTHORIZED,
          ApiErrorCode.RATE_LIMITED,
          ApiErrorCode.UNKNOWN_COMMAND,
          ApiErrorCode.POLICY_DENIED,
          ApiErrorCode.CAPABILITY_UNAVAILABLE,
          ApiErrorCode.INTERNAL);

  private static final List<CommandAvailability> DEFAULT_AVAILABILITY =
      List.of(CommandAvailability.ANY);

  private ContractResponses() {}

  public static JsonObject contract(
      List<CommandDescriptor> commands, List<CapabilityDescriptor> capabilities) {
    return contract(commands, capabilities, List.of());
  }

  public static JsonObject contract(
      List<CommandDescriptor> commands,
      List<CapabilityDescriptor> capabilities,
      List<ExtensionEventDescriptor> extensionEvents) {
    JsonObject contract = new JsonObject();
    contract.addProperty("apiVersion", ApiVersion.CURRENT);
    contract.addProperty("stability", ApiVersion.DOCUMENT_STABILITY.wireName());
    contract.add("conventions", describeConventions());
    contract.add("commonErrors", describeCodes(COMMON_ERRORS));
    contract.add("commands", describeCommands(commands));
    contract.add("events", describeEvents(extensionEvents));
    contract.add("errors", describeErrors());
    contract.add("capabilities", describeCapabilities(capabilities));
    contract.add("shapes", describeShapes());
    contract.add("stateSections", describeStateSections());
    return contract;
  }

  private static JsonObject describeConventions() {
    JsonObject described = new JsonObject();
    described.add("commandAvailability", describeAvailability(DEFAULT_AVAILABILITY));
    described.addProperty("fieldOptional", false);
    described.addProperty("fieldNullable", false);
    described.addProperty("contributedBy", Contributor.CORE.wireName());
    return described;
  }

  private static JsonArray describeCodes(List<ApiErrorCode> codes) {
    JsonArray described = new JsonArray();
    for (String code : sortedNames(codes)) {
      described.add(code);
    }

    return described;
  }

  private static Set<String> sortedNames(Collection<ApiErrorCode> codes) {
    Set<String> names = new TreeSet<>();
    for (ApiErrorCode code : codes) {
      names.add(code.name());
    }

    return names;
  }

  private static JsonObject describeStateSections() {
    JsonObject described = new JsonObject();
    for (StateSection section : StateSection.values()) {
      JsonArray resultKeys = new JsonArray();
      section.resultKeys().forEach(key -> resultKeys.add(key.wireName()));
      described.add(section.wireName(), resultKeys);
    }

    return described;
  }

  private static JsonArray describeCommands(List<CommandDescriptor> commands) {
    JsonArray described = new JsonArray();
    for (CommandDescriptor descriptor : commands) {
      described.add(describeCommand(descriptor));
    }

    return described;
  }

  private static JsonObject describeCommand(CommandDescriptor descriptor) {
    CommandContract contract = descriptor.contract();

    JsonObject described = new JsonObject();
    described.addProperty("command", contract.command());
    described.addProperty("summary", contract.summary());
    described.addProperty("capability", descriptor.capability().id());
    if (!contract.availability().equals(DEFAULT_AVAILABILITY)) {
      described.add("availability", describeAvailability(contract.availability()));
    }
    described.add("params", describeFields(contract.params()));
    described.add("result", describeFields(contract.result()));
    if (!contract.errors().isEmpty()) {
      described.add("errors", describeCodes(contract.errors()));
    }
    addContributor(described, descriptor.contributor());

    return described;
  }

  private static void addContributor(JsonObject described, Contributor contributor) {
    if (!contributor.equals(Contributor.CORE)) {
      described.addProperty("contributedBy", contributor.wireName());
    }
  }

  private static JsonArray describeAvailability(List<CommandAvailability> availability) {
    JsonArray described = new JsonArray();
    for (CommandAvailability entry : availability) {
      described.add(entry.wireName());
    }

    return described;
  }

  private static JsonArray describeFields(List<FieldContract> fields) {
    JsonArray described = new JsonArray();
    for (FieldContract field : fields) {
      described.add(describeField(field));
    }

    return described;
  }

  private static JsonObject describeField(FieldContract field) {
    JsonObject described = new JsonObject();
    described.addProperty("name", field.name());
    described.addProperty("type", field.type().wireName());
    if (field.itemType() != null) {
      described.addProperty("itemType", field.itemType().wireName());
    }
    if (field.shape() != null) {
      described.addProperty("shape", field.shape().wireName());
    }
    if (!field.required()) {
      described.addProperty("optional", true);
    }
    if (field.nullable()) {
      described.addProperty("nullable", true);
    }
    if (!field.allowedValues().isEmpty()) {
      JsonArray allowed = new JsonArray();
      for (String value : field.allowedValues()) {
        allowed.add(value);
      }
      described.add("allowedValues", allowed);
    }
    if (field.notes() != null) {
      described.addProperty("notes", field.notes());
    }

    return described;
  }

  private static JsonArray describeEvents(List<ExtensionEventDescriptor> extensionEvents) {
    JsonArray described = new JsonArray();
    for (EventName event : EventName.values()) {
      JsonObject entry = new JsonObject();
      entry.addProperty("name", event.wireName());
      entry.addProperty("summary", EventContracts.summary(event));
      entry.addProperty("family", event.family().wireName());
      described.add(entry);
    }
    for (ExtensionEventDescriptor extensionEvent : extensionEvents) {
      JsonObject entry = new JsonObject();
      entry.addProperty("name", extensionEvent.name());
      entry.addProperty("family", EventFamily.EXTENSION.wireName());
      addContributor(entry, extensionEvent.contributor());
      described.add(entry);
    }

    return described;
  }

  private static JsonArray describeErrors() {
    JsonArray described = new JsonArray();
    for (ApiErrorCode code : ApiErrorCode.values()) {
      JsonObject entry = new JsonObject();
      entry.addProperty("code", code.name());
      entry.addProperty("summary", ErrorContracts.summary(code));
      entry.addProperty("httpStatus", code.httpStatus());
      ObjectShape dataShape = ErrorContracts.dataShape(code);
      if (dataShape != null) {
        entry.addProperty("dataShape", dataShape.name().wireName());
      }
      described.add(entry);
    }

    return described;
  }

  private static JsonArray describeCapabilities(List<CapabilityDescriptor> capabilities) {
    JsonArray described = new JsonArray();
    for (CapabilityDescriptor descriptor : capabilities) {
      Capability capability = descriptor.capability();
      JsonObject entry = new JsonObject();
      entry.addProperty("id", capability.id());
      entry.addProperty("version", capability.version());
      entry.addProperty("stability", capability.stability().wireName());
      entry.addProperty("environment", capability.environment().name());
      entry.addProperty("scope", capability.scope().name());
      entry.addProperty("source", capability.source().wireName());
      addContributor(entry, descriptor.contributor());
      described.add(entry);
    }

    return described;
  }

  private static JsonObject describeShapes() {
    JsonObject described = new JsonObject();
    for (ObjectShape shape : ContractShapes.ALL) {
      described.add(shape.name().wireName(), describeFields(shape.fields()));
    }

    return described;
  }
}
