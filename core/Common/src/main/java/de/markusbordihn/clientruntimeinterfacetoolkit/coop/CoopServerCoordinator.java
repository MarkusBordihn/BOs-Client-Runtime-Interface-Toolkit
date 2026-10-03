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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecret;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CoopServerCoordinator {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final CooperationConfig config;
  private final CoopServerBridge bridge;
  private final CoopServerChannel channel;
  private final Map<UUID, ActiveGrant> grants = new ConcurrentHashMap<>();

  public CoopServerCoordinator(
      CooperationConfig config, CoopServerBridge bridge, CoopServerChannel channel) {
    this.config = Objects.requireNonNull(config, "config");
    this.bridge = Objects.requireNonNull(bridge, "bridge");
    this.channel = Objects.requireNonNull(channel, "channel");
  }

  public void receive(UUID player, String playerName, byte[] payload) {
    CoopMessage message;
    try {
      message = CoopPayloadCodec.decode(payload);
    } catch (CoopProtocolException e) {
      log.warn("Cooperation: refused a message of {}: {}", playerName, e.getMessage());
      return;
    }

    if (message instanceof CoopHello hello) {
      this.handleHello(player, playerName, hello);
      return;
    }

    if (message instanceof CoopRequestEnvelope envelope) {
      this.handleRequest(player, playerName, envelope);
      return;
    }

    log.warn("Cooperation: {} sent a {} the server never answers.", playerName, message.type());
  }

  public void playerLeft(UUID player) {
    this.grants.remove(player);
  }

  public void revoke(UUID player, String reason) {
    ActiveGrant grant = this.grants.remove(player);
    if (grant == null) {
      return;
    }

    log.info("Cooperation: revoked the grant of {}: {}", player, reason);
    this.send(player, new CoopRevocation(grant.grantId().value(), reason));
  }

  public void revokeAll(String reason) {
    for (UUID player : List.copyOf(this.grants.keySet())) {
      this.revoke(player, reason);
    }
  }

  public boolean hasGrant(UUID player) {
    return this.grants.containsKey(player);
  }

  private void handleHello(UUID player, String playerName, CoopHello hello) {
    this.grants.remove(player);
    String refusal = this.refusalFor(player, playerName, hello);
    if (refusal != null) {
      log.info("Cooperation: {} is granted nothing, {}.", playerName, refusal);
      this.send(player, CoopGrant.NOTHING);
      return;
    }

    List<String> capabilities = this.capabilitiesFor(player);
    SessionSecret grantId = SessionSecret.generate();
    this.grants.put(
        player,
        new ActiveGrant(
            grantId,
            Set.copyOf(capabilities),
            new RequestRateLimiter(
                CoopProtocol.MAX_REQUESTS_PER_SECOND, CoopProtocol.MAX_REQUESTS_PER_SECOND)));
    log.info("Cooperation: granted {} to {}.", capabilities, playerName);
    this.send(player, new CoopGrant(CoopProtocol.VERSION, capabilities, grantId.value()));
  }

  private String refusalFor(UUID player, String playerName, CoopHello hello) {
    if (hello.protocol() != CoopProtocol.VERSION) {
      return "it speaks protocol "
          + hello.protocol()
          + " and this server speaks "
          + CoopProtocol.VERSION;
    }
    if (!this.config.enabled() && !this.bridge.isHost(player)) {
      return CooperationConfigKey.COOPERATION_ENABLED + " is false";
    }

    if (!this.bridge.onlineMode()
        && !this.config.allowOfflineMode()
        && !this.bridge.isHost(player)) {
      return "this server runs in offline mode, where a player name proves nothing";
    }

    if (!this.allowed(player, playerName)) {
      return "it is not listed in " + CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS;
    }

    return null;
  }

  private boolean allowed(UUID player, String playerName) {
    return this.bridge.isHost(player) || this.config.allows(player, playerName);
  }

  private List<String> capabilitiesFor(UUID player) {
    List<String> capabilities = new ArrayList<>();
    capabilities.add(ToolkitCapability.STATE_SERVER_PLAYER.capability().id());
    capabilities.add(ToolkitCapability.STATE_BLOCK.capability().id());
    capabilities.add(ToolkitCapability.STATE_ENTITIES.capability().id());
    capabilities.add(ToolkitCapability.COOP_CONTROL.capability().id());
    if (this.config.worldSetup() || this.bridge.isHost(player)) {
      capabilities.add(ToolkitCapability.WORLD_SETUP.capability().id());
    }

    return List.copyOf(capabilities);
  }

  private void handleRequest(UUID player, String playerName, CoopRequestEnvelope envelope) {
    ActiveGrant grant = this.grants.get(player);
    if (grant == null || !grant.grantId().matches(envelope.grantId())) {
      log.warn("Cooperation: {} sent a request without a matching grant.", playerName);
      this.refuse(
          player, envelope, ApiErrorCode.UNAUTHORIZED, "No cooperation grant is active here.");
      return;
    }

    if (!grant.budget().tryAcquire()) {
      this.refuse(
          player,
          envelope,
          ApiErrorCode.RATE_LIMITED,
          "More than "
              + CoopProtocol.MAX_REQUESTS_PER_SECOND
              + " cooperation requests per second.");
      return;
    }

    CoopRequest request = envelope.request();
    if (!grant.capabilities().contains(request.capabilityId())) {
      this.refuse(
          player,
          envelope,
          ApiErrorCode.POLICY_DENIED,
          "This server did not grant " + request.capabilityId() + ".");
      return;
    }

    String invalidParams = CoopRequestValidator.refusalFor(request);
    if (invalidParams != null) {
      this.refuse(player, envelope, ApiErrorCode.INVALID_PARAMS, invalidParams);
      return;
    }

    log.info("Cooperation: running {} for {}.", request.type(), playerName);
    CoopResponse response;
    try {
      response = this.bridge.apply(player, request);
    } catch (RuntimeException e) {
      log.error("Cooperation: running {} for {} failed.", request.type(), playerName, e);
      response =
          new CoopRefusal(
              ApiErrorCode.INTERNAL.name(), "The server could not run the cooperation request.");
    }

    this.send(player, new CoopResponseEnvelope(envelope.requestId(), response));
  }

  private void refuse(
      UUID player, CoopRequestEnvelope envelope, ApiErrorCode code, String message) {
    this.send(
        player,
        new CoopResponseEnvelope(envelope.requestId(), new CoopRefusal(code.name(), message)));
  }

  private void send(UUID player, CoopMessage message) {
    this.channel.sendToPlayer(player, CoopPayloadCodec.encode(message));
  }

  private record ActiveGrant(
      SessionSecret grantId, Set<String> capabilities, RequestRateLimiter budget) {}
}
