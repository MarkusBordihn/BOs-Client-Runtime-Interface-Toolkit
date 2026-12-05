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

package de.markusbordihn.clientruntimeinterfacetoolkit.network;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public final class Session {

  public static final int UNAUTHENTICATED_REQUESTS_PER_SECOND = 5;

  private final String id;
  private final Channel channel;
  private final String origin;
  private final RequestRateLimiter requestLimiter;
  private final RequestRateLimiter handshakeLimiter;
  private final AtomicInteger authenticationFailures = new AtomicInteger();

  private volatile boolean authenticated;
  private volatile SessionAccessScope accessScope = SessionAccessScope.FULL;

  public Session(String id, Channel channel, RequestRateLimiter requestLimiter) {
    this(id, channel, null, requestLimiter);
  }

  public Session(String id, Channel channel, String origin, RequestRateLimiter requestLimiter) {
    this.id = Objects.requireNonNull(id, "id");
    this.channel = Objects.requireNonNull(channel, "channel");
    this.origin = origin;
    this.requestLimiter = Objects.requireNonNull(requestLimiter, "requestLimiter");
    this.handshakeLimiter =
        new RequestRateLimiter(
            UNAUTHENTICATED_REQUESTS_PER_SECOND, UNAUTHENTICATED_REQUESTS_PER_SECOND);
  }

  public String id() {
    return this.id;
  }

  public String origin() {
    return this.origin;
  }

  public SessionAccessScope accessScope() {
    return this.accessScope;
  }

  public boolean isAuthenticated() {
    return this.authenticated;
  }

  public void markAuthenticated() {
    this.markAuthenticated(SessionAccessScope.FULL);
  }

  public void markAuthenticated(SessionAccessScope scope) {
    this.accessScope = Objects.requireNonNull(scope, "scope");
    this.authenticated = true;
    this.authenticationFailures.set(0);
  }

  public int recordAuthenticationFailure() {
    return this.authenticationFailures.incrementAndGet();
  }

  public boolean tryAcquireRequestBudget() {
    return this.requestLimiter.tryAcquire();
  }

  public ApiError requestBudgetExceeded() {
    return this.requestLimiter.exceeded();
  }

  public boolean tryAcquireHandshakeBudget() {
    return this.handshakeLimiter.tryAcquire();
  }

  public ApiError handshakeBudgetExceeded() {
    return this.handshakeLimiter.exceeded();
  }

  public void send(String message) {
    this.channel.send(message);
  }

  public void sendBinary(byte[] frame) {
    this.channel.sendBinary(frame);
  }

  public boolean isWritable() {
    return this.channel.isWritable();
  }

  public void close() {
    this.channel.close();
  }

  @Override
  public String toString() {
    return "Session["
        + this.id
        + ", authenticated="
        + this.authenticated
        + ", accessScope="
        + this.accessScope
        + ", origin="
        + this.origin
        + "]";
  }

  /** Keeps the network implementation out of the command and security packages. */
  public interface Channel {

    void send(String message);

    void sendBinary(byte[] frame);

    boolean isWritable();

    void close();
  }
}
