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

package de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ToolkitServices;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiagnosticsHandlerTest {

  private static final List<String> SECTIONS =
      List.of("uptimeMillis", "snapshot", "requests", "executor", "actions", "events", "sessions");

  private final ToolkitServices services =
      ToolkitServices.create(ToolkitConfig.DEFAULT, CaptureFixtures::frame);
  private final DiagnosticsHandler handler =
      new DiagnosticsHandler(
          this.services.metrics(),
          this.services.runtimeStateService(),
          this.services.clientTaskExecutor(),
          this.services.eventDispatcher(),
          Optional.empty());

  private static void assertEveryValueIsANumber(JsonElement element, String path) {
    if (element.isJsonObject()) {
      for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
        assertEveryValueIsANumber(entry.getValue(), path + "." + entry.getKey());
      }

      return;
    }

    JsonPrimitive primitive = Assertions.assertInstanceOf(JsonPrimitive.class, element, path);
    Assertions.assertTrue(primitive.isNumber(), path + " is not a number: " + primitive);
  }

  @AfterEach
  void stopServices() {
    this.services.stop();
  }

  @Test
  @DisplayName("Every documented section is answered")
  void everyDocumentedSectionIsAnswered() {
    Assertions.assertEquals(SECTIONS, List.copyOf(this.handler.diagnostics().keySet()));
  }

  @Test
  @DisplayName("Diagnostics never carry an address, a name or a path")
  void diagnosticsNeverCarryAnAddressANameOrAPath() {
    assertEveryValueIsANumber(this.handler.diagnostics(), "diagnostics");
  }

  @Test
  @DisplayName("A served request moves the request counters")
  void servedRequestMovesTheRequestCounters() {
    JsonObject before = this.handler.diagnostics().getAsJsonObject("requests");
    Metrics metrics = this.services.metrics();
    metrics.recordRequest(metrics.nanoTime(), null);
    metrics.recordRequest(metrics.nanoTime(), ApiErrorCode.INTERNAL);

    JsonObject after = this.handler.diagnostics().getAsJsonObject("requests");

    Assertions.assertEquals(0L, before.get("total").getAsLong());
    Assertions.assertEquals(2L, after.get("total").getAsLong());
    Assertions.assertEquals(1L, after.get("failed").getAsLong());
  }

  @Test
  @DisplayName("An opened session moves the session counters")
  void openedSessionMovesTheSessionCounters() {
    this.services.metrics().sessionOpened();
    this.services.metrics().sessionRejected();

    JsonObject sessions = this.handler.diagnostics().getAsJsonObject("sessions");

    Assertions.assertEquals(1, sessions.get("active").getAsInt());
    Assertions.assertEquals(1, sessions.get("peak").getAsInt());
    Assertions.assertEquals(1L, sessions.get("rejected").getAsLong());
  }

  @Test
  @DisplayName("A client without an action runtime still answers the action section")
  void clientWithoutAnActionRuntimeStillAnswersTheActionSection() {
    JsonObject actions = this.handler.diagnostics().getAsJsonObject("actions");

    Assertions.assertEquals(0, actions.get("queueDepth").getAsInt());
    Assertions.assertEquals(0L, actions.get("rejected").getAsLong());
  }

  @Test
  @DisplayName("An unpublished snapshot reports no age at all")
  void unpublishedSnapshotReportsNoAge() {
    JsonObject snapshot = this.handler.diagnostics().getAsJsonObject("snapshot");

    Assertions.assertEquals(0L, snapshot.get("sequence").getAsLong());
    Assertions.assertEquals(0L, snapshot.get("ageMillis").getAsLong());
  }
}
