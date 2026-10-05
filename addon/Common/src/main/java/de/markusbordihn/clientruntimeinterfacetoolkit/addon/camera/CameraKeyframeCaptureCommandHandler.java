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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.CAPABILITY_UNAVAILABLE;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.QUEUE_FULL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.TIMEOUT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;

public final class CameraKeyframeCaptureCommandHandler implements CommandHandler {

  public static final String COMMAND =
      ToolkitAddonExtension.COMMAND_PREFIX + ".camera.keyframe.capture";

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Reports the player's eyes as a keyframe for "
                  + CameraPlayCommandHandler.COMMAND
                  + "; nothing is stored.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withResult(
              of(CameraResponses.FIELD_POSITION, OBJECT).noting("The eye position as x, y and z."),
              of(CameraResponses.FIELD_YAW, NUMBER),
              of(CameraResponses.FIELD_PITCH, NUMBER))
          .withErrors(CAPABILITY_UNAVAILABLE, QUEUE_FULL, TIMEOUT);

  private final CameraService cameraService;
  private final ClientTaskExecutor clientTaskExecutor;

  public CameraKeyframeCaptureCommandHandler(
      CameraService cameraService, ClientTaskExecutor clientTaskExecutor) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    return CommandResult.deferred(
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, COMMAND, this::captureOnClientThread)
            .exceptionally(
                throwable -> CommandResult.failed(CameraResponses.failureOf(throwable))));
  }

  private CommandResult captureOnClientThread() {
    CameraKeyframe keyframe;
    try {
      keyframe = this.cameraService.captureOnClientThread();
    } catch (IllegalStateException e) {
      return CommandResult.failed(CameraResponses.failureOf(e));
    }

    return CommandResult.ok(CameraResponses.keyframe(keyframe));
  }
}
