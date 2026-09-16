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
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContractClientTest {

  private static final String REQUEST_ID = "contract";

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static List<String> commandNames(JsonObject contract) {
    List<String> names = new ArrayList<>();
    for (JsonElement command : contract.getAsJsonArray("commands")) {
      names.add(command.getAsJsonObject().get("command").getAsString());
    }

    return names;
  }

  private static JsonObject shippedContract() throws IOException {
    try (InputStream resource = ContractResource.open()) {
      Assertions.assertNotNull(resource, ContractResource.PATH + " is missing from the mod jar.");

      return JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8))
          .getAsJsonObject();
    }
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-013 The contract endpoint answers the catalog over plain HTTP")
  void contractEndpointAnswersTheCatalog() throws IOException, InterruptedException {
    JsonObject contract = this.requestContract();

    Assertions.assertEquals(ApiVersion.CURRENT, contract.get("apiVersion").getAsString());
    Assertions.assertTrue(
        commandNames(contract)
            .containsAll(
                List.of(
                    StatusCommandHandler.COMMAND,
                    ContractCommandHandler.COMMAND,
                    DiagnosticsCommandHandler.COMMAND,
                    SessionRotateCommandHandler.COMMAND)));
  }

  @Test
  @DisplayName("The contract endpoint refuses a request without the session secret")
  void contractEndpointRefusesAnUnauthenticatedRequest() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.contractUri()).GET().build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.httpStatus(), response.statusCode());
    Assertions.assertFalse(response.body().contains(this.client.secret()));
  }

  @Test
  @DisplayName("The contract endpoint refuses a method other than GET")
  void contractEndpointRefusesAnotherMethod() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.contractUri())
                .header("Authorization", this.client.bearerHeader())
                .POST(HttpRequest.BodyPublishers.noBody())
                .build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(HttpURLConnection.HTTP_BAD_METHOD, response.statusCode());
  }

  @Test
  @DisplayName("TC-013 The contract is the same over the WebSocket as over HTTP")
  void contractIsTheSameOverTheWebSocket() throws IOException, InterruptedException {
    JsonObject overHttp = this.requestContract();

    try (ClientWebSocket webSocket =
        ClientWebSocket.authenticatedByHeader(this.client, this.httpClient)) {
      Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());
      webSocket.sendRequest(REQUEST_ID, ContractCommandHandler.COMMAND);
      JsonObject message = webSocket.receive();

      Assertions.assertEquals("response", message.get("type").getAsString());
      Assertions.assertEquals(overHttp, message.getAsJsonObject("result"));
    }
  }

  @Test
  @DisplayName("TC-013 The running client answers the contract that ships in its jar")
  void runningClientAnswersTheShippedContract() throws IOException, InterruptedException {
    Assertions.assertEquals(shippedContract(), this.requestContract());
  }

  private JsonObject requestContract() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.contractUri())
                .header("Authorization", this.client.bearerHeader())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    Assertions.assertEquals(200, response.statusCode());

    return JsonParser.parseString(response.body()).getAsJsonObject();
  }
}
