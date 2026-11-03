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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrantState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CoopClientSession {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final CapabilityRegistry registry;
  private final boolean cooperationAccepted;
  private final Consumer<CoopGrantState> grantListener;
  private final Map<Integer, CompletableFuture<CoopResponse>> pending = new ConcurrentHashMap<>();
  private final AtomicInteger nextRequestId = new AtomicInteger();

  private volatile CoopClientChannel channel;
  private volatile String grantId = "";
  private volatile int grantNumber;
  private volatile String revocationReason = "";
  private volatile List<String> capabilities = List.of();

  public CoopClientSession(CapabilityRegistry registry, boolean cooperationAccepted) {
    this(registry, cooperationAccepted, grantState -> {});
  }

  public CoopClientSession(
      CapabilityRegistry registry,
      boolean cooperationAccepted,
      Consumer<CoopGrantState> grantListener) {
    this.registry = Objects.requireNonNull(registry, "registry");
    this.cooperationAccepted = cooperationAccepted;
    this.grantListener = Objects.requireNonNull(grantListener, "grantListener");
  }

  public void connected(CoopClientChannel channel) {
    this.clear("The client joined another server.");
    if (!this.cooperationAccepted) {
      log.info("Cooperation: this client refuses every server grant, it says hello to no server.");
      return;
    }

    this.channel = Objects.requireNonNull(channel, "channel");
    this.channel.sendToServer(CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION)));
  }

  public void disconnected() {
    this.channel = null;
    this.clear("The client left the server.");
  }

  public void receive(byte[] payload) {
    if (!this.cooperationAccepted) {
      return;
    }

    CoopMessage message;
    try {
      message = CoopPayloadCodec.decode(payload);
    } catch (CoopProtocolException e) {
      log.warn("Cooperation: refused a message of the server: {}", e.getMessage());
      return;
    }

    if (message instanceof CoopGrant grant) {
      this.accept(grant);
      return;
    }

    if (message instanceof CoopRevocation revocation) {
      this.revoke(revocation);
      return;
    }

    if (message instanceof CoopResponseEnvelope envelope) {
      this.answer(envelope);
      return;
    }

    log.warn("Cooperation: the server sent a {} a client never answers.", message.type());
  }

  public CoopGrantState grantState() {
    if (!this.cooperationAccepted) {
      return CoopGrantState.REFUSED;
    }

    return new CoopGrantState(
        true, this.grantId, this.grantNumber, this.capabilities, this.revocationReason);
  }

  public boolean granted(String capabilityId) {
    return this.capabilities.contains(capabilityId);
  }

  public boolean controlGranted() {
    return this.granted(ToolkitCapability.COOP_CONTROL.capability().id());
  }

  public CompletableFuture<CoopResponse> request(CoopRequest request) {
    CoopClientChannel activeChannel = this.channel;
    String activeGrant = this.grantId;
    if (activeChannel == null || activeGrant.isEmpty()) {
      return CompletableFuture.completedFuture(
          new CoopRefusal(
              ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), "No server grants cooperation here."));
    }

    int requestId = this.nextRequestId.incrementAndGet();
    byte[] payload;
    try {
      payload = CoopPayloadCodec.encode(new CoopRequestEnvelope(activeGrant, requestId, request));
    } catch (IllegalStateException e) {
      return CompletableFuture.completedFuture(
          new CoopRefusal(ApiErrorCode.INVALID_PARAMS.name(), e.getMessage()));
    }

    CompletableFuture<CoopResponse> answer = new CompletableFuture<>();
    this.pending.put(requestId, answer);
    activeChannel.sendToServer(payload);

    return answer
        .orTimeout(CoopProtocol.REQUEST_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        .whenComplete((response, throwable) -> this.pending.remove(requestId));
  }

  private void accept(CoopGrant grant) {
    if (!grant.grantsAnything()) {
      log.info("Cooperation: the server grants this client nothing.");
      this.clear("The server withdrew its grant.");
      return;
    }

    if (grant.protocol() != CoopProtocol.VERSION) {
      log.info(
          "Cooperation: the server speaks protocol {} and this client speaks {}.",
          grant.protocol(),
          CoopProtocol.VERSION);
      this.clear("The server speaks another cooperation protocol.");
      return;
    }

    List<String> activated = this.registry.grantServerCapabilities(grant.capabilities());
    this.capabilities = activated;
    this.grantId = grant.grantId();
    this.grantNumber++;
    this.revocationReason = "";
    log.info("Cooperation: the server granted {}.", activated);
    this.grantListener.accept(this.grantState());
  }

  private void revoke(CoopRevocation revocation) {
    if (!revocation.grantId().equals(this.grantId)) {
      return;
    }

    log.info("Cooperation: the server revoked its grant: {}", revocation.reason());
    this.clear(revocation.reason());
  }

  private void answer(CoopResponseEnvelope envelope) {
    CompletableFuture<CoopResponse> answer = this.pending.remove(envelope.requestId());
    if (answer == null) {
      log.warn("Cooperation: the server answered the unknown request {}.", envelope.requestId());
      return;
    }

    answer.complete(envelope.response());
  }

  private void clear(String reason) {
    boolean hadGrant = !this.capabilities.isEmpty();
    this.grantId = "";
    this.capabilities = List.of();
    this.revocationReason = reason;
    this.registry.revokeServerCapabilities();
    for (Integer requestId : List.copyOf(this.pending.keySet())) {
      CompletableFuture<CoopResponse> answer = this.pending.remove(requestId);
      if (answer != null) {
        answer.complete(new CoopRefusal(ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), reason));
      }
    }
    if (hadGrant) {
      this.grantListener.accept(this.grantState());
    }
  }
}
