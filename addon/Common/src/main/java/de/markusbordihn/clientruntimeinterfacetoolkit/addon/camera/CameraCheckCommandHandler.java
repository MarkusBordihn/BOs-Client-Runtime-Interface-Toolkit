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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.QUEUE_FULL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.TIMEOUT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.ARRAY;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightBlock;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightSample;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.List;
import java.util.Objects;

public final class CameraCheckCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.check";

  static final String PARAM_SAMPLES = "samples";
  static final int DEFAULT_SAMPLES = 20;
  static final int MAXIMUM_SAMPLES = 200;
  static final String FIELD_BLOCKED_SAMPLES = "blockedSamples";
  static final String FIELD_SAMPLES = "samples";
  static final String FIELD_TICK = "tick";
  static final String FIELD_BLOCKS = "blocks";
  static final String FIELD_BLOCK = "block";
  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Lists the blocks between a camera path and its lookAt target at evenly spaced"
                  + " ticks, without moving the view.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withParams(
              of(CameraPlayCommandHandler.PARAM_KEYFRAMES, ARRAY)
                  .noting("As for " + CameraPlayCommandHandler.COMMAND + "."),
              of(CameraResponses.FIELD_LOOK_AT, OBJECT)
                  .noting(
                      "The target every sample looks at, as for "
                          + CameraPlayCommandHandler.COMMAND
                          + "; an entity is taken where it is now."),
              of(CameraPlayCommandHandler.PARAM_DURATION_TICKS, INTEGER)
                  .noting("As for " + CameraPlayCommandHandler.COMMAND + "."),
              of(CameraPlayCommandHandler.PARAM_HOLD_BEFORE_TICKS, INTEGER).optional(),
              of(CameraPlayCommandHandler.PARAM_HOLD_AFTER_TICKS, INTEGER).optional(),
              of(CameraPlayCommandHandler.PARAM_EASING, STRING).optional().allowing(Easing.class),
              of(PARAM_SAMPLES, INTEGER)
                  .optional()
                  .noting(
                      "Ticks checked from the first to the last keyframe, 2 to "
                          + MAXIMUM_SAMPLES
                          + "; defaults to "
                          + DEFAULT_SAMPLES
                          + "."))
          .withResult(
              of(FIELD_BLOCKED_SAMPLES, INTEGER).noting("Samples with at least one block."),
              of(FIELD_SAMPLES, ARRAY)
                  .noting(
                      "Each as tick, position as x, y and z and blocks, the blocks whose outline"
                          + " the sight line crosses as x, y, z and block id, nearest first."))
          .withErrors(INVALID_PARAMS, CAPABILITY_UNAVAILABLE, QUEUE_FULL, TIMEOUT);
  private final CameraService cameraService;
  private final ClientTaskExecutor clientTaskExecutor;

  public CameraCheckCommandHandler(
      CameraService cameraService, ClientTaskExecutor clientTaskExecutor) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  static JsonObject resultOf(List<CameraSightSample> sightSamples) {
    JsonArray samples = new JsonArray();
    int blockedSamples = 0;
    for (CameraSightSample sightSample : sightSamples) {
      if (!sightSample.blocks().isEmpty()) {
        blockedSamples++;
      }
      samples.add(sampleOf(sightSample));
    }
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_BLOCKED_SAMPLES, blockedSamples);
    result.add(FIELD_SAMPLES, samples);

    return result;
  }

  private static JsonObject sampleOf(CameraSightSample sightSample) {
    JsonArray blocks = new JsonArray();
    for (CameraSightBlock sightBlock : sightSample.blocks()) {
      JsonObject block = new JsonObject();
      block.addProperty(CameraResponses.FIELD_X, sightBlock.position().x());
      block.addProperty(CameraResponses.FIELD_Y, sightBlock.position().y());
      block.addProperty(CameraResponses.FIELD_Z, sightBlock.position().z());
      block.addProperty(FIELD_BLOCK, sightBlock.block());
      blocks.add(block);
    }
    JsonObject sample = new JsonObject();
    sample.addProperty(FIELD_TICK, sightSample.tick());
    sample.add(CameraResponses.FIELD_POSITION, CameraResponses.positionOf(sightSample.eye()));
    sample.add(FIELD_BLOCKS, blocks);

    return sample;
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (Parameters.isAbsent(params, CameraResponses.FIELD_LOOK_AT)) {
      throw new InvalidParameterException(
          "Parameter " + CameraResponses.FIELD_LOOK_AT + " is required.");
    }

    CameraPath path = CameraPlayCommandHandler.pathOf(params);
    int samples =
        Parameters.optionalBoundedInt(params, PARAM_SAMPLES, DEFAULT_SAMPLES, 2, MAXIMUM_SAMPLES);

    return CommandResult.deferred(
        this.cameraService
            .resolved(path.lookAt())
            .thenCompose(
                lookAt ->
                    this.clientTaskExecutor.submit(
                        ThreadAffinity.CLIENT_TICK,
                        COMMAND,
                        () -> this.checkOnClientThread(path.withLookAt(lookAt), samples)))
            .exceptionally(
                throwable -> CommandResult.failed(CameraResponses.failureOf(throwable))));
  }

  private CommandResult checkOnClientThread(CameraPath path, int samples) {
    try {
      return CommandResult.ok(resultOf(this.cameraService.checkOnClientThread(path, samples)));
    } catch (IllegalArgumentException | IllegalStateException e) {
      return CommandResult.failed(CameraResponses.failureOf(e));
    }
  }
}
