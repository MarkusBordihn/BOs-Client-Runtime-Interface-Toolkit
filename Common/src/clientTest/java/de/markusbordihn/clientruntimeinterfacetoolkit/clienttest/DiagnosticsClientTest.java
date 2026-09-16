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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiagnosticsClientTest {

  private static final List<String> SECTIONS =
      List.of("uptimeMillis", "snapshot", "requests", "executor", "actions", "events", "sessions");
  private static final int PROBE_REQUEST_COUNT = 5;
  private static final long PUBLICATION_TIMEOUT_MILLIS = 10_000L;
  private static final long PUBLICATION_POLL_MILLIS = 100L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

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

  private static long requestTotal(JsonObject diagnostics) {
    return diagnostics.getAsJsonObject("requests").get("total").getAsLong();
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("Diagnostics answer every documented section of a running client")
  void diagnosticsAnswerEveryDocumentedSection() throws InterruptedException {
    try (ClientWebSocket webSocket = this.authenticated()) {
      JsonObject diagnostics = this.requestDiagnostics(webSocket);

      Assertions.assertEquals(SECTIONS, List.copyOf(diagnostics.keySet()));
      Assertions.assertTrue(diagnostics.get("uptimeMillis").getAsLong() > 0L);
      Assertions.assertTrue(
          diagnostics.getAsJsonObject("sessions").get("active").getAsInt() > 0,
          "The asking session is not counted as active.");
    }
  }

  @Test
  @DisplayName("Diagnostics never carry an address, a name or a path")
  void diagnosticsNeverCarryAnAddressANameOrAPath() throws InterruptedException {
    try (ClientWebSocket webSocket = this.authenticated()) {
      assertEveryValueIsANumber(this.requestDiagnostics(webSocket), "diagnostics");
    }
  }

  @Test
  @DisplayName("Served requests move the request counters of a running client")
  void servedRequestsMoveTheRequestCounters() throws InterruptedException {
    try (ClientWebSocket webSocket = this.authenticated()) {
      long before = requestTotal(this.requestDiagnostics(webSocket));

      for (int i = 0; i < PROBE_REQUEST_COUNT; i++) {
        webSocket.sendRequest("probe-" + i, StatusCommandHandler.COMMAND);
        Assertions.assertEquals("response", webSocket.receive().get("type").getAsString());
      }

      long after = requestTotal(this.requestDiagnostics(webSocket));

      Assertions.assertTrue(
          after >= before + PROBE_REQUEST_COUNT,
          "The request counter did not move from " + before + " to at least " + after + ".");
    }
  }

  @Test
  @DisplayName("Diagnostics report the snapshot the client keeps publishing")
  void diagnosticsReportThePublishedSnapshot() throws InterruptedException {
    try (ClientWebSocket webSocket = this.authenticated()) {
      webSocket.sendRequest("read-state", ScreenStateCommandHandler.COMMAND);
      Assertions.assertEquals("response", webSocket.receive().get("type").getAsString());

      JsonObject snapshot = this.snapshotAfterPublication(webSocket);

      Assertions.assertTrue(
          snapshot.get("sequence").getAsLong() > 0L,
          "The client published no snapshot while a session was reading state.");
      Assertions.assertTrue(snapshot.get("ageMillis").getAsLong() >= 0L);
    }
  }

  private JsonObject snapshotAfterPublication(ClientWebSocket webSocket)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + PUBLICATION_TIMEOUT_MILLIS;
    JsonObject snapshot = this.requestDiagnostics(webSocket).getAsJsonObject("snapshot");
    while (snapshot.get("sequence").getAsLong() == 0L && System.currentTimeMillis() < deadline) {
      Thread.sleep(PUBLICATION_POLL_MILLIS);
      snapshot = this.requestDiagnostics(webSocket).getAsJsonObject("snapshot");
    }

    return snapshot;
  }

  private ClientWebSocket authenticated() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private JsonObject requestDiagnostics(ClientWebSocket webSocket) throws InterruptedException {
    webSocket.sendRequest("diagnostics", DiagnosticsCommandHandler.COMMAND);
    JsonObject message = webSocket.receive();
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }
}
