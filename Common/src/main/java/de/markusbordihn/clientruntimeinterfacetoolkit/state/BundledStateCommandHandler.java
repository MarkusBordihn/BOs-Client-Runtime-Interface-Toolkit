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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class BundledStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.get";

  private final RuntimeStateService runtimeStateService;
  private final LocalProfileService localProfileService;
  private final CaptureSchedule captureSchedule;
  private final AccessPolicy accessPolicy;

  public BundledStateCommandHandler(
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      AccessPolicy accessPolicy) {
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.localProfileService = Objects.requireNonNull(localProfileService, "localProfileService");
    this.captureSchedule = Objects.requireNonNull(captureSchedule, "captureSchedule");
    this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_BUNDLE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    Set<StateSection> sections;
    try {
      sections = StateSectionParser.parse(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    Optional<ApiError> refusal =
        StateSectionAccess.refusalFor(sections, this.accessPolicy, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }
    if (!sections.contains(StateSection.INVENTORY)) {
      return CommandResult.ok(this.bundle(sections, this.runtimeStateService.latest()));
    }

    this.captureSchedule.markInventoryRead();
    RuntimeSnapshot snapshot = this.runtimeStateService.latest();
    if (snapshot.inventory() != null || !snapshot.playerAvailable()) {
      return CommandResult.ok(this.bundle(sections, snapshot));
    }

    return CommandResult.deferred(
        this.runtimeStateService
            .next()
            .thenApply(published -> CommandResult.ok(this.bundle(sections, published))));
  }

  private JsonObject bundle(Set<StateSection> sections, RuntimeSnapshot snapshot) {
    return StateResponses.bundle(sections, snapshot, this.localProfileService.latest());
  }
}
