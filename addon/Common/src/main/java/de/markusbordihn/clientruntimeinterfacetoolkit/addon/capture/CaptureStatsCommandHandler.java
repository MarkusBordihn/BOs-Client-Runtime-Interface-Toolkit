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
package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsStats;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.concurrent.CompletionException;

public final class CaptureStatsCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".capture.stats";

  public static final Capability CAPABILITY =
      new Capability(
          ToolkitAddonExtension.COMMAND_PREFIX + ".capture",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.ANY,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND, "Reports how well OBS keeps up with rendering and writing the recording.")
          .withResult(
              of("provider", STRING),
              of("state", STRING)
                  .noting("The state of the OBS provider, as recording.providers lists it."),
              of("detail", STRING)
                  .orNull()
                  .noting("Why OBS is unavailable or did not answer, null otherwise."),
              of("activeFps", NUMBER).orNull().noting("Null whenever OBS did not answer."),
              of("averageFrameRenderMillis", NUMBER).orNull(),
              of("renderSkippedFrames", INTEGER)
                  .orNull()
                  .noting("Counted by OBS since it started, not since the recording started."),
              of("renderTotalFrames", INTEGER).orNull(),
              of("outputSkippedFrames", INTEGER).orNull(),
              of("outputTotalFrames", INTEGER).orNull(),
              of("recordingRenderSkippedFrames", INTEGER)
                  .orNull()
                  .noting(
                      "Skipped since the last recording started, up to its stop once it stopped."
                          + " Null before the first recording or when OBS gave no numbers."),
              of("recordingOutputSkippedFrames", INTEGER)
                  .orNull()
                  .noting("Counted like recordingRenderSkippedFrames."));

  private static final String NOT_CONFIGURED =
      "OBS is not configured, set " + ObsConfigKey.OBS_WEBSOCKET_URL.wireName() + " to use it.";

  private final ObsWebSocketProvider provider;

  public CaptureStatsCommandHandler(ObsWebSocketProvider provider) {
    this.provider = provider;
  }

  private static String messageOf(Throwable throwable) {
    Throwable cause = throwable;
    if (cause instanceof CompletionException && cause.getCause() != null) {
      cause = cause.getCause();
    }

    return cause.getMessage();
  }

  private static JsonObject result(String providerId, RecordingState state, String detail) {
    JsonObject result = new JsonObject();
    result.addProperty("provider", providerId);
    result.addProperty("state", state.wireName());
    result.addProperty("detail", detail);
    result.addProperty("activeFps", (Number) null);
    result.addProperty("averageFrameRenderMillis", (Number) null);
    result.addProperty("renderSkippedFrames", (Number) null);
    result.addProperty("renderTotalFrames", (Number) null);
    result.addProperty("outputSkippedFrames", (Number) null);
    result.addProperty("outputTotalFrames", (Number) null);
    result.addProperty("recordingRenderSkippedFrames", (Number) null);
    result.addProperty("recordingOutputSkippedFrames", (Number) null);

    return result;
  }

  @Override
  public Capability capability() {
    return CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (this.provider == null) {
      return CommandResult.ok(
          result(ObsWebSocketProvider.PROVIDER_ID, RecordingState.UNAVAILABLE, NOT_CONFIGURED));
    }

    RecordingStatus status = this.provider.status();
    if (status.state() == RecordingState.UNAVAILABLE) {
      return CommandResult.ok(result(status.provider(), status.state(), status.detail()));
    }

    return CommandResult.deferred(
        this.provider
            .stats()
            .handle(
                (stats, throwable) -> {
                  if (throwable != null) {
                    return CommandResult.ok(
                        result(status.provider(), status.state(), messageOf(throwable)));
                  }

                  return CommandResult.ok(this.statsResult(status, stats));
                }));
  }

  private JsonObject statsResult(RecordingStatus status, ObsStats stats) {
    ObsStats startStats = this.provider.recordingStartStats();
    ObsStats endStats =
        status.state() == RecordingState.ACTIVE ? stats : this.provider.recordingStopStats();

    JsonObject result = result(status.provider(), status.state(), null);
    result.addProperty("activeFps", stats.activeFps());
    result.addProperty("averageFrameRenderMillis", stats.averageFrameRenderMillis());
    result.addProperty("renderSkippedFrames", stats.renderSkippedFrames());
    result.addProperty("renderTotalFrames", stats.renderTotalFrames());
    result.addProperty("outputSkippedFrames", stats.outputSkippedFrames());
    result.addProperty("outputTotalFrames", stats.outputTotalFrames());
    result.addProperty(
        "recordingRenderSkippedFrames",
        ObsWebSocketProvider.framesSince(startStats, endStats, ObsStats::renderSkippedFrames));
    result.addProperty(
        "recordingOutputSkippedFrames",
        ObsWebSocketProvider.framesSince(startStats, endStats, ObsStats::outputSkippedFrames));

    return result;
  }
}
