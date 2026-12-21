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
import java.util.List;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsOutputGuardTest {

  private final FakeObsRequestSender sender = new FakeObsRequestSender();

  private static JsonObject outputStatus(boolean outputActive) {
    JsonObject responseData = new JsonObject();
    responseData.addProperty("outputActive", outputActive);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  @Test
  @DisplayName("Only a status with outputActive true counts as active")
  void onlyActiveStatusCountsAsActive() {
    Assertions.assertTrue(ObsOutputGuard.isOutputActive(outputStatus(true)));
    Assertions.assertFalse(ObsOutputGuard.isOutputActive(outputStatus(false)));
    Assertions.assertFalse(ObsOutputGuard.isOutputActive(new JsonObject()));
  }

  @Test
  @DisplayName("Idle outputs let the switch go ahead without asking for the output list")
  void idleOutputsLetTheSwitchGoAhead() {
    this.sender.respond("GetRecordStatus", outputStatus(false));
    this.sender.respond("GetStreamStatus", outputStatus(false));

    Assertions.assertDoesNotThrow(
        () -> new ObsOutputGuard(this.sender).requireNoActiveOutput().join());
    Assertions.assertEquals(
        List.of(
            "GetRecordStatus", "GetStreamStatus", "GetVirtualCamStatus", "GetReplayBufferStatus"),
        this.sender.requestTypes());
  }

  @Test
  @DisplayName("An output OBS does not have counts as idle")
  void missingOutputCountsAsIdle() {
    this.sender.fail("GetReplayBufferStatus", "OBS refused the request: not available");

    Assertions.assertDoesNotThrow(
        () -> new ObsOutputGuard(this.sender).requireNoActiveOutput().join());
  }

  @Test
  @DisplayName("A running virtual camera refuses the switch and is named")
  void runningVirtualCameraRefusesTheSwitch() {
    this.sender.respond("GetVirtualCamStatus", outputStatus(true));

    CompletionException exception =
        Assertions.assertThrows(
            CompletionException.class,
            () -> new ObsOutputGuard(this.sender).requireNoActiveOutput().join());

    Assertions.assertTrue(
        exception.getCause().getMessage().startsWith("OBS output virtual camera is active."));
  }
}
