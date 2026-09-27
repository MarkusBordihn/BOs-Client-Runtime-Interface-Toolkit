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

package de.markusbordihn.clientruntimeinterfacetoolkit.network.obs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.obs.ObsOpCode;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import io.netty.handler.timeout.IdleStateEvent;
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
  static final int RPC_VERSION = 1;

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
    data.add(KEY_REQUEST_DATA, requestData == null ? new JsonObject() : requestData);

    return message(ObsOpCode.REQUEST, data);
  }

  static JsonObject identifyData(String password, JsonObject hello) {
    JsonObject data = new JsonObject();
    data.addProperty(KEY_RPC_VERSION, RPC_VERSION);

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
      case REQUEST_RESPONSE -> this.connection.responseReceived(data);
      default -> log.debug("OBS sent the unexpected operation {}.", opCode);
    }
  }
}
