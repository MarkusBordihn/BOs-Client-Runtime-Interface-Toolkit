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
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.AuthenticationOkMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ErrorMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.InboundMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ResponseMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.OriginAdmission;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.SessionRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.InvalidMessageException;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketCloseStatus;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.ReadTimeoutHandler;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class WebSocketFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

  public static final int AUTHENTICATION_DEADLINE_SECONDS = 5;
  public static final long PAIRING_DEADLINE_SECONDS =
      OriginGrantService.PAIRING_CODE_LIFETIME.toSeconds();

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final AuthenticationHandler authenticationHandler;
  private final CommandDispatcher commandDispatcher;
  private final SessionRegistry sessionRegistry;
  private final OriginGrantService grantService;
  private final Supplier<ConnectionMode> connectionMode;
  private final ToolkitConfig config;
  private final Consumer<String> sessionClosed;
  private final Metrics metrics;

  public WebSocketFrameHandler(
      AuthenticationHandler authenticationHandler,
      CommandDispatcher commandDispatcher,
      SessionRegistry sessionRegistry,
      OriginGrantService grantService,
      Supplier<ConnectionMode> connectionMode,
      ToolkitConfig config,
      Consumer<String> sessionClosed,
      Metrics metrics) {
    this.authenticationHandler = authenticationHandler;
    this.commandDispatcher = commandDispatcher;
    this.sessionRegistry = sessionRegistry;
    this.grantService = grantService;
    this.connectionMode = connectionMode;
    this.config = config;
    this.sessionClosed = sessionClosed;
    this.metrics = metrics;
  }

  private boolean acceptsSecret(Channel channel) {
    if (channel.attr(ChannelSessionAttributes.ORIGIN_ADMISSION).get()
        == OriginAdmission.PAIRING_ONLY) {
      return false;
    }

    String origin = channel.attr(ChannelSessionAttributes.ORIGIN).get();
    return origin == null || this.config.originAllowed(origin);
  }

  @Override
  public void userEventTriggered(ChannelHandlerContext context, Object event) throws Exception {
    if (event instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
      this.onHandshakeComplete(context);
      return;
    }

    super.userEventTriggered(context, event);
  }

  @Override
  public void channelInactive(ChannelHandlerContext context) throws Exception {
    Session session = context.channel().attr(ChannelSessionAttributes.SESSION).getAndSet(null);
    if (session != null) {
      this.sessionRegistry.remove(session.id());
      this.sessionClosed.accept(session.id());
      this.metrics.sessionClosed();
    }
    super.channelInactive(context);
  }

  @Override
  public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
    if (cause instanceof IOException) {
      log.debug("WebSocket client disconnected without a close frame.", cause);
    } else {
      log.error("WebSocket session failed.", cause);
    }

    context.close();
  }

  @Override
  protected void channelRead0(ChannelHandlerContext context, TextWebSocketFrame frame) {
    long startedAtNanos = this.metrics.nanoTime();
    Session session = context.channel().attr(ChannelSessionAttributes.SESSION).get();
    if (session == null) {
      context.close();
      return;
    }

    if (!session.isAuthenticated() && !session.tryAcquireHandshakeBudget()) {
      session.send(MessageCodec.encode(new ErrorMessage(null, null, session.handshakeBudgetExceeded())));
      this.metrics.recordRequest(startedAtNanos, ApiErrorCode.RATE_LIMITED);
      return;
    }

    InboundMessage message;
    try {
      message = MessageCodec.parse(frame.text());
    } catch (InvalidMessageException e) {
      session.send(MessageCodec.encode(new ErrorMessage(null, null, e.error())));
      this.metrics.recordRequest(startedAtNanos, e.error().code());
      return;
    }

    if (message instanceof AuthenticationMessage authenticationMessage) {
      this.handleAuthentication(
          session, authenticationMessage, this.acceptsSecret(context.channel()), startedAtNanos);
      return;
    }

    RequestMessage request = (RequestMessage) message;
    if (!session.isAuthenticated()
        && !this.commandDispatcher.allowsUnauthenticated(request.command())) {
      session.send(
          MessageCodec.encode(
              new ErrorMessage(request.id(), request.command(), ApiError.unauthorized())));
      this.metrics.recordRequest(startedAtNanos, ApiErrorCode.UNAUTHORIZED);
      return;
    }

    CommandContext commandContext =
        new CommandContext(session, this.connectionMode.get(), request.id());
    CommandResult result = this.commandDispatcher.dispatch(commandContext, request);
    this.sendResult(context.channel(), session, request, result, startedAtNanos);
  }

  private void onHandshakeComplete(ChannelHandlerContext context) {
    Channel channel = context.channel();
    if (channel.pipeline().get(ReadTimeoutHandler.class) != null) {
      channel.pipeline().remove(ReadTimeoutHandler.class);
    }

    Session session =
        new Session(
            this.sessionRegistry.nextSessionId(),
            new NettyChannelAdapter(channel),
            channel.attr(ChannelSessionAttributes.ORIGIN).get(),
            new RequestRateLimiter(this.config.rateLimitPerSecond(), this.config.rateLimitBurst()));

    if (!this.sessionRegistry.register(session)) {
      log.warn(
          "Refused WebSocket session, {} sessions are already open.", SessionRegistry.MAX_SESSIONS);
      channel
          .writeAndFlush(
              new CloseWebSocketFrame(WebSocketCloseStatus.TRY_AGAIN_LATER, "Too many sessions."))
          .addListener(future -> channel.close());
      this.metrics.sessionRejected();
      return;
    }

    channel.attr(ChannelSessionAttributes.SESSION).set(session);
    this.metrics.sessionOpened();

    if (this.acceptsSecret(channel)
        && Boolean.TRUE.equals(channel.attr(ChannelSessionAttributes.HEADER_AUTHENTICATED).get())) {
      session.markAuthenticated();
      session.send(
          MessageCodec.encode(new AuthenticationOkMessage(session.id(), ApiVersion.CURRENT)));
      return;
    }

    channel
        .eventLoop()
        .schedule(
            () -> this.closeUnauthenticated(channel, session, false),
            AUTHENTICATION_DEADLINE_SECONDS,
            TimeUnit.SECONDS);
  }

  private void closeUnauthenticated(Channel channel, Session session, boolean pairingExtended) {
    if (session.isAuthenticated() || !channel.isActive()) {
      return;
    }

    if (!pairingExtended && this.grantService.awaitsPairing(session.origin())) {
      channel
          .eventLoop()
          .schedule(
              () -> this.closeUnauthenticated(channel, session, true),
              PAIRING_DEADLINE_SECONDS,
              TimeUnit.SECONDS);
      return;
    }

    log.warn("Closing session {}, no authentication within the deadline.", session.id());
    session.send(MessageCodec.encode(new ErrorMessage(null, null, ApiError.unauthorized())));
    channel.close();
  }

  private void handleAuthentication(
      Session session,
      AuthenticationMessage authenticationMessage,
      boolean acceptsSecret,
      long startedAtNanos) {
    if (acceptsSecret && this.authenticationHandler.matchesSecret(authenticationMessage.secret())) {
      this.acceptAuthentication(session, SessionAccessScope.FULL, startedAtNanos);
      return;
    }

    if (this.grantService.find(authenticationMessage.secret(), session.origin()).isPresent()) {
      this.acceptAuthentication(session, SessionAccessScope.OBSERVING, startedAtNanos);
      return;
    }

    int failures = session.recordAuthenticationFailure();
    session.send(MessageCodec.encode(new ErrorMessage(null, null, ApiError.unauthorized())));
    this.metrics.recordRequest(startedAtNanos, ApiErrorCode.UNAUTHORIZED);
    if (this.authenticationHandler.failureLimitReached(failures)) {
      log.warn(
          "Closing session {} after {} failed authentication attempts.", session.id(), failures);
      session.close();
    }
  }

  private void acceptAuthentication(
      Session session, SessionAccessScope accessScope, long startedAtNanos) {
    session.markAuthenticated(accessScope);
    session.send(
        MessageCodec.encode(new AuthenticationOkMessage(session.id(), ApiVersion.CURRENT)));
    this.metrics.recordRequest(startedAtNanos, null);
  }

  private void sendResult(
      Channel channel,
      Session session,
      RequestMessage request,
      CommandResult result,
      long startedAtNanos) {
    if (result instanceof CommandResult.Ok ok) {
      session.send(
          MessageCodec.encode(new ResponseMessage(request.id(), request.command(), ok.result())));
      this.metrics.recordRequest(startedAtNanos, null);
      return;
    }

    if (result instanceof CommandResult.OkWithBinaryFrame okWithBinaryFrame) {
      session.send(
          MessageCodec.encode(
              new ResponseMessage(request.id(), request.command(), okWithBinaryFrame.result())));
      session.sendBinary(okWithBinaryFrame.binaryFrame());
      this.metrics.recordRequest(startedAtNanos, null);
      return;
    }

    if (result instanceof CommandResult.Failed failed) {
      session.send(
          MessageCodec.encode(new ErrorMessage(request.id(), request.command(), failed.error())));
      this.metrics.recordRequest(startedAtNanos, failed.error().code());
      return;
    }

    CompletableFuture<CommandResult> future = ((CommandResult.Deferred) result).future();
    future.whenComplete(
        (completed, throwable) ->
            channel
                .eventLoop()
                .execute(
                    () ->
                        this.completeDeferred(
                            channel, session, request, completed, throwable, startedAtNanos)));
  }

  private void completeDeferred(
      Channel channel,
      Session session,
      RequestMessage request,
      CommandResult completed,
      Throwable throwable,
      long startedAtNanos) {
    if (throwable != null) {
      log.error("Deferred command {} failed.", request.command(), throwable);
      session.send(
          MessageCodec.encode(
              new ErrorMessage(request.id(), request.command(), ApiError.internal())));
      this.metrics.recordRequest(startedAtNanos, ApiErrorCode.INTERNAL);
      return;
    }

    this.sendResult(channel, session, request, completed, startedAtNanos);
  }
}
