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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ExtensionEventDescriptor;
import java.util.List;
import java.util.Objects;

public final class ContractCatalog {

  private final CommandDispatcher commandDispatcher;
  private final CapabilityRegistry capabilityRegistry;
  private final List<ExtensionEventDescriptor> extensionEvents;
  private volatile JsonObject documentAfterRegistration;

  public ContractCatalog(
      CommandDispatcher commandDispatcher,
      CapabilityRegistry capabilityRegistry,
      List<ExtensionEventDescriptor> extensionEvents) {
    this.commandDispatcher = Objects.requireNonNull(commandDispatcher, "commandDispatcher");
    this.capabilityRegistry = Objects.requireNonNull(capabilityRegistry, "capabilityRegistry");
    this.extensionEvents = List.copyOf(extensionEvents);
  }

  public JsonObject document() {
    JsonObject current = this.documentAfterRegistration;
    if (current == null) {
      synchronized (this) {
        current = this.documentAfterRegistration;
        if (current == null) {
          current =
              ContractResponses.contract(
                  this.commandDispatcher.describe(),
                  this.capabilityRegistry.describe(),
                  this.extensionEvents);
          this.documentAfterRegistration = current;
        }
      }
    }

    return current.deepCopy();
  }

  public JsonObject document(String capabilityId) {
    if (capabilityId == null) {
      return this.document();
    }

    CapabilityDescriptor capability =
        this.capabilityRegistry.describe().stream()
            .filter(descriptor -> descriptor.capability().id().equals(capabilityId))
            .findFirst()
            .orElseThrow(
                () ->
                    new InvalidParameterException(
                        "This client does not offer the capability " + capabilityId + "."));

    List<CommandDescriptor> commands =
        this.commandDispatcher.describe().stream()
            .filter(descriptor -> capability.capability().equals(descriptor.capability()))
            .toList();

    return ContractResponses.contract(commands, List.of(capability));
  }
}
