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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

final class ObsOutputGuard {

  // OBS 33.0.3 with obs-websocket 5.7.6 crashes in GetOutputList (obs_output_get_width) once a
  // recording has ended, so each output is asked for its own status instead.
  static final Map<String, String> OUTPUT_NAME_OF_STATUS_REQUEST = outputNameOfStatusRequest();
  static final String FIELD_OUTPUT_ACTIVE = "outputActive";

  private final ObsRequestSender sender;

  ObsOutputGuard(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
  }

  private static Map<String, String> outputNameOfStatusRequest() {
    Map<String, String> outputNames = new LinkedHashMap<>();
    outputNames.put("GetRecordStatus", "recording");
    outputNames.put("GetStreamStatus", "stream");
    outputNames.put("GetVirtualCamStatus", "virtual camera");
    outputNames.put("GetReplayBufferStatus", "replay buffer");

    return outputNames;
  }

  static boolean isOutputActive(JsonObject outputStatus) {
    JsonObject responseData =
        ObsProtocolHandler.objectOrNull(outputStatus, ObsProtocolHandler.KEY_RESPONSE_DATA);

    return responseData != null
        && responseData.has(FIELD_OUTPUT_ACTIVE)
        && responseData.get(FIELD_OUTPUT_ACTIVE).isJsonPrimitive()
        && responseData.get(FIELD_OUTPUT_ACTIVE).getAsBoolean();
  }

  CompletableFuture<Void> requireNoActiveOutput() {
    Map<String, CompletableFuture<Boolean>> activeOfOutputName = new LinkedHashMap<>();
    OUTPUT_NAME_OF_STATUS_REQUEST.forEach(
        (statusRequest, outputName) ->
            activeOfOutputName.put(outputName, this.isOutputActive(statusRequest)));

    return CompletableFuture.allOf(
            activeOfOutputName.values().toArray(CompletableFuture[]::new))
        .thenApply(statusesRead -> {
          List<String> activeOutputNames = new ArrayList<>();
          activeOfOutputName.forEach((outputName, active) -> {
            if (active.join()) {
              activeOutputNames.add(outputName);
            }
          });
          if (!activeOutputNames.isEmpty()) {
            throw new IllegalStateException(
                "OBS output "
                    + String.join(", ", activeOutputNames)
                    + " is active. The add-on switches no OBS profile or scene collection"
                    + " while OBS streams, records or runs the virtual camera.");
          }

          return null;
        });
  }

  // OBS refuses the status request of an output it does not have, such as the replay buffer.
  private CompletableFuture<Boolean> isOutputActive(String statusRequest) {
    return this.sender
        .request(statusRequest, new JsonObject())
        .handle((outputStatus, throwable) -> throwable == null && isOutputActive(outputStatus));
  }
}
