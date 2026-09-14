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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.net.http.HttpClient;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenStateClientTest {

  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String TITLE_SCREEN_ID = "minecraft:title";
  private static final long OBSERVATION_TIMEOUT_MILLIS = 180_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;
  private static final int GRAB_SAMPLE_COUNT = 12;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-011 At the menu the title screen is reported as a non container screen")
  void titleScreenIsReportedAtTheMenu() throws InterruptedException {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(), "A client test scenario drives the client into a world.");

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject screen = this.screenState(webSocket);

      Assertions.assertTrue(screen.get("open").getAsBoolean(), screen.toString());
      Assertions.assertEquals(TITLE_SCREEN_ID, screen.get("id").getAsString());
      Assertions.assertFalse(screen.get("isContainerScreen").getAsBoolean(), screen.toString());
    }
  }

  @Test
  @DisplayName("TC-011 In a world the scenario client is observed without any screen open")
  void noScreenIsReportedInAWorld() throws InterruptedException {
    this.assumeScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject screen =
          this.awaitScreen(
              webSocket, reported -> !reported.get("open").getAsBoolean(), "no screen open");

      Assertions.assertFalse(screen.has("id"), screen.toString());
      Assertions.assertFalse(screen.has("isContainerScreen"), screen.toString());
    }
  }

  @Test
  @DisplayName("TC-011 In a world an open inventory is reported as a container screen")
  void containerScreenIsReportedInAWorld() throws InterruptedException {
    this.assumeScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject screen =
          this.awaitScreen(
              webSocket,
              reported ->
                  reported.get("open").getAsBoolean()
                      && reported.get("isContainerScreen").getAsBoolean(),
              "a container screen open");

      Assertions.assertEquals(INVENTORY_SCREEN_ID, screen.get("id").getAsString());
      Assertions.assertFalse(screen.get("isPauseScreen").getAsBoolean(), screen.toString());
      Assertions.assertFalse(screen.get("title").getAsString().isBlank(), screen.toString());
    }
  }

  @Test
  @DisplayName("TC-011 An unattended scenario client never captures the desktop mouse")
  void mouseStaysFreeWhileTheScenarioRuns() throws InterruptedException {
    this.assumeScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      for (int sample = 0; sample < GRAB_SAMPLE_COUNT; sample++) {
        JsonObject window = this.stateResult(webSocket).getAsJsonObject("window");

        Assertions.assertFalse(window.get("mouseGrabbed").getAsBoolean(), window.toString());
        Thread.sleep(POLL_INTERVAL_MILLIS);
      }
    }
  }

  private void assumeScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.requested().observableChanges(),
        "Only a scenario that acts on its own walks into a world and opens a screen there.");
  }

  private JsonObject awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    JsonObject screen = this.screenState(webSocket);
    while (!matches.test(screen)) {
      if (System.currentTimeMillis() > deadline) {
        return Assertions.fail(
            "The client never reported "
                + expectation
                + " within "
                + OBSERVATION_TIMEOUT_MILLIS
                + " ms, last report "
                + screen);
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      screen = this.screenState(webSocket);
    }

    return screen;
  }

  private JsonObject screenState(ClientWebSocket webSocket) throws InterruptedException {
    return this.stateResult(webSocket).getAsJsonObject("screen");
  }

  private JsonObject stateResult(ClientWebSocket webSocket) throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      webSocket.sendRequest("screen-state", ScreenStateCommandHandler.COMMAND);

      JsonObject message = webSocket.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

      return message.getAsJsonObject("result");
    }

    return Assertions.fail("The screen state stayed rate limited for every attempt.");
  }

  private ClientWebSocket openSession() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }
}
