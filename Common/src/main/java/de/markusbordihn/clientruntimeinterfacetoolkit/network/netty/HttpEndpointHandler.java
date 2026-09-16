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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AuthenticationHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.QueryStringDecoder;
import java.util.function.Supplier;

public class HttpEndpointHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

  public static final String STATUS_PATH = "/api/v1/status";
  public static final String CONTRACT_PATH = "/api/v1/contract";
  public static final String WEBSOCKET_PATH = "/api/v1/ws";

  private final StatusHandler statusHandler;
  private final ContractCatalog contractCatalog;
  private final AuthenticationHandler authenticationHandler;
  private final Supplier<ConnectionMode> connectionMode;
  private final RequestRateLimiter rateLimiter;
  private final Metrics metrics;

  public HttpEndpointHandler(
      StatusHandler statusHandler,
      ContractCatalog contractCatalog,
      AuthenticationHandler authenticationHandler,
      Supplier<ConnectionMode> connectionMode,
      RequestRateLimiter rateLimiter,
      Metrics metrics) {
    this.statusHandler = statusHandler;
    this.contractCatalog = contractCatalog;
    this.authenticationHandler = authenticationHandler;
    this.connectionMode = connectionMode;
    this.rateLimiter = rateLimiter;
    this.metrics = metrics;
  }

  private static boolean isWebSocketUpgrade(FullHttpRequest request) {
    return request
            .headers()
            .containsValue(HttpHeaderNames.UPGRADE, HttpHeaderValues.WEBSOCKET, true)
        && request
            .headers()
            .containsValue(HttpHeaderNames.CONNECTION, HttpHeaderValues.UPGRADE, true);
  }

  @Override
  protected void channelRead0(ChannelHandlerContext context, FullHttpRequest request) {
    String path = new QueryStringDecoder(request.uri()).path();

    if (WEBSOCKET_PATH.equals(path)) {
      if (!isWebSocketUpgrade(request)) {
        HttpResponses.sendError(
            context,
            HttpResponseStatus.UPGRADE_REQUIRED,
            ApiError.invalidParams("This endpoint requires a WebSocket upgrade."));
        return;
      }

      context.fireChannelRead(request.retain());
      return;
    }

    long startedAtNanos = this.metrics.nanoTime();
    ApiErrorCode failure = this.respond(context, request, path);
    this.metrics.recordRequest(startedAtNanos, failure);
  }

  private ApiErrorCode respond(
      ChannelHandlerContext context, FullHttpRequest request, String path) {
    boolean statusRequested = STATUS_PATH.equals(path);
    if (!statusRequested && !CONTRACT_PATH.equals(path)) {
      HttpResponses.sendError(context, ApiError.unknownCommand(path));
      return ApiErrorCode.UNKNOWN_COMMAND;
    }

    if (!HttpMethod.GET.equals(request.method())) {
      HttpResponses.sendError(
          context,
          HttpResponseStatus.METHOD_NOT_ALLOWED,
          ApiError.invalidParams("Only GET is supported."));
      return ApiErrorCode.INVALID_PARAMS;
    }

    if (!this.authenticationHandler.matchesBearerHeader(
        request.headers().get(HttpHeaderNames.AUTHORIZATION))) {
      HttpResponses.sendError(context, ApiError.unauthorized());
      return ApiErrorCode.UNAUTHORIZED;
    }

    if (!this.rateLimiter.tryAcquire()) {
      HttpResponses.sendError(context, ApiError.rateLimited());
      return ApiErrorCode.RATE_LIMITED;
    }

    JsonObject body =
        statusRequested
            ? this.statusHandler.status(this.connectionMode.get())
            : this.contractCatalog.document();
    HttpResponses.sendJson(context, HttpResponseStatus.OK, MessageCodec.toJson(body));
    return null;
  }
}
