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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsOutputGuardTest {

  private final FakeObsRequestSender sender = new FakeObsRequestSender();

  private static JsonObject outputList(boolean streaming, boolean virtualCamera) {
    JsonArray outputs = new JsonArray();
    outputs.add(output("simple_stream", streaming));
    outputs.add(output("virtualcam_output", virtualCamera));
    outputs.add(output("simple_file_output", false));
    JsonObject responseData = new JsonObject();
    responseData.add("outputs", outputs);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  private static JsonObject output(String outputName, boolean outputActive) {
    JsonObject output = new JsonObject();
    output.addProperty("outputName", outputName);
    output.addProperty("outputActive", outputActive);

    return output;
  }

  @Test
  @DisplayName("Only active outputs are listed")
  void onlyActiveOutputsAreListed() {
    Assertions.assertEquals(
        List.of("simple_stream", "virtualcam_output"),
        ObsOutputGuard.activeOutputNames(outputList(true, true)));
    Assertions.assertEquals(List.of(), ObsOutputGuard.activeOutputNames(new JsonObject()));
  }

  @Test
  @DisplayName("Idle outputs let the switch go ahead")
  void idleOutputsLetTheSwitchGoAhead() {
    this.sender.respond("GetOutputList", outputList(false, false));

    Assertions.assertDoesNotThrow(
        () -> new ObsOutputGuard(this.sender).requireNoActiveOutput().join());
  }

  @Test
  @DisplayName("A running virtual camera refuses the switch and is named")
  void runningVirtualCameraRefusesTheSwitch() {
    this.sender.respond("GetOutputList", outputList(false, true));

    CompletionException exception =
        Assertions.assertThrows(
            CompletionException.class,
            () -> new ObsOutputGuard(this.sender).requireNoActiveOutput().join());

    Assertions.assertTrue(
        exception.getCause().getMessage().startsWith("OBS output virtualcam_output is active."));
  }
}
