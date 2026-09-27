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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOutputState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsRecordStateChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsStats;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsProtocolHandlerTest {

  private static JsonObject event(String eventType, String outputState, String outputPath) {
    JsonObject eventData = new JsonObject();
    eventData.addProperty("outputState", outputState);
    if (outputPath != null) {
      eventData.addProperty("outputPath", outputPath);
    }
    JsonObject event = new JsonObject();
    event.addProperty("eventType", eventType);
    event.add("eventData", eventData);

    return event;
  }

  @Test
  @DisplayName("A RecordStateChanged event is read with its state and file")
  void recordStateChangedIsRead() {
    ObsRecordStateChange change =
        ObsProtocolHandler.recordStateChange(
            event("RecordStateChanged", "OBS_WEBSOCKET_OUTPUT_STOPPED", "C:/obs/run.mkv"));

    Assertions.assertEquals(ObsOutputState.STOPPED, change.state());
    Assertions.assertEquals("C:/obs/run.mkv", change.outputPath());
  }

  @Test
  @DisplayName("An unknown output state is read as unknown and an empty path as none")
  void unknownOutputStateIsUnknown() {
    ObsRecordStateChange change =
        ObsProtocolHandler.recordStateChange(
            event("RecordStateChanged", "OBS_WEBSOCKET_OUTPUT_RECONNECTING", ""));

    Assertions.assertEquals(ObsOutputState.UNKNOWN, change.state());
    Assertions.assertNull(change.outputPath());
  }

  @Test
  @DisplayName("Any other event is ignored")
  void otherEventsAreIgnored() {
    Assertions.assertNull(
        ObsProtocolHandler.recordStateChange(
            event("StreamStateChanged", "OBS_WEBSOCKET_OUTPUT_STARTED", null)));
  }

  @Test
  @DisplayName("Identify subscribes to the output events that carry the record state")
  void identifySubscribesToOutputEvents() {
    JsonObject identify = ObsProtocolHandler.identifyData("", new JsonObject());

    Assertions.assertEquals(64, identify.get("eventSubscriptions").getAsInt());
  }

  @Test
  @DisplayName("GetStats is read into frame counters and timings")
  void statsAreRead() {
    ObsStats stats = ObsProtocolHandler.stats(FakeObsRequestSender.statsResponse(4, 5));

    Assertions.assertEquals(new ObsStats(60.0, 1.5, 4, 1000, 5, 900), stats);
  }

  @Test
  @DisplayName("Missing or non-numeric stats are read as zero")
  void missingStatsAreZero() {
    JsonObject response = FakeObsRequestSender.response("activeFps", "fast");

    Assertions.assertEquals(
        new ObsStats(0, 0, 0, 0, 0, 0), ObsProtocolHandler.stats(response));
  }
}
