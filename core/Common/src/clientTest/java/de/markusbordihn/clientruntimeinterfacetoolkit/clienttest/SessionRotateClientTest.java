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

import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeProbe;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SessionRotateClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final Duration REFUSAL_TIMEOUT = Duration.ofSeconds(1);

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private static SessionFile announcedSession() {
    return SessionDiscovery.fromSystemProperty().orElseThrow().find().orElseThrow();
  }

  private static RuntimeProbe authenticated() {
    RuntimeProbe probe = RuntimeProbe.authenticated(announcedSession());
    Assertions.assertEquals("auth.ok", probe.receive().string("type"));

    return probe;
  }

  private static String rotate(RuntimeProbe probe) {
    probe.sendRequest("rotate", SessionRotateCommandHandler.COMMAND);
    JsonValue message = probe.receive();
    Assertions.assertEquals("response", message.string("type"), message.toString());

    return message.get("result").string("secret");
  }

  @Test
  @DisplayName("TC-014 A rotated secret replaces the old one everywhere at once")
  void rotatedSecretReplacesTheOldOneEverywhere() throws IOException, InterruptedException {
    SessionFile announced = announcedSession();

    try (RuntimeProbe probe = authenticated()) {
      probe.sendRequest("rotate", SessionRotateCommandHandler.COMMAND);
      JsonValue result = probe.receive().get("result");
      String rotatedSecret = result.string("secret");

      Assertions.assertNotEquals(announced.secret(), rotatedSecret);
      Assertions.assertFalse(result.string("rotatedAt").isBlank());

      SessionFile rewritten = announcedSession();
      Assertions.assertEquals(rotatedSecret, rewritten.secret());
      Assertions.assertEquals(announced.port(), rewritten.port());

      Assertions.assertEquals(
          ApiErrorCode.UNAUTHORIZED.httpStatus(),
          this.statusStatusCode(announced, announced.authorizationHeader()));
      Assertions.assertEquals(
          HttpURLConnection.HTTP_OK,
          this.statusStatusCode(rewritten, rewritten.authorizationHeader()));

      probe.sendRequest("after-rotate", CommandContracts.STATUS.command());
      Assertions.assertEquals("response", probe.receive().string("type"));
    }
  }

  @Test
  @DisplayName("TC-014 A new session cannot authenticate with a secret that was rotated away")
  void newSessionCannotAuthenticateWithARotatedSecret() {
    String previousSecret = announcedSession().secret();

    try (RuntimeProbe probe = authenticated()) {
      rotate(probe);
    }

    try (RuntimeProbe probe =
        RuntimeProbe.to(announcedSession()).withSecret(previousSecret).open()) {
      Assertions.assertTrue(
          probe.receiveWithin(REFUSAL_TIMEOUT).isEmpty(),
          "The rotated secret still authenticated a new session.");

      probe.sendAuthentication(previousSecret);
      JsonValue refusal = probe.receive();

      Assertions.assertEquals("error", refusal.string("type"), refusal.toString());
      Assertions.assertEquals(
          ApiErrorCode.UNAUTHORIZED.name(), refusal.get("error").string("code"));
    }
  }

  @Test
  @DisplayName("The rotated secret never leaves the session it was asked for")
  void rotatedSecretNeverLeavesTheAskingSession() throws IOException, InterruptedException {
    try (RuntimeProbe probe = authenticated()) {
      String rotatedSecret = rotate(probe);

      HttpResponse<String> status =
          this.requestStatus(announcedSession(), "Bearer " + rotatedSecret);

      Assertions.assertEquals(HttpURLConnection.HTTP_OK, status.statusCode());
      Assertions.assertFalse(status.body().contains(rotatedSecret));
    }
  }

  private int statusStatusCode(SessionFile session, String authorizationHeader)
      throws IOException, InterruptedException {
    return this.requestStatus(session, authorizationHeader).statusCode();
  }

  private HttpResponse<String> requestStatus(SessionFile session, String authorizationHeader)
      throws IOException, InterruptedException {
    return this.httpClient.send(
        HttpRequest.newBuilder(session.statusUri())
            .header("Authorization", authorizationHeader)
            .GET()
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }
}
