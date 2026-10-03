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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeProbe;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class AuthenticationClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String WRONG_SECRET = "not-the-session-secret";
  private static final String FOREIGN_ORIGIN = "http://evil.example";
  private static final String FOREIGN_HOST = "evil.example";
  private static final int CONNECT_TIMEOUT_MILLIS = 2000;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private static void assertUnauthorized(JsonValue message) {
    Assertions.assertEquals("error", message.string("type"), message.toString());
    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.name(), message.get("error").string("code"));
  }

  private static String foreignHostHeader(SessionFile session) {
    return FOREIGN_HOST + ":" + session.port();
  }

  @Test
  @DisplayName("TC-003 Status without an authorization header is refused with 401")
  void statusWithoutAuthorizationHeaderIsRefused() throws IOException, InterruptedException {
    Assertions.assertEquals(
        ApiErrorCode.UNAUTHORIZED.httpStatus(), this.requestStatus(null).statusCode());
  }

  @Test
  @DisplayName("TC-003 Status with a wrong secret is refused with 401")
  void statusWithWrongSecretIsRefused() throws IOException, InterruptedException {
    Assertions.assertEquals(
        ApiErrorCode.UNAUTHORIZED.httpStatus(),
        this.requestStatus("Bearer " + WRONG_SECRET).statusCode());
  }

  @Test
  @DisplayName("TC-003 Status with the session secret is answered")
  void statusWithSessionSecretIsAnswered() throws IOException, InterruptedException {
    Assertions.assertEquals(
        HttpURLConnection.HTTP_OK,
        this.requestStatus(CLIENT.session().authorizationHeader()).statusCode());
  }

  @Test
  @DisplayName("TC-003 An authorization header on the upgrade opens the session")
  void authorizationHeaderOpensSession() {
    try (RuntimeProbe probe = RuntimeProbe.authenticated(CLIENT.session())) {
      Assertions.assertEquals("auth.ok", probe.receive().string("type"));
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame opens the session")
  void authenticationFrameOpensSession() {
    try (RuntimeProbe probe = RuntimeProbe.to(CLIENT.session()).open()) {
      probe.sendAuthentication(CLIENT.session().secret());

      Assertions.assertEquals("auth.ok", probe.receive().string("type"));
    }
  }

  @Test
  @DisplayName("TC-003 An authentication frame with a wrong secret is refused")
  void authenticationFrameWithWrongSecretIsRefused() {
    try (RuntimeProbe probe = RuntimeProbe.to(CLIENT.session()).open()) {
      probe.sendAuthentication(WRONG_SECRET);

      assertUnauthorized(probe.receive());
    }
  }

  @Test
  @DisplayName(
      "An upgrade from a foreign origin opens a session that the session secret cannot use")
  void upgradeFromForeignOriginOnlyOpensAPairingSession() {
    SessionFile session = CLIENT.session();

    try (RuntimeProbe probe =
        RuntimeProbe.to(session).withSecret(session.secret()).withOrigin(FOREIGN_ORIGIN).open()) {
      probe.sendRequest("status", CommandContracts.STATUS.command());
      assertUnauthorized(probe.receive());

      probe.sendAuthentication(session.secret());
      assertUnauthorized(probe.receive());
    }
  }

  @Test
  @DisplayName("A status request from a foreign origin is refused with 403")
  void statusFromForeignOriginIsRefused() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(CLIENT.session().statusUri())
                .GET()
                .header("Origin", FOREIGN_ORIGIN)
                .header("Authorization", CLIENT.session().authorizationHeader())
                .build(),
            HttpResponse.BodyHandlers.ofString());

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED.httpStatus(), response.statusCode());
  }

  @Test
  @DisplayName("A status request naming a foreign host is refused before the secret is looked at")
  void statusForForeignHostIsRefused() throws IOException {
    SessionFile session = CLIENT.session();

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED.httpStatus(),
        this.rawStatusCode(
            session.statusUri().getPath(),
            foreignHostHeader(session),
            List.of("Authorization: " + session.authorizationHeader())));
  }

  @Test
  @DisplayName("An upgrade naming a foreign host is refused with 403")
  void upgradeForForeignHostIsRefused() throws IOException {
    SessionFile session = CLIENT.session();

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED.httpStatus(),
        this.rawStatusCode(
            session.webSocketUri().getPath(),
            foreignHostHeader(session),
            List.of(
                "Upgrade: websocket",
                "Connection: Upgrade",
                "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==",
                "Sec-WebSocket-Version: 13",
                "Authorization: " + session.authorizationHeader())));
  }

  @Test
  @DisplayName("A status request naming the loopback host is answered")
  void statusForLoopbackHostIsAnswered() throws IOException {
    SessionFile session = CLIENT.session();

    Assertions.assertEquals(
        HttpURLConnection.HTTP_OK,
        this.rawStatusCode(
            session.statusUri().getPath(),
            "127.0.0.1:" + session.port(),
            List.of("Authorization: " + session.authorizationHeader())));
  }

  private int rawStatusCode(String requestTarget, String hostHeader, List<String> extraHeaders)
      throws IOException {
    StringBuilder request = new StringBuilder();
    request.append("GET ").append(requestTarget).append(" HTTP/1.1\r\n");
    request.append("Host: ").append(hostHeader).append("\r\n");
    extraHeaders.forEach(header -> request.append(header).append("\r\n"));
    request.append("\r\n");

    try (Socket socket = new Socket()) {
      socket.connect(
          new InetSocketAddress(InetAddress.getLoopbackAddress(), CLIENT.session().port()),
          CONNECT_TIMEOUT_MILLIS);
      socket.setSoTimeout(CONNECT_TIMEOUT_MILLIS);
      socket.getOutputStream().write(request.toString().getBytes(StandardCharsets.US_ASCII));
      socket.getOutputStream().flush();

      BufferedReader reader =
          new BufferedReader(
              new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
      String statusLine = reader.readLine();
      Assertions.assertNotNull(statusLine, "The runtime interface answered nothing.");

      return Integer.parseInt(statusLine.split(" ")[1]);
    }
  }

  private HttpResponse<String> requestStatus(String authorizationHeader)
      throws IOException, InterruptedException {
    HttpRequest.Builder request = HttpRequest.newBuilder(CLIENT.session().statusUri()).GET();
    if (authorizationHeader != null) {
      request.header("Authorization", authorizationHeader);
    }

    return this.httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }
}
