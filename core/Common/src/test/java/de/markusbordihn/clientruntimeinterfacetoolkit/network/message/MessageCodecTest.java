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

package de.markusbordihn.clientruntimeinterfacetoolkit.network.message;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationOkMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ErrorMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.EventMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.InboundMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ResponseMessage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MessageCodecTest {

  @Test
  @DisplayName("Request with parameters is parsed")
  void requestWithParametersIsParsed() {
    InboundMessage message =
        MessageCodec.parse(
            "{\"id\":\"r1\",\"type\":\"request\",\"command\":\"status.get\","
                + "\"params\":{\"verbose\":true}}");

    RequestMessage request = Assertions.assertInstanceOf(RequestMessage.class, message);
    Assertions.assertEquals("r1", request.id());
    Assertions.assertEquals("status.get", request.command());
    Assertions.assertTrue(request.params().get("verbose").getAsBoolean());
  }

  @Test
  @DisplayName("Request without parameters yields an empty parameter object")
  void requestWithoutParametersYieldsEmptyObject() {
    RequestMessage request =
        Assertions.assertInstanceOf(
            RequestMessage.class,
            MessageCodec.parse("{\"type\":\"request\",\"command\":\"status.get\"}"));

    Assertions.assertNull(request.id());
    Assertions.assertTrue(request.params().entrySet().isEmpty());
  }

  @Test
  @DisplayName("Authentication message is parsed")
  void authenticationMessageIsParsed() {
    AuthenticationMessage message =
        Assertions.assertInstanceOf(
            AuthenticationMessage.class,
            MessageCodec.parse("{\"type\":\"auth\",\"secret\":\"s3cr3t\"}"));

    Assertions.assertEquals("s3cr3t", message.secret());
  }

  @Test
  @DisplayName("Authentication message never exposes the secret in its string form")
  void authenticationMessageHidesSecret() {
    AuthenticationMessage message = new AuthenticationMessage("s3cr3t");

    Assertions.assertFalse(message.toString().contains("s3cr3t"));
  }

  @Test
  @DisplayName("Malformed messages are refused with INVALID_PARAMS")
  void malformedMessagesAreRefused() {
    this.assertInvalid("not json");
    this.assertInvalid("[]");
    this.assertInvalid("\"text\"");
    this.assertInvalid("{}");
    this.assertInvalid("{\"type\":\"nonsense\"}");
    this.assertInvalid("{\"type\":\"request\"}");
    this.assertInvalid("{\"type\":\"request\",\"command\":\"\"}");
    this.assertInvalid("{\"type\":\"request\",\"command\":\"status.get\",\"id\":7}");
    this.assertInvalid("{\"type\":\"request\",\"command\":\"status.get\",\"params\":[]}");
    this.assertInvalid("{\"type\":\"auth\"}");
  }

  @Test
  @DisplayName("Response envelope carries id, command and result")
  void responseEnvelopeCarriesResult() {
    JsonObject result = new JsonObject();
    result.addProperty("connectionMode", "MENU");

    JsonObject encoded =
        this.parseEncoded(MessageCodec.encode(new ResponseMessage("r1", "status.get", result)));

    Assertions.assertEquals("r1", encoded.get("id").getAsString());
    Assertions.assertEquals("response", encoded.get("type").getAsString());
    Assertions.assertEquals("status.get", encoded.get("command").getAsString());
    Assertions.assertEquals(
        "MENU", encoded.getAsJsonObject("result").get("connectionMode").getAsString());
  }

  @Test
  @DisplayName("Error envelope carries the wire error code")
  void errorEnvelopeCarriesWireCode() {
    JsonObject encoded =
        this.parseEncoded(
            MessageCodec.encode(
                new ErrorMessage("r1", "status.get", ApiError.unknownCommand("status.nope"))));

    Assertions.assertEquals("error", encoded.get("type").getAsString());
    Assertions.assertEquals(
        ApiErrorCode.UNKNOWN_COMMAND.name(),
        encoded.getAsJsonObject("error").get("code").getAsString());
    Assertions.assertTrue(
        encoded.getAsJsonObject("error").get("message").getAsString().contains("status.nope"));
  }

  @Test
  @DisplayName("Error envelope omits id and command when they are unknown")
  void errorEnvelopeOmitsUnknownFields() {
    JsonObject encoded =
        this.parseEncoded(MessageCodec.encode(new ErrorMessage(null, null, ApiError.internal())));

    Assertions.assertFalse(encoded.has("id"));
    Assertions.assertFalse(encoded.has("command"));
  }

  @Test
  @DisplayName("Event envelope carries the sequence number and the game tick")
  void eventEnvelopeCarriesSequence() {
    JsonObject encoded =
        this.parseEncoded(
            MessageCodec.encode(new EventMessage("state.changed", 7, 90000L, new JsonObject())));

    Assertions.assertEquals("event", encoded.get("type").getAsString());
    Assertions.assertEquals("state.changed", encoded.get("event").getAsString());
    Assertions.assertEquals(7, encoded.get("sequence").getAsLong());
    Assertions.assertEquals(90000L, encoded.get("gameTick").getAsLong());
  }

  @Test
  @DisplayName("Event envelope keeps the game tick null outside a world")
  void eventEnvelopeKeepsGameTickNull() {
    JsonObject encoded =
        this.parseEncoded(
            MessageCodec.encode(
                new EventMessage("lifecycle.world.unloaded", 8, null, new JsonObject())));

    Assertions.assertTrue(encoded.has("gameTick"));
    Assertions.assertTrue(encoded.get("gameTick").isJsonNull());
  }

  @Test
  @DisplayName("Authentication acknowledgement carries the session id and api version")
  void authenticationAcknowledgementCarriesSessionId() {
    JsonObject encoded =
        this.parseEncoded(
            MessageCodec.encode(new AuthenticationOkMessage("s1", ApiVersion.CURRENT)));

    Assertions.assertEquals("auth.ok", encoded.get("type").getAsString());
    Assertions.assertEquals("s1", encoded.get("sessionId").getAsString());
    Assertions.assertEquals(ApiVersion.CURRENT, encoded.get("apiVersion").getAsString());
  }

  private void assertInvalid(String text) {
    InvalidMessageException exception =
        Assertions.assertThrows(
            InvalidMessageException.class, () -> MessageCodec.parse(text), text);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, exception.error().code());
  }

  private JsonObject parseEncoded(String encoded) {
    return JsonParser.parseString(encoded).getAsJsonObject();
  }
}
