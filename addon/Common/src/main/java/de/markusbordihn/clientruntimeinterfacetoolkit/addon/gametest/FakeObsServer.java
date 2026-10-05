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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsAuthentication;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsProtocolHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsEndpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOpCode;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

final class FakeObsServer implements AutoCloseable {

  static final String SALT = "gametest-salt";
  static final String CHALLENGE = "gametest-challenge";

  private static final String HOST = "127.0.0.1";
  private static final String WEBSOCKET_PATH = "/";
  private static final String THREAD_POOL_NAME = Constants.MOD_ID + "-fake-obs";
  private static final String AUTHENTICATION_FAILED = "Authentication failed.";
  private static final int MAXIMUM_FRAME_BYTES = 65536;
  private static final int REQUEST_SUCCESS_CODE = 100;
  private static final long SHUTDOWN_TIMEOUT_MILLIS = 3000L;

  private final String password;
  private final EventLoopGroup eventLoopGroup;
  private final Channel serverChannel;

  private FakeObsServer(String password) {
    this.password = password;
    this.eventLoopGroup =
        new NioEventLoopGroup(1, new DefaultThreadFactory(THREAD_POOL_NAME, true));
    try {
      this.serverChannel =
          new ServerBootstrap()
              .group(this.eventLoopGroup)
              .channel(NioServerSocketChannel.class)
              .childHandler(new PipelineInitializer())
              .bind(HOST, 0)
              .syncUninterruptibly()
              .channel();
    } catch (RuntimeException e) {
      this.eventLoopGroup.shutdownGracefully(0, SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
      throw e;
    }
  }

  static FakeObsServer withoutPassword() {
    return new FakeObsServer(null);
  }

  static FakeObsServer withPassword(String password) {
    return new FakeObsServer(password);
  }

  private static void send(ChannelHandlerContext context, ObsOpCode opCode, JsonObject data) {
    JsonObject message = new JsonObject();
    message.addProperty("op", opCode.code());
    message.add("d", data);
    context.writeAndFlush(new TextWebSocketFrame(message.toString()));
  }

  ObsEndpoint endpoint() {
    return new ObsEndpoint(HOST, ((InetSocketAddress) this.serverChannel.localAddress()).getPort());
  }

  @Override
  public void close() {
    this.serverChannel.close().awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
    this.eventLoopGroup
        .shutdownGracefully(0, SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        .awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
  }

  private final class PipelineInitializer extends ChannelInitializer<SocketChannel> {

    @Override
    protected void initChannel(SocketChannel socketChannel) {
      socketChannel
          .pipeline()
          .addLast(new HttpServerCodec())
          .addLast(new HttpObjectAggregator(MAXIMUM_FRAME_BYTES))
          .addLast(new WebSocketServerProtocolHandler(WEBSOCKET_PATH))
          .addLast(new SessionHandler());
    }
  }

  private final class SessionHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    @Override
    public void userEventTriggered(ChannelHandlerContext context, Object event) {
      if (!(event instanceof WebSocketServerProtocolHandler.HandshakeComplete)) {
        context.fireUserEventTriggered(event);

        return;
      }

      JsonObject hello = new JsonObject();
      hello.addProperty("obsWebSocketVersion", "5.0.0");
      hello.addProperty("rpcVersion", 1);
      if (FakeObsServer.this.password != null) {
        JsonObject authentication = new JsonObject();
        authentication.addProperty("challenge", CHALLENGE);
        authentication.addProperty("salt", SALT);
        hello.add("authentication", authentication);
      }
      send(context, ObsOpCode.HELLO, hello);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext context, TextWebSocketFrame frame) {
      JsonObject message = JsonParser.parseString(frame.text()).getAsJsonObject();
      int opCode = message.get("op").getAsInt();
      JsonObject data = message.getAsJsonObject("d");
      if (opCode == ObsOpCode.IDENTIFY.code()) {
        this.identify(context, data);
      } else if (opCode == ObsOpCode.REQUEST.code()) {
        this.respond(context, data);
      }
    }

    private void identify(ChannelHandlerContext context, JsonObject data) {
      String password = FakeObsServer.this.password;
      if (password != null) {
        String expected = ObsAuthentication.authenticationString(password, SALT, CHALLENGE);
        String received =
            data.has("authentication") ? data.get("authentication").getAsString() : "";
        if (!expected.equals(received)) {
          context
              .writeAndFlush(
                  new CloseWebSocketFrame(
                      ObsProtocolHandler.AUTHENTICATION_REJECTED_CLOSE_CODE, AUTHENTICATION_FAILED))
              .addListener(ChannelFutureListener.CLOSE);

          return;
        }
      }

      JsonObject identified = new JsonObject();
      identified.addProperty("negotiatedRpcVersion", 1);
      send(context, ObsOpCode.IDENTIFIED, identified);
    }

    private void respond(ChannelHandlerContext context, JsonObject request) {
      JsonObject requestStatus = new JsonObject();
      requestStatus.addProperty("result", true);
      requestStatus.addProperty("code", REQUEST_SUCCESS_CODE);

      JsonObject response = new JsonObject();
      response.add("requestType", request.get("requestType"));
      response.add("requestId", request.get("requestId"));
      response.add("requestStatus", requestStatus);
      response.add("responseData", new JsonObject());
      send(context, ObsOpCode.REQUEST_RESPONSE, response);
    }
  }
}
