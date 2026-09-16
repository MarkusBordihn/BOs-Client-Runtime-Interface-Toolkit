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
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatusClientTest {

  private static final int BURST_REQUEST_COUNT = 100;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static List<String> capabilityIds(JsonObject status) {
    List<String> ids = new ArrayList<>();
    for (JsonElement capability : status.getAsJsonArray("capabilities")) {
      ids.add(capability.getAsJsonObject().get("id").getAsString());
    }

    return ids;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-004 Status at the main menu reports no world and no player")
  void statusAtMainMenuReportsMenuMode() throws IOException, InterruptedException {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");

    JsonObject status = this.requestStatus();
    Assumptions.assumeTrue(
        ConnectionMode.MENU.name().equals(status.get("connectionMode").getAsString()),
        "The running client is not at the main menu.");

    Assertions.assertEquals(ApiVersion.CURRENT, status.get("apiVersion").getAsString());
    Assertions.assertEquals(this.client.loader(), status.get("loader").getAsString());
    Assertions.assertFalse(status.get("worldLoaded").getAsBoolean());
    Assertions.assertFalse(status.get("playerAvailable").getAsBoolean());
    Assertions.assertTrue(
        capabilityIds(status).contains(ToolkitCapability.STATE_CLIENT.capability().id()),
        "The client state capability is not offered at the main menu.");
  }

  @Test
  @DisplayName("Status confirms the loader and versions announced by the session file")
  void statusConfirmsAnnouncedVersions() throws IOException, InterruptedException {
    JsonObject status = this.requestStatus();

    Assertions.assertEquals(this.client.apiVersion(), status.get("apiVersion").getAsString());
    Assertions.assertEquals(
        this.client.toolkitVersion(), status.get("toolkitVersion").getAsString());
    Assertions.assertEquals(
        this.client.minecraftVersion(), status.get("minecraftVersion").getAsString());
    Assertions.assertEquals(this.client.loader(), status.get("loader").getAsString());
  }

  @Test
  @DisplayName("Status reports the test profile the run pinned")
  void statusReportsTheTestProfile() throws IOException, InterruptedException {
    Assertions.assertEquals(
        "test", this.requestStatus().get("runtimeProfile").getAsString(), "runtime_profile");
  }

  @Test
  @DisplayName("Status reports a client the run is allowed to drive")
  void statusReportsFullControlAccess() throws IOException, InterruptedException {
    JsonObject status = this.requestStatus();

    Assertions.assertEquals("full", status.get("controlAccess").getAsString(), "control_access");
    Assertions.assertTrue(
        capabilityIds(status).contains(ToolkitCapability.INPUT_KEY.capability().id()),
        "The key input capability is not offered to a run that drives the client.");
  }

  @Test
  @DisplayName("Status never carries the session secret over the wire")
  void statusNeverCarriesSessionSecret() throws IOException, InterruptedException {
    HttpResponse<String> response = this.sendStatusRequest();

    Assertions.assertEquals(200, response.statusCode());
    Assertions.assertFalse(response.body().contains(this.client.secret()));
  }

  @Test
  @DisplayName("TC-010 A request burst is rate limited while the session stays open")
  void requestBurstIsRateLimited() throws InterruptedException {
    try (ClientWebSocket webSocket =
        ClientWebSocket.authenticatedByHeader(this.client, this.httpClient)) {
      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

      for (int i = 0; i < BURST_REQUEST_COUNT; i++) {
        webSocket.sendRequest("burst-" + i, StatusCommandHandler.COMMAND);
      }

      boolean rateLimited = false;
      for (int i = 0; i < BURST_REQUEST_COUNT; i++) {
        JsonObject message = webSocket.receive();
        if ("error".equals(message.get("type").getAsString())) {
          Assertions.assertEquals(
              ApiErrorCode.RATE_LIMITED.name(),
              message.getAsJsonObject("error").get("code").getAsString());
          rateLimited = true;
        }
      }

      Assertions.assertTrue(
          rateLimited, BURST_REQUEST_COUNT + " requests in a burst were not rate limited.");
      Assertions.assertTrue(webSocket.isOpen());
    }
  }

  private JsonObject requestStatus() throws IOException, InterruptedException {
    HttpResponse<String> response = this.sendStatusRequest();
    Assertions.assertEquals(200, response.statusCode());

    return JsonParser.parseString(response.body()).getAsJsonObject();
  }

  private HttpResponse<String> sendStatusRequest() throws IOException, InterruptedException {
    return this.httpClient.send(
        HttpRequest.newBuilder(this.client.statusUri())
            .header("Authorization", this.client.bearerHeader())
            .GET()
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }
}
