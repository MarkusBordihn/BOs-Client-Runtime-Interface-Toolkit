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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.TIMEOUT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import java.util.Objects;

public final class TimelineAwaitCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".timeline.await";

  static final String PARAM_TIMEOUT_MILLIS = "timeoutMillis";

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Answers once the last timeline completed, failed or was cancelled, at once when it"
                  + " already ended or none was started.")
          .withParams(
              of(PARAM_TIMEOUT_MILLIS, INTEGER)
                  .optional()
                  .noting(
                      "May not exceed maxWaitTimeoutMillis of the status limits and defaults to"
                          + " it; a longer wait is repeated by the caller. The timeline keeps"
                          + " running after a timeout."))
          .withResult(TimelineResponses.TIMELINE_FIELD)
          .withErrors(INVALID_PARAMS, TIMEOUT);

  private final TimelineService timelineService;
  private final int maximumWaitMillis;

  public TimelineAwaitCommandHandler(TimelineService timelineService, int maximumWaitMillis) {
    this.timelineService = Objects.requireNonNull(timelineService, "timelineService");
    this.maximumWaitMillis = maximumWaitMillis;
  }

  @Override
  public Capability capability() {
    return TimelineService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    return this.timelineService.await(
        Parameters.optionalBoundedInt(
            params,
            PARAM_TIMEOUT_MILLIS,
            this.maximumWaitMillis,
            1,
            this.maximumWaitMillis));
  }
}
