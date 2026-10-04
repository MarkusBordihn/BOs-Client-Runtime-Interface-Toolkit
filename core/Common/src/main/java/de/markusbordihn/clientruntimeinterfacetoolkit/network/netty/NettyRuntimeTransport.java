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

package de.markusbordihn.clientruntimeinterfacetoolkit.network.netty;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.RuntimeTransport;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.SessionRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.LoopbackHostPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.OriginPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceFileReader;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class NettyRuntimeTransport implements RuntimeTransport {

  public static final int MAX_HTTP_CONTENT_LENGTH = 64 * 1024;
  public static final int MAX_WEBSOCKET_FRAME_SIZE = ToolkitConfig.MAX_TEXT_FRAME_BYTES;
  public static final int REQUEST_TIMEOUT_SECONDS = 10;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long SHUTDOWN_QUIET_PERIOD_MILLIS = 1000L;
  private static final long SHUTDOWN_TIMEOUT_MILLIS = 3000L;

  private final ToolkitConfig config;
  private final AuthenticationHandler authenticationHandler;
  private final CommandDispatcher commandDispatcher;
  private final StatusService statusService;
  private final ContractCatalog contractCatalog;
  private final OriginGrantService grantService;
  private final OriginPolicy originPolicy;
  private final EvidenceFileReader evidenceFileReader;
  private final Metrics metrics;
  private final Supplier<ConnectionMode> connectionMode;
  private final Consumer<String> sessionClosed;
  private final SessionRegistry sessionRegistry = new SessionRegistry();
  private final RequestRateLimiter httpRateLimiter;

  private EventLoopGroup eventLoopGroup;
  private Channel serverChannel;

  public NettyRuntimeTransport(
      ToolkitConfig config,
      AuthenticationHandler authenticationHandler,
      CommandDispatcher commandDispatcher,
      StatusService statusService,
      ContractCatalog contractCatalog,
      OriginGrantService grantService,
      EvidenceFileReader evidenceFileReader,
      Metrics metrics,
      Supplier<ConnectionMode> connectionMode,
      Consumer<String> sessionClosed) {
    this.config = Objects.requireNonNull(config, "config");
    this.authenticationHandler =
        Objects.requireNonNull(authenticationHandler, "authenticationHandler");
    this.commandDispatcher = Objects.requireNonNull(commandDispatcher, "commandDispatcher");
    this.statusService = Objects.requireNonNull(statusService, "statusService");
    this.contractCatalog = Objects.requireNonNull(contractCatalog, "contractCatalog");
    this.grantService = Objects.requireNonNull(grantService, "grantService");
    this.originPolicy = new OriginPolicy(config, grantService);
    this.evidenceFileReader = evidenceFileReader;
    this.metrics = Objects.requireNonNull(metrics, "metrics");
    this.connectionMode = Objects.requireNonNull(connectionMode, "connectionMode");
    this.sessionClosed = Objects.requireNonNull(sessionClosed, "sessionClosed");
    this.httpRateLimiter =
        new RequestRateLimiter(config.rateLimitPerSecond(), config.rateLimitBurst());
  }

  @Override
  public void start() {
    if (this.serverChannel != null) {
      throw new IllegalStateException("Transport is already started.");
    }

    this.eventLoopGroup =
        new NioEventLoopGroup(1, new DefaultThreadFactory(Constants.MOD_ID, true));
    try {
      this.serverChannel =
          new ServerBootstrap()
              .group(this.eventLoopGroup)
              .channel(NioServerSocketChannel.class)
              .option(ChannelOption.SO_BACKLOG, SessionRegistry.MAX_SESSIONS)
              .childOption(ChannelOption.TCP_NODELAY, true)
              .childHandler(new PipelineInitializer())
              .bind(new InetSocketAddress(this.config.bindAddress(), this.config.port()))
              .sync()
              .channel();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      this.shutdownEventLoop();
      throw new IllegalStateException("Interrupted while binding the runtime interface.", e);
    } catch (Exception e) {
      // Netty's ChannelFuture.sync() rethrows a checked BindException undeclared.
      this.shutdownEventLoop();
      throw new IllegalStateException(
          "Unable to bind the runtime interface to "
              + this.config.bindAddress()
              + ":"
              + this.config.port()
              + ".",
          e);
    }

    log.info(
        "Runtime interface listening on {}:{} (WebSocket {}, status {}, contract {}).",
        this.config.bindAddress(),
        this.boundPort(),
        HttpEndpointHandler.WEBSOCKET_PATH,
        HttpEndpointHandler.STATUS_PATH,
        HttpEndpointHandler.CONTRACT_PATH);
    if (this.evidenceFileReader != null) {
      log.info(
          "Files of a finished run are readable below {}.",
          HttpEndpointHandler.EVIDENCE_PATH_PREFIX);
    }
  }

  @Override
  public void stop() {
    this.sessionRegistry.closeAll();
    if (this.serverChannel != null) {
      this.serverChannel.close().awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
      this.serverChannel = null;
    }
    this.shutdownEventLoop();
    log.info("Runtime interface stopped.");
  }

  @Override
  public int boundPort() {
    if (this.serverChannel == null) {
      return -1;
    }

    return ((InetSocketAddress) this.serverChannel.localAddress()).getPort();
  }

  @Override
  public SessionRegistry sessions() {
    return this.sessionRegistry;
  }

  private void shutdownEventLoop() {
    if (this.eventLoopGroup == null) {
      return;
    }

    this.eventLoopGroup
        .shutdownGracefully(
            SHUTDOWN_QUIET_PERIOD_MILLIS, SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        .awaitUninterruptibly(SHUTDOWN_TIMEOUT_MILLIS);
    this.eventLoopGroup = null;
  }

  private final class PipelineInitializer extends ChannelInitializer<SocketChannel> {

    @Override
    protected void initChannel(SocketChannel channel) {
      channel
          .pipeline()
          .addLast(new ReadTimeoutHandler(REQUEST_TIMEOUT_SECONDS))
          .addLast(new HttpServerCodec())
          .addLast(new HttpObjectAggregator(MAX_HTTP_CONTENT_LENGTH))
          .addLast(
              new HttpRequestGuardHandler(
                  new LoopbackHostPolicy(channel.localAddress().getPort()),
                  NettyRuntimeTransport.this.originPolicy))
          .addLast(
              new HttpEndpointHandler(
                  NettyRuntimeTransport.this.statusService,
                  NettyRuntimeTransport.this.contractCatalog,
                  NettyRuntimeTransport.this.authenticationHandler,
                  NettyRuntimeTransport.this.evidenceFileReader,
                  NettyRuntimeTransport.this.connectionMode,
                  NettyRuntimeTransport.this.httpRateLimiter,
                  NettyRuntimeTransport.this.metrics))
          .addLast(
              new UpgradeAuthenticationHandler(NettyRuntimeTransport.this.authenticationHandler))
          .addLast(
              new WebSocketServerProtocolHandler(
                  HttpEndpointHandler.WEBSOCKET_PATH, null, false, MAX_WEBSOCKET_FRAME_SIZE))
          .addLast(
              new WebSocketFrameHandler(
                  NettyRuntimeTransport.this.authenticationHandler,
                  NettyRuntimeTransport.this.commandDispatcher,
                  NettyRuntimeTransport.this.sessionRegistry,
                  NettyRuntimeTransport.this.grantService,
                  NettyRuntimeTransport.this.connectionMode,
                  NettyRuntimeTransport.this.config,
                  NettyRuntimeTransport.this.sessionClosed,
                  NettyRuntimeTransport.this.metrics));
    }
  }
}
