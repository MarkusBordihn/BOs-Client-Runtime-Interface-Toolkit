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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.FakeObsRequestSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CaptureStatsCommandHandlerTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);

  private final FakeObsRequestSender sender = new FakeObsRequestSender();

  private static JsonObject resultOf(CommandResult commandResult) {
    CommandResult result = commandResult;
    if (result instanceof CommandResult.Deferred deferred) {
      result = deferred.future().join();
    }

    return Assertions.assertInstanceOf(CommandResult.Ok.class, result).result().getAsJsonObject();
  }

  private ObsWebSocketProvider startedProvider() {
    this.sender.ready().confirmingStart();
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(2, 3));
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "", 5000);
    provider.start(DESCRIPTOR).join();

    return provider;
  }

  @Test
  @DisplayName("Without OBS settings the answer is unavailable and names the setting")
  void withoutObsTheAnswerIsUnavailable() {
    JsonObject result =
        resultOf(new CaptureStatsCommandHandler(null).handle(null, new JsonObject()));

    Assertions.assertEquals("unavailable", result.get("state").getAsString());
    Assertions.assertTrue(result.get("detail").getAsString().contains("obs_websocket_url"));
    Assertions.assertTrue(result.get("activeFps").isJsonNull());
  }

  @Test
  @DisplayName("While recording, skipped frames count from the start of the recording")
  void whileRecordingSkippedFramesCountFromTheStart() {
    CaptureStatsCommandHandler handler = new CaptureStatsCommandHandler(this.startedProvider());
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(12, 4));

    JsonObject result = resultOf(handler.handle(null, new JsonObject()));

    Assertions.assertEquals("active", result.get("state").getAsString());
    Assertions.assertEquals(12, result.get("renderSkippedFrames").getAsLong());
    Assertions.assertEquals(10, result.get("recordingRenderSkippedFrames").getAsLong());
    Assertions.assertEquals(1, result.get("recordingOutputSkippedFrames").getAsLong());
  }

  @Test
  @DisplayName("After the stop, skipped frames end at the stop, not at the question")
  void afterTheStopSkippedFramesEndAtTheStop() {
    ObsWebSocketProvider provider = this.startedProvider();
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(5, 3));
    provider.stop().join();
    this.sender.respond("GetStats", FakeObsRequestSender.statsResponse(50, 30));

    JsonObject result =
        resultOf(new CaptureStatsCommandHandler(provider).handle(null, new JsonObject()));

    Assertions.assertEquals("idle", result.get("state").getAsString());
    Assertions.assertEquals(3, result.get("recordingRenderSkippedFrames").getAsLong());
    Assertions.assertEquals(0, result.get("recordingOutputSkippedFrames").getAsLong());
  }

  @Test
  @DisplayName("Before any recording there is no count since a start")
  void beforeAnyRecordingThereIsNoCount() {
    this.sender.ready();
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "", 5000);

    JsonObject result =
        resultOf(new CaptureStatsCommandHandler(provider).handle(null, new JsonObject()));

    Assertions.assertEquals(0.0, result.get("activeFps").getAsDouble());
    Assertions.assertTrue(result.get("recordingRenderSkippedFrames").isJsonNull());
  }

  @Test
  @DisplayName("Stats that OBS refuses are answered with the reason")
  void refusedStatsAreAnsweredWithTheReason() {
    this.sender.ready();
    this.sender.fail("GetStats", "OBS refused the request: busy");
    ObsWebSocketProvider provider = new ObsWebSocketProvider(this.sender, "", "", 5000);

    JsonObject result =
        resultOf(new CaptureStatsCommandHandler(provider).handle(null, new JsonObject()));

    Assertions.assertEquals("OBS refused the request: busy", result.get("detail").getAsString());
    Assertions.assertTrue(result.get("activeFps").isJsonNull());
  }
}
