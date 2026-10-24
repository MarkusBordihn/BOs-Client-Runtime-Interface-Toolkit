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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import java.util.Objects;

public final class TimelineCancelCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".timeline.cancel";

  static final String FIELD_CANCELLED = "cancelled";

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Stops the running timeline, returns the view to the player when a camera entry"
                  + " ran and releases all held input.")
          .withResult(
              of(FIELD_CANCELLED, BOOLEAN).noting("False when no timeline was running."),
              TimelineResponses.TIMELINE_FIELD);

  private final TimelineService timelineService;

  public TimelineCancelCommandHandler(TimelineService timelineService) {
    this.timelineService = Objects.requireNonNull(timelineService, "timelineService");
  }

  @Override
  public Capability capability() {
    return TimelineService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    boolean cancelled = this.timelineService.cancel();
    JsonObject result = TimelineResponses.result(this.timelineService.status());
    result.addProperty(FIELD_CANCELLED, cancelled);

    return CommandResult.ok(result);
  }
}
