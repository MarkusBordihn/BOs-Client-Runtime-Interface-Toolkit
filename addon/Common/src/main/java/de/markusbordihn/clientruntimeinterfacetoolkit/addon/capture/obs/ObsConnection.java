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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsEndpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsOpCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsRecordStateChange;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshakerFactory;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ObsConnection implements ObsRequestSender {

  public static final int CONNECT_TIMEOUT_MILLIS = 3000;
  public static final int IDLE_PING_SECONDS = 30;
  public static final int MAXIMUM_PENDING_MESSAGES = 16;
  public static final int MAXIMUM_FRAME_BYTES = 262144;

  private static final long SHUTDOWN_QUIET_PERIOD_MILLIS = 1000L;
  private static final long SHUTDOWN_TIMEOUT_MILLIS = 3000L;
  private static final String THREAD_POOL_NAME = Constants.MOD_ID + "-obs";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ObsEndpoint endpoint;
  private final String password;
  private final int requestTimeoutMillis;
  private final Map<String, CompletableFuture<JsonObject>> pendingRequests =
      new ConcurrentHashMap<>();
  private final Deque<String> queuedMessages = new ArrayDeque<>();
  private final AtomicLong requestCounter = new AtomicLong();
  private final Object sendLock = new Object();

  private volatile EventLoopGroup eventLoopGroup;
  private volatile Channel channel;
  private volatile ObsConnectionState state = ObsConnectionState.DISCONNECTED;
  private volatile String detail = "";
  private volatile boolean running;
  private volatile boolean firstFailureLogged;
  private volatile Consumer<ObsRecordStateChange> recordStateListener = change -> {};
  private int attempt;

  public ObsConnection(ObsEndpoint endpoint, String password, int requestTimeoutMillis) {
    this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
    this.password = password == null ? "" : password;
    this.requestTimeoutMillis = requestTimeoutMillis;
  }

  public synchronized void start() {
    if (this.running) {
      return;
    }

    this.running = true;
    this.eventLoopGroup =
        new NioEventLoopGroup(1, new DefaultThreadFactory(THREAD_POOL_NAME, true));
    this.connect();
  }

  @Override
  public ObsConnectionState state() {
    return this.state;
  }

  @Override
  public String detail() {
    return this.detail;
  }

  @Override
  public CompletableFuture<JsonObject> request(String requestType, JsonObject requestData) {
    if (this.state == ObsConnectionState.REFUSED || !this.running) {
      return CompletableFuture.failedFuture(new IllegalStateException(this.unavailableDetail()));
    }

    String requestId = Long.toString(this.requestCounter.incrementAndGet());
    CompletableFuture<JsonObject> response = new CompletableFuture<>();
    this.pendingRequests.put(requestId, response);
    this.send(ObsProtocolHandler.requestMessage(requestId, requestType, requestData).toString());

    return response
        .orTimeout(this.requestTimeoutMillis, TimeUnit.MILLISECONDS)
        .whenComplete((result, throwable) -> {
          this.pendingRequests.remove(requestId);
          if (throwable instanceof TimeoutException) {
            log.warn(
                "OBS did not answer the request {} within {} ms.",
                requestType,
                this.requestTimeoutMillis);
          }
        });
  }

  @Override
  public void onRecordStateChanged(Consumer<ObsRecordStateChange> listener) {
    this.recordStateListener = Objects.requireNonNull(listener, "listener");
  }

  @Override
  public void close() {
    this.running = false;
    Channel openChannel = this.channel;
    this.channel = null;
    if (openChannel != null) {
      openChannel.close().awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
    }

    EventLoopGroup group = this.eventLoopGroup;
    this.eventLoopGroup = null;
    if (group != null) {
      group
          .shutdownGracefully(
              SHUTDOWN_QUIET_PERIOD_MILLIS, SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
          .awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
    }
    this.failPendingRequests("The OBS connection was closed.");
    synchronized (this.sendLock) {
      this.queuedMessages.clear();
    }
    this.state = ObsConnectionState.DISCONNECTED;
  }

  void handshakeComplete() {
    this.state = ObsConnectionState.IDENTIFYING;
  }

  void helloReceived(ChannelHandlerContext context, JsonObject hello) {
    JsonObject identify = ObsProtocolHandler.identifyData(this.password, hello);
    if (ObsProtocolHandler.objectOrNull(hello, ObsProtocolHandler.KEY_AUTHENTICATION) != null
        && !identify.has(ObsProtocolHandler.KEY_AUTHENTICATION)) {
      this.state = ObsConnectionState.REFUSED;
      this.detail = "OBS asks for a password and none is configured.";
      context.close();

      return;
    }

    context.writeAndFlush(
        new TextWebSocketFrame(
            ObsProtocolHandler.message(ObsOpCode.IDENTIFY, identify).toString()));
  }

  void identified() {
    this.attempt = 0;
    this.firstFailureLogged = false;
    this.detail = "";
    this.state = ObsConnectionState.READY;
    this.drainQueuedMessages();
  }

  void responseReceived(JsonObject data) {
    String requestId = ObsProtocolHandler.stringOrEmpty(data, ObsProtocolHandler.KEY_REQUEST_ID);
    CompletableFuture<JsonObject> response = this.pendingRequests.remove(requestId);
    if (response == null) {
      return;
    }

    JsonObject status =
        ObsProtocolHandler.objectOrNull(data, ObsProtocolHandler.KEY_REQUEST_STATUS);
    boolean successful =
        status != null
            && status.has(ObsProtocolHandler.KEY_RESULT)
            && status.get(ObsProtocolHandler.KEY_RESULT).getAsBoolean();
    if (successful) {
      response.complete(data);

      return;
    }

    response.completeExceptionally(
        new IllegalStateException(
            "OBS refused the request: "
                + ObsProtocolHandler.stringOrEmpty(status, ObsProtocolHandler.KEY_COMMENT)));
  }

  void eventReceived(JsonObject event) {
    ObsRecordStateChange change = ObsProtocolHandler.recordStateChange(event);
    if (change == null) {
      return;
    }

    try {
      this.recordStateListener.accept(change);
    } catch (RuntimeException e) {
      log.warn("Handling the OBS record state {} failed.", change.state(), e);
    }
  }

  void closeFrameReceived(int statusCode, String reason) {
    if (statusCode != ObsProtocolHandler.AUTHENTICATION_REJECTED_CLOSE_CODE) {
      return;
    }

    this.state = ObsConnectionState.REFUSED;
    this.detail = "OBS rejected the password: " + reason;
    log.warn("OBS rejected the configured password, the provider stays unavailable.");
  }

  void connectionFailed(Throwable cause) {
    this.detail = "The OBS connection failed: " + cause;
  }

  void channelClosed() {
    this.channel = null;
    this.failPendingRequests("The OBS connection dropped.");
    if (!this.running || this.state == ObsConnectionState.REFUSED) {
      return;
    }

    this.state = ObsConnectionState.CONNECTING;
    this.scheduleReconnect();
  }

  private String unavailableDetail() {
    if (!this.detail.isEmpty()) {
      return this.detail;
    }

    return "OBS is not connected at " + this.endpoint.url() + ".";
  }

  private void send(String message) {
    synchronized (this.sendLock) {
      Channel openChannel = this.channel;
      if (this.state == ObsConnectionState.READY && openChannel != null) {
        openChannel.writeAndFlush(new TextWebSocketFrame(message));

        return;
      }

      while (this.queuedMessages.size() >= MAXIMUM_PENDING_MESSAGES) {
        this.queuedMessages.pollFirst();
      }
      this.queuedMessages.addLast(message);
    }
  }

  private void drainQueuedMessages() {
    synchronized (this.sendLock) {
      Channel openChannel = this.channel;
      if (openChannel == null) {
        return;
      }

      String message;
      while ((message = this.queuedMessages.pollFirst()) != null) {
        openChannel.writeAndFlush(new TextWebSocketFrame(message));
      }
    }
  }

  private void failPendingRequests(String reason) {
    this.pendingRequests
        .values()
        .forEach(response -> response.completeExceptionally(new IllegalStateException(reason)));
    this.pendingRequests.clear();
  }

  private void scheduleReconnect() {
    EventLoopGroup group = this.eventLoopGroup;
    if (!this.running || group == null) {
      return;
    }

    this.attempt++;
    try {
      group.schedule(
          this::connect, ObsReconnectSchedule.delayMillis(this.attempt), TimeUnit.MILLISECONDS);
    } catch (RejectedExecutionException e) {
      log.debug("The OBS reconnect was dropped because the toolkit is shutting down.");
    }
  }

  private void connect() {
    EventLoopGroup group = this.eventLoopGroup;
    if (!this.running || group == null) {
      return;
    }

    this.state = ObsConnectionState.CONNECTING;

    URI uri = URI.create(this.endpoint.url());
    new Bootstrap()
        .group(group)
        .channel(NioSocketChannel.class)
        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, CONNECT_TIMEOUT_MILLIS)
        .option(ChannelOption.TCP_NODELAY, true)
        .handler(new PipelineInitializer(uri))
        .connect(this.endpoint.host(), this.endpoint.port())
        .addListener(
            future -> {
              if (future.isSuccess()) {
                return;
              }

              this.connectionFailed(future.cause());
              this.logConnectionFailure();
              this.scheduleReconnect();
            });
  }

  private void logConnectionFailure() {
    if (this.firstFailureLogged) {
      log.debug("OBS is still unreachable at {}.", this.endpoint.url());

      return;
    }

    this.firstFailureLogged = true;
    log.warn(
        "OBS is not reachable at {}, the toolkit keeps retrying in the background.",
        this.endpoint.url());
  }

  private final class PipelineInitializer extends ChannelInitializer<SocketChannel> {

    private final URI uri;

    private PipelineInitializer(URI uri) {
      this.uri = uri;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) {
      ObsConnection.this.channel = socketChannel;
      socketChannel
          .pipeline()
          .addLast(new HttpClientCodec())
          .addLast(new HttpObjectAggregator(MAXIMUM_FRAME_BYTES))
          .addLast(
              new WebSocketClientProtocolHandler(
                  WebSocketClientHandshakerFactory.newHandshaker(
                      this.uri,
                      WebSocketVersion.V13,
                      null,
                      false,
                      new DefaultHttpHeaders(),
                      MAXIMUM_FRAME_BYTES),
                  false))
          .addLast(new IdleStateHandler(0, 0, IDLE_PING_SECONDS))
          .addLast(new ObsProtocolHandler(ObsConnection.this));
    }
  }
}
