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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.LoopbackHostPolicy;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.timeout.ReadTimeoutException;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HttpRequestGuardHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final LoopbackHostPolicy hostPolicy;
  private final ToolkitConfig config;

  public HttpRequestGuardHandler(LoopbackHostPolicy hostPolicy, ToolkitConfig config) {
    this.hostPolicy = hostPolicy;
    this.config = config;
  }

  @Override
  protected void channelRead0(ChannelHandlerContext context, FullHttpRequest request) {
    List<String> hosts = request.headers().getAll(HttpHeaderNames.HOST);
    if (!this.carriesExactlyOneAllowedHost(hosts)) {
      log.warn("Refused request for host {}.", hosts);
      HttpResponses.sendError(
          context, ApiError.policyDenied("Host does not name the local runtime interface."));
      return;
    }

    String origin = request.headers().get(HttpHeaderNames.ORIGIN);
    if (origin != null && !this.config.originAllowed(origin)) {
      log.warn("Refused request from origin {}.", origin);
      HttpResponses.sendError(context, ApiError.policyDenied("Origin is not allowed."));
      return;
    }

    context.fireChannelRead(request.retain());
  }

  @Override
  public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
    if (cause instanceof ReadTimeoutException) {
      log.debug("Closed a connection that sent no request in time.");
      context.close();
      return;
    }

    context.fireExceptionCaught(cause);
  }

  private boolean carriesExactlyOneAllowedHost(List<String> hosts) {
    return hosts.size() == 1 && this.hostPolicy.allowed(hosts.get(0));
  }
}
