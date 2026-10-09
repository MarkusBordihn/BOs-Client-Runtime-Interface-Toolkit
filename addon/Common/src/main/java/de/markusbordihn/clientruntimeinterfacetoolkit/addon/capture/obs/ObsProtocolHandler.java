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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOpCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOutputState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsRecordStateChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsStats;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import io.netty.handler.timeout.IdleStateEvent;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsProtocolHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

  public static final int AUTHENTICATION_REJECTED_CLOSE_CODE = 4009;

  static final String KEY_OP = "op";
  static final String KEY_DATA = "d";
  static final String KEY_AUTHENTICATION = "authentication";
  static final String KEY_CHALLENGE = "challenge";
  static final String KEY_SALT = "salt";
  static final String KEY_RPC_VERSION = "rpcVersion";
  static final String KEY_REQUEST_ID = "requestId";
  static final String KEY_REQUEST_TYPE = "requestType";
  static final String KEY_REQUEST_DATA = "requestData";
  static final String KEY_REQUEST_STATUS = "requestStatus";
  static final String KEY_RESULT = "result";
  static final String KEY_COMMENT = "comment";
  static final String KEY_RESPONSE_DATA = "responseData";
  static final String KEY_EVENT_SUBSCRIPTIONS = "eventSubscriptions";
  static final String KEY_EVENT_TYPE = "eventType";
  static final String KEY_EVENT_DATA = "eventData";
  static final String KEY_OUTPUT_STATE = "outputState";
  static final String KEY_OUTPUT_PATH = "outputPath";
  static final String KEY_OUTPUT_TIMECODE = "outputTimecode";
  static final String KEY_ACTIVE_FPS = "activeFps";
  static final String KEY_AVERAGE_FRAME_RENDER_TIME = "averageFrameRenderTime";
  static final String KEY_RENDER_SKIPPED_FRAMES = "renderSkippedFrames";
  static final String KEY_RENDER_TOTAL_FRAMES = "renderTotalFrames";
  static final String KEY_OUTPUT_SKIPPED_FRAMES = "outputSkippedFrames";
  static final String KEY_OUTPUT_TOTAL_FRAMES = "outputTotalFrames";
  static final String EVENT_RECORD_STATE_CHANGED = "RecordStateChanged";
  static final int RPC_VERSION = 1;

  // obs-websocket 5 EventSubscription::Outputs, the category that carries RecordStateChanged.
  static final int OUTPUT_EVENTS = 1 << 6;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsConnection connection;

  ObsProtocolHandler(ObsConnection connection) {
    this.connection = connection;
  }

  static JsonObject message(ObsOpCode opCode, JsonObject data) {
    JsonObject message = new JsonObject();
    message.addProperty(KEY_OP, opCode.code());
    message.add(KEY_DATA, data);

    return message;
  }

  static JsonObject requestMessage(String requestId, String requestType, JsonObject requestData) {
    JsonObject data = new JsonObject();
    data.addProperty(KEY_REQUEST_ID, requestId);
    data.addProperty(KEY_REQUEST_TYPE, requestType);
    data.add(KEY_REQUEST_DATA, requestData);

    return message(ObsOpCode.REQUEST, data);
  }

  static JsonObject identifyData(String password, JsonObject hello) {
    JsonObject data = new JsonObject();
    data.addProperty(KEY_RPC_VERSION, RPC_VERSION);
    data.addProperty(KEY_EVENT_SUBSCRIPTIONS, OUTPUT_EVENTS);

    JsonObject authentication = objectOrNull(hello, KEY_AUTHENTICATION);
    if (authentication == null) {
      return data;
    }

    String authenticationString =
        ObsAuthentication.authenticationString(
            password,
            stringOrEmpty(authentication, KEY_SALT),
            stringOrEmpty(authentication, KEY_CHALLENGE));
    if (!authenticationString.isEmpty()) {
      data.addProperty(KEY_AUTHENTICATION, authenticationString);
    }

    return data;
  }

  static ObsRecordStateChange recordStateChange(JsonObject event) {
    if (!EVENT_RECORD_STATE_CHANGED.equals(stringOrEmpty(event, KEY_EVENT_TYPE))) {
      return null;
    }

    JsonObject eventData = objectOrNull(event, KEY_EVENT_DATA);
    String outputPath = stringOrEmpty(eventData, KEY_OUTPUT_PATH);

    return new ObsRecordStateChange(
        ObsOutputState.of(stringOrEmpty(eventData, KEY_OUTPUT_STATE)),
        outputPath.isEmpty() ? null : outputPath);
  }

  static ObsStats stats(JsonObject response) {
    JsonObject responseData = objectOrNull(response, KEY_RESPONSE_DATA);

    return new ObsStats(
        numberOrZero(responseData, KEY_ACTIVE_FPS).doubleValue(),
        numberOrZero(responseData, KEY_AVERAGE_FRAME_RENDER_TIME).doubleValue(),
        numberOrZero(responseData, KEY_RENDER_SKIPPED_FRAMES).longValue(),
        numberOrZero(responseData, KEY_RENDER_TOTAL_FRAMES).longValue(),
        numberOrZero(responseData, KEY_OUTPUT_SKIPPED_FRAMES).longValue(),
        numberOrZero(responseData, KEY_OUTPUT_TOTAL_FRAMES).longValue());
  }

  static String responseString(JsonObject response, String key) {
    String value = stringOrEmpty(objectOrNull(response, KEY_RESPONSE_DATA), key);

    return value.isEmpty() ? null : value;
  }

  static List<String> responseStrings(JsonObject response, String arrayKey) {
    return responseArray(response, arrayKey).stream()
        .filter(JsonElement::isJsonPrimitive)
        .map(JsonElement::getAsString)
        .toList();
  }

  static List<String> responseObjectStrings(JsonObject response, String arrayKey, String key) {
    return responseArray(response, arrayKey).stream()
        .filter(JsonElement::isJsonObject)
        .map(element -> stringOrEmpty(element.getAsJsonObject(), key))
        .filter(value -> !value.isEmpty())
        .toList();
  }

  private static List<JsonElement> responseArray(JsonObject response, String arrayKey) {
    JsonObject responseData = objectOrNull(response, KEY_RESPONSE_DATA);
    if (responseData == null
        || !responseData.has(arrayKey)
        || !responseData.get(arrayKey).isJsonArray()) {
      return List.of();
    }

    return responseData.getAsJsonArray(arrayKey).asList();
  }

  static JsonObject objectOrNull(JsonObject object, String key) {
    if (object == null || !object.has(key) || !object.get(key).isJsonObject()) {
      return null;
    }

    return object.getAsJsonObject(key);
  }

  static String stringOrEmpty(JsonObject object, String key) {
    if (object == null || !object.has(key) || !object.get(key).isJsonPrimitive()) {
      return "";
    }

    return object.get(key).getAsString();
  }

  static Number numberOrZero(JsonObject object, String key) {
    if (object == null
        || !object.has(key)
        || !object.get(key).isJsonPrimitive()
        || !object.getAsJsonPrimitive(key).isNumber()) {
      return 0;
    }

    return object.get(key).getAsNumber();
  }

  @Override
  public void userEventTriggered(ChannelHandlerContext context, Object event) {
    if (event == WebSocketClientProtocolHandler.ClientHandshakeStateEvent.HANDSHAKE_COMPLETE) {
      this.connection.handshakeComplete();
    } else if (event instanceof IdleStateEvent) {
      context.writeAndFlush(new PingWebSocketFrame());
    }
    context.fireUserEventTriggered(event);
  }

  @Override
  public void channelInactive(ChannelHandlerContext context) {
    this.connection.channelClosed();
    context.fireChannelInactive();
  }

  @Override
  public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
    this.connection.connectionFailed(cause);
    context.close();
  }

  @Override
  protected void channelRead0(ChannelHandlerContext context, WebSocketFrame frame) {
    if (frame instanceof CloseWebSocketFrame closeFrame) {
      this.connection.closeFrameReceived(closeFrame.statusCode(), closeFrame.reasonText());
      context.close();

      return;
    }

    if (!(frame instanceof TextWebSocketFrame textFrame)) {
      return;
    }

    JsonObject message;
    try {
      message = JsonParser.parseString(textFrame.text()).getAsJsonObject();
    } catch (JsonSyntaxException | IllegalStateException e) {
      log.debug("OBS sent a frame that is not an obs-websocket message.");

      return;
    }

    ObsOpCode opCode = message.has(KEY_OP) ? ObsOpCode.of(message.get(KEY_OP).getAsInt()) : null;
    if (opCode == null) {
      return;
    }

    JsonObject data = objectOrNull(message, KEY_DATA);
    switch (opCode) {
      case HELLO -> this.connection.helloReceived(context, data);
      case IDENTIFIED -> this.connection.identified();
      case EVENT -> this.connection.eventReceived(data);
      case REQUEST_RESPONSE -> this.connection.responseReceived(data);
      default -> log.debug("OBS sent the unexpected operation {}.", opCode);
    }
  }
}
