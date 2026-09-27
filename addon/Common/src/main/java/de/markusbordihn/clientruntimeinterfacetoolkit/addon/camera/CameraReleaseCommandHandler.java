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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import java.util.Objects;

public final class CameraReleaseCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.release";

  static final String FIELD_RELEASED = "released";

  public static final CommandContract CONTRACT =
      CommandContract.of(COMMAND, "Returns the view to the player's eyes.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withResult(
              of(FIELD_RELEASED, BOOLEAN)
                  .noting("False when the view already followed the player's eyes."));

  private final CameraService cameraService;

  public CameraReleaseCommandHandler(CameraService cameraService) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_RELEASED, this.cameraService.release());

    return CommandResult.ok(result);
  }
}
