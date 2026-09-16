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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetStateCommandHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CrossLoaderClientTest {

  private static final String GOLDEN_RESOURCE = "/golden/cross-loader-menu.json";
  private static final String GOLDEN_DIRECTORY_PROPERTY = "clientruntime.goldenDirectory";
  private static final String DEFAULT_GOLDEN_DIRECTORY = "build/golden";
  private static final Path RECORDED_FILE =
      Path.of(System.getProperty(GOLDEN_DIRECTORY_PROPERTY, DEFAULT_GOLDEN_DIRECTORY))
          .resolve("cross-loader-menu.json");
  private static final String UNKNOWN_COMMAND = "nothing.here";
  private static final List<String> LOADER_BOUND_FIELDS =
      List.of("loader", "toolkitVersion", "minecraftVersion", "capturedAt", "startedAt");

  private final HttpClient httpClient = HttpClient.newHttpClient();
  private final Gson gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

  private RunningClient client;

  private static JsonElement normalize(JsonElement element, String name) {
    if (element.isJsonObject()) {
      JsonObject normalized = new JsonObject();
      for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
        normalized.add(entry.getKey(), normalize(entry.getValue(), entry.getKey()));
      }

      return normalized;
    }
    if (element.isJsonArray()) {
      JsonArray normalized = new JsonArray();
      for (JsonElement item : element.getAsJsonArray()) {
        normalized.add(normalize(item, name));
      }

      return normalized;
    }
    if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
      return new JsonPrimitive(0);
    }
    if (LOADER_BOUND_FIELDS.contains(name)) {
      return new JsonPrimitive("");
    }

    return element;
  }

  private static JsonObject golden() throws IOException {
    try (InputStream resource = CrossLoaderClientTest.class.getResourceAsStream(GOLDEN_RESOURCE)) {
      Assertions.assertNotNull(
          resource,
          GOLDEN_RESOURCE
              + " is missing. Copy "
              + RECORDED_FILE.toAbsolutePath()
              + " into Common/src/clientTest/resources"
              + GOLDEN_RESOURCE
              + ".");

      return JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8))
          .getAsJsonObject();
    }
  }

  @BeforeEach
  void requireRunningClientAtTheMainMenu() throws IOException, InterruptedException {
    this.client = RunningClient.required();
    Assumptions.assumeTrue(
        ConnectionMode.MENU.name().equals(this.status().get("connectionMode").getAsString()),
        "The golden fixture describes a client that sits at the main menu.");
  }

  @Test
  @DisplayName("TC-013 Every loader answers the same normalized responses at the main menu")
  void everyLoaderAnswersTheSameNormalizedResponses() throws IOException, InterruptedException {
    JsonObject recorded = this.record();
    Files.createDirectories(RECORDED_FILE.getParent());
    Files.writeString(RECORDED_FILE, this.gson.toJson(recorded), StandardCharsets.UTF_8);

    Assertions.assertEquals(
        golden(),
        recorded,
        "The recorded responses are in " + RECORDED_FILE.toAbsolutePath() + ".");
  }

  private JsonObject record() throws IOException, InterruptedException {
    JsonObject recorded = new JsonObject();
    recorded.add(StatusCommandHandler.COMMAND, normalize(this.status(), ""));

    try (ClientWebSocket webSocket =
        ClientWebSocket.authenticatedByHeader(this.client, this.httpClient)) {
      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

      for (String command :
          List.of(
              PlayerStateCommandHandler.COMMAND,
              TargetStateCommandHandler.COMMAND,
              UNKNOWN_COMMAND)) {
        webSocket.sendRequest(command, command);
        recorded.add(command, normalize(webSocket.receive(), ""));
      }
    }

    return recorded;
  }

  private JsonObject status() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.statusUri())
                .header("Authorization", this.client.bearerHeader())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    Assertions.assertEquals(200, response.statusCode());

    return JsonParser.parseString(response.body()).getAsJsonObject();
  }
}
