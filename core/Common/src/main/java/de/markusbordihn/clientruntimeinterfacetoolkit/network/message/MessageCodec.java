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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationOkMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ErrorMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.EventMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.InboundMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ResponseMessage;

public final class MessageCodec {

  private static final Gson GSON =
      new GsonBuilder().disableHtmlEscaping().serializeNulls().create();

  private MessageCodec() {}

  public static InboundMessage parse(String text) {
    JsonObject root = parseObject(text);
    String type = requiredString(root, "type");
    return switch (type) {
      case "request" -> parseRequest(root);
      case "auth" -> new AuthenticationMessage(requiredString(root, "secret"));
      default -> throw invalid("Unknown message type: " + type);
    };
  }

  public static String encode(ResponseMessage message) {
    JsonObject root = new JsonObject();
    addOptionalId(root, message.id());
    root.addProperty("type", "response");
    root.addProperty("command", message.command());
    root.add("result", message.result());
    return GSON.toJson(root);
  }

  public static String encode(ErrorMessage message) {
    JsonObject root = new JsonObject();
    addOptionalId(root, message.id());
    root.addProperty("type", "error");
    if (message.command() != null) {
      root.addProperty("command", message.command());
    }
    root.add("error", encodeError(message.error()));
    return GSON.toJson(root);
  }

  public static String encode(EventMessage message) {
    JsonObject root = new JsonObject();
    root.addProperty("type", "event");
    root.addProperty("event", message.event());
    root.addProperty("sequence", message.sequence());
    root.addProperty("gameTick", message.gameTick());
    root.add("data", message.data());
    return GSON.toJson(root);
  }

  public static String encode(AuthenticationOkMessage message) {
    JsonObject root = new JsonObject();
    root.addProperty("type", "auth.ok");
    root.addProperty("sessionId", message.sessionId());
    root.addProperty("apiVersion", message.apiVersion());
    return GSON.toJson(root);
  }

  public static JsonObject encodeError(ApiError error) {
    JsonObject body = new JsonObject();
    body.addProperty("code", error.code().name());
    body.addProperty("message", error.message());
    if (error.data() != null) {
      body.add("data", error.data());
    }

    return body;
  }

  public static String toJson(JsonElement element) {
    return GSON.toJson(element);
  }

  private static RequestMessage parseRequest(JsonObject root) {
    String command = requiredString(root, "command");
    JsonElement params = root.get("params");
    if (params == null || params.isJsonNull()) {
      return new RequestMessage(optionalId(root), command, new JsonObject());
    }

    if (!params.isJsonObject()) {
      throw invalid("Field params must be an object.");
    }

    return new RequestMessage(optionalId(root), command, params.getAsJsonObject());
  }

  private static JsonObject parseObject(String text) {
    JsonElement root;
    try {
      root = JsonParser.parseString(text);
    } catch (JsonParseException e) {
      throw invalid("Message is not valid JSON.");
    }

    if (!root.isJsonObject()) {
      throw invalid("Message must be a JSON object.");
    }

    return root.getAsJsonObject();
  }

  private static String optionalId(JsonObject root) {
    JsonElement id = root.get("id");
    if (id == null || id.isJsonNull()) {
      return null;
    }

    if (!id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) {
      throw invalid("Field id must be a string.");
    }

    return id.getAsString();
  }

  private static String requiredString(JsonObject root, String field) {
    JsonElement value = root.get(field);
    if (value == null
        || !value.isJsonPrimitive()
        || !value.getAsJsonPrimitive().isString()
        || value.getAsString().isEmpty()) {
      throw invalid("Field " + field + " must be a non empty string.");
    }

    return value.getAsString();
  }

  private static void addOptionalId(JsonObject root, String id) {
    if (id != null) {
      root.addProperty("id", id);
    }
  }

  private static InvalidMessageException invalid(String detail) {
    return new InvalidMessageException(ApiError.invalidParams(detail));
  }
}
