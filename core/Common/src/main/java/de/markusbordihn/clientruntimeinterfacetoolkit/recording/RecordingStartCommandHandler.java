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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplay;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import java.util.Objects;

public final class RecordingStartCommandHandler implements CommandHandler {

  public static final String COMMAND = "recording.start";

  static final int MAXIMUM_PROVIDER_LENGTH = 64;

  private static final String PARAM_PROVIDER = "provider";
  private static final String PARAM_PRESET = "preset";

  private final RecordingRegistry recordingRegistry;
  private final RunService runService;
  private final RecordingDisplayService recordingDisplayService;
  private final RecordingPreset configuredPreset;

  public RecordingStartCommandHandler(
      RecordingRegistry recordingRegistry,
      RunService runService,
      RecordingDisplayService recordingDisplayService,
      RecordingPreset configuredPreset) {
    this.recordingRegistry = Objects.requireNonNull(recordingRegistry, "recordingRegistry");
    this.runService = Objects.requireNonNull(runService, "runService");
    this.recordingDisplayService =
        Objects.requireNonNull(recordingDisplayService, "recordingDisplayService");
    this.configuredPreset = Objects.requireNonNull(configuredPreset, "configuredPreset");
  }

  private static CommandResult displayRefused(Throwable throwable) {
    Throwable cause = ClientTaskFailures.causeOf(throwable);
    if (cause instanceof RecordingDisplayRefusedException) {
      return CommandResult.failed(ApiError.invalidParams(cause.getMessage()));
    }

    if (cause instanceof GameWindowMinimizedException) {
      return CommandResult.failed(ApiError.gameWindowMinimized(COMMAND));
    }

    return CommandResult.failed(
        ClientTaskFailures.apiErrorOf(
            cause,
            "The game window was not prepared for the recording before the deadline.",
            "Preparing the game window for the recording failed."));
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RECORDING.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    String providerId = Parameters.optionalText(params, PARAM_PROVIDER, MAXIMUM_PROVIDER_LENGTH);
    RecordingPreset requestedPreset =
        Parameters.boxedEnum(params, PARAM_PRESET, RecordingPreset.class);

    if (providerId != null && !this.recordingRegistry.knows(providerId)) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("recording provider " + providerId));
    }

    boolean recordsGameWindow = this.recordingRegistry.recordsGameWindow(providerId);
    if (requestedPreset != null && requestedPreset.changesDisplay() && !recordsGameWindow) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "Preset "
                  + requestedPreset.wireName()
                  + " needs a recording provider that records the game window."));
    }

    RunDescriptor descriptor = this.runService.activeRun(context.session().id());
    if (descriptor == null) {
      return CommandResult.failed(RunService.noActiveRun());
    }

    RecordingPreset preset = this.presetFor(requestedPreset, recordsGameWindow);

    return CommandResult.deferred(
        this.recordingDisplayService
            .takeOver(preset, recordsGameWindow)
            .thenCompose(
                display ->
                    this.recordingRegistry
                        .start(providerId, descriptor, preset)
                        .thenApply(status -> this.started(status, display, descriptor)))
            .exceptionally(RecordingStartCommandHandler::displayRefused));
  }

  private RecordingPreset presetFor(RecordingPreset requestedPreset, boolean recordsGameWindow) {
    if (requestedPreset != null) {
      return requestedPreset;
    }

    if (!recordsGameWindow) {
      return RecordingPreset.UNCHANGED;
    }

    return this.configuredPreset;
  }

  private CommandResult started(
      RecordingStatus status, RecordingDisplay display, RunDescriptor descriptor) {
    if (status.state() != RecordingState.ACTIVE) {
      this.recordingDisplayService.release();
    }

    return CommandResult.ok(
        RecordingResponses.started(
            status, display, descriptor.runId(), this.recordingRegistry.providerIds()));
  }
}
