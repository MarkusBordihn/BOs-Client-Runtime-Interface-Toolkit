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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

final class ObsOutputGuard {

  static final String REQUEST_GET_OUTPUT_LIST = "GetOutputList";
  static final String FIELD_OUTPUTS = "outputs";
  static final String FIELD_OUTPUT_NAME = "outputName";
  static final String FIELD_OUTPUT_ACTIVE = "outputActive";

  private final ObsRequestSender sender;

  ObsOutputGuard(ObsRequestSender sender) {
    this.sender = Objects.requireNonNull(sender, "sender");
  }

  static List<String> activeOutputNames(JsonObject outputList) {
    JsonObject responseData =
        ObsProtocolHandler.objectOrNull(outputList, ObsProtocolHandler.KEY_RESPONSE_DATA);
    if (responseData == null
        || !responseData.has(FIELD_OUTPUTS)
        || !responseData.get(FIELD_OUTPUTS).isJsonArray()) {
      return List.of();
    }

    return responseData.getAsJsonArray(FIELD_OUTPUTS).asList().stream()
        .filter(JsonElement::isJsonObject)
        .map(JsonElement::getAsJsonObject)
        .filter(
            output ->
                output.has(FIELD_OUTPUT_ACTIVE)
                    && output.get(FIELD_OUTPUT_ACTIVE).isJsonPrimitive()
                    && output.get(FIELD_OUTPUT_ACTIVE).getAsBoolean())
        .map(output -> ObsProtocolHandler.stringOrEmpty(output, FIELD_OUTPUT_NAME))
        .toList();
  }

  CompletableFuture<Void> requireNoActiveOutput() {
    return this.sender
        .request(REQUEST_GET_OUTPUT_LIST, new JsonObject())
        .thenApply(
            outputList -> {
              List<String> activeOutputNames = activeOutputNames(outputList);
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
}
