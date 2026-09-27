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
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ContractClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private static List<String> commandNames(JsonValue contract) {
    return contract.list("commands").stream().map(command -> command.string("command")).toList();
  }

  private static JsonObject shippedContract() throws IOException {
    try (InputStream resource = ContractResource.open()) {
      Assertions.assertNotNull(resource, ContractResource.PATH + " is missing from the mod jar.");

      return JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8))
          .getAsJsonObject();
    }
  }

  private static JsonObject asTree(JsonValue value) {
    return JsonParser.parseString(value.toJson()).getAsJsonObject();
  }

  @Test
  @DisplayName("TC-013 The contract endpoint answers the catalog over plain HTTP")
  void contractEndpointAnswersTheCatalog() {
    JsonValue contract = CLIENT.contract();

    Assertions.assertEquals(ApiVersion.CURRENT, contract.string("apiVersion"));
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
            HttpRequest.newBuilder(CLIENT.session().contractUri()).GET().build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.httpStatus(), response.statusCode());
    Assertions.assertFalse(response.body().contains(CLIENT.session().secret()));
  }

  @Test
  @DisplayName("The contract endpoint refuses a method other than GET")
  void contractEndpointRefusesAnotherMethod() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(CLIENT.session().contractUri())
                .header("Authorization", CLIENT.session().authorizationHeader())
                .POST(HttpRequest.BodyPublishers.noBody())
                .build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(HttpURLConnection.HTTP_BAD_METHOD, response.statusCode());
  }

  @Test
  @DisplayName("TC-013 The contract is the same over the WebSocket as over HTTP")
  void contractIsTheSameOverTheWebSocket() {
    JsonObject overHttp = asTree(CLIENT.contract());

    Assertions.assertEquals(overHttp, asTree(CLIENT.run(ContractCommandHandler.COMMAND)));
  }

  @Test
  @DisplayName("TC-013 The running client answers the contract that ships in its jar")
  void runningClientAnswersTheShippedContract() throws IOException {
    Assertions.assertEquals(shippedContract(), asTree(CLIENT.contract()));
  }
}
