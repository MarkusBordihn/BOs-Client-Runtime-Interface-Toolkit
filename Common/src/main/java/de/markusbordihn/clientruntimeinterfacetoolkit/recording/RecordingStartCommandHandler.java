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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandParams;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import java.util.Objects;

public final class RecordingStartCommandHandler implements CommandHandler {

  public static final String COMMAND = "recording.start";

  static final int MAXIMUM_PROVIDER_LENGTH = 64;

  private static final String PARAM_PROVIDER = "provider";

  private final RecordingRegistry recordingRegistry;
  private final RunService runService;

  public RecordingStartCommandHandler(RecordingRegistry recordingRegistry, RunService runService) {
    this.recordingRegistry = Objects.requireNonNull(recordingRegistry, "recordingRegistry");
    this.runService = Objects.requireNonNull(runService, "runService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RECORDING.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    String providerId;
    try {
      providerId = CommandParams.optionalText(params, PARAM_PROVIDER, MAXIMUM_PROVIDER_LENGTH);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    if (providerId != null && !this.recordingRegistry.knows(providerId)) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("recording provider " + providerId));
    }

    RunDescriptor descriptor = this.runService.activeRun(context.session().id());
    if (descriptor == null) {
      return CommandResult.failed(RunService.noActiveRun());
    }

    RecordingStatus status = this.recordingRegistry.start(providerId, descriptor);

    return CommandResult.ok(
        RecordingResponses.started(
            status, descriptor.runId(), this.recordingRegistry.providerIds()));
  }
}
