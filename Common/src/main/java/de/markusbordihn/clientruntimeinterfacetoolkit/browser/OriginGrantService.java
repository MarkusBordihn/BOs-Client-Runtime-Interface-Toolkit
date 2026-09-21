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

package de.markusbordihn.clientruntimeinterfacetoolkit.browser;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.BrowserAccessNotice;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.OriginGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.OriginFormat;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class OriginGrantService {

  public static final int MAX_PENDING_REQUESTS = 4;
  public static final int MAX_GRANTS = 4;
  public static final int PAIRING_CODE_DIGITS = 6;
  public static final Duration PAIRING_CODE_LIFETIME = Duration.ofMinutes(2);
  public static final Duration GRANT_LIFETIME = Duration.ofHours(2);

  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int TOKEN_BYTE_LENGTH = 32;
  private static final int PAIRING_CODE_BOUND = 1000000;

  private final Clock clock;
  private final Map<String, PairingRequest> pendingRequests = new LinkedHashMap<>();
  private final Map<String, OriginGrant> grants = new LinkedHashMap<>();
  private final AtomicLong pairingCounter = new AtomicLong();

  private volatile Consumer<OriginGrant> grantEnded = grant -> {};

  public OriginGrantService() {
    this(Clock.systemUTC());
  }

  public OriginGrantService(Clock clock) {
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  private static String generateToken() {
    byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
    RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static String generatePairingCode() {
    return String.format("%0" + PAIRING_CODE_DIGITS + "d", RANDOM.nextInt(PAIRING_CODE_BOUND));
  }

  private static boolean matches(OriginGrant grant, String token) {
    return MessageDigest.isEqual(
        grant.token().getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
  }

  public void onGrantEnded(Consumer<OriginGrant> listener) {
    this.grantEnded = Objects.requireNonNull(listener, "listener");
  }

  public synchronized Optional<PairingRequest> request(String origin) {
    if (!OriginFormat.isValid(origin)) {
      return Optional.empty();
    }

    Instant now = Instant.now(this.clock);
    this.removeExpiredRequests(now);
    this.pendingRequests.values().removeIf(pending -> pending.origin().equals(origin));
    if (this.pendingRequests.size() >= MAX_PENDING_REQUESTS || this.grantStoreIsFull(origin, now)) {
      return Optional.empty();
    }

    PairingRequest request =
        new PairingRequest(
            "p" + this.pairingCounter.incrementAndGet(),
            origin,
            generatePairingCode(),
            now.plus(PAIRING_CODE_LIFETIME));
    this.pendingRequests.put(request.pairingId(), request);
    return Optional.of(request);
  }

  public synchronized Optional<OriginGrant> confirm(String pairingId, String code, String origin) {
    Instant now = Instant.now(this.clock);
    this.removeExpiredRequests(now);

    PairingRequest request = pairingId == null ? null : this.pendingRequests.remove(pairingId);
    if (request == null
        || !request.origin().equals(origin)
        || !request.matches(code)
        || this.grantStoreIsFull(origin, now)) {
      return Optional.empty();
    }

    return Optional.of(this.grant(request.origin(), now));
  }

  public synchronized Optional<OriginGrant> allow(String pairingId) {
    Instant now = Instant.now(this.clock);
    this.removeExpiredRequests(now);

    PairingRequest request = pairingId == null ? null : this.pendingRequests.remove(pairingId);
    if (request == null || this.grantStoreIsFull(request.origin(), now)) {
      return Optional.empty();
    }

    return Optional.of(this.grant(request.origin(), now));
  }

  private OriginGrant grant(String origin, Instant now) {
    OriginGrant grant = new OriginGrant(generateToken(), origin, now.plus(GRANT_LIFETIME));
    this.grants.put(origin, grant);
    return grant;
  }

  public synchronized Optional<OriginGrant> find(String token, String origin) {
    if (token == null || origin == null) {
      return Optional.empty();
    }

    OriginGrant grant = this.grants.get(origin);
    if (grant == null || !grant.livesAt(Instant.now(this.clock)) || !matches(grant, token)) {
      return Optional.empty();
    }

    return Optional.of(grant);
  }

  public synchronized boolean granted(String origin) {
    OriginGrant grant = origin == null ? null : this.grants.get(origin);
    return grant != null && grant.livesAt(Instant.now(this.clock));
  }

  public synchronized boolean awaitsPairing(String origin) {
    if (origin == null) {
      return false;
    }

    Instant now = Instant.now(this.clock);
    return this.pendingRequests.values().stream()
        .anyMatch(request -> request.origin().equals(origin) && request.livesAt(now));
  }

  public boolean revoke(String origin) {
    Optional<OriginGrant> removed = this.remove(origin);
    removed.ifPresent(this.grantEnded);
    return removed.isPresent();
  }

  public void expireOverdue() {
    this.removeOverdue().forEach(this.grantEnded);
  }

  public synchronized List<OriginGrant> grants() {
    Instant now = Instant.now(this.clock);
    return this.grants.values().stream().filter(grant -> grant.livesAt(now)).toList();
  }

  public synchronized BrowserAccessNotice notice() {
    Instant now = Instant.now(this.clock);
    PairingRequest pending =
        this.pendingRequests.values().stream()
            .filter(request -> request.livesAt(now))
            .findFirst()
            .orElse(null);
    List<String> grantedOrigins =
        this.grants.values().stream()
            .filter(grant -> grant.livesAt(now))
            .map(OriginGrant::origin)
            .toList();
    if (pending == null && grantedOrigins.isEmpty()) {
      return BrowserAccessNotice.NONE;
    }

    return new BrowserAccessNotice(
        pending == null ? null : pending.origin(),
        pending == null ? null : pending.code(),
        grantedOrigins);
  }

  public synchronized void clear() {
    this.pendingRequests.clear();
    this.grants.clear();
  }

  private boolean grantStoreIsFull(String origin, Instant now) {
    if (this.grants.containsKey(origin)) {
      return false;
    }

    return this.grants.values().stream().filter(grant -> grant.livesAt(now)).count() >= MAX_GRANTS;
  }

  private synchronized Optional<OriginGrant> remove(String origin) {
    if (origin == null) {
      return Optional.empty();
    }

    this.pendingRequests.values().removeIf(pending -> pending.origin().equals(origin));
    return Optional.ofNullable(this.grants.remove(origin));
  }

  private synchronized List<OriginGrant> removeOverdue() {
    Instant now = Instant.now(this.clock);
    this.removeExpiredRequests(now);

    List<OriginGrant> expired = new ArrayList<>();
    Iterator<OriginGrant> iterator = this.grants.values().iterator();
    while (iterator.hasNext()) {
      OriginGrant grant = iterator.next();
      if (!grant.livesAt(now)) {
        iterator.remove();
        expired.add(grant);
      }
    }

    return expired;
  }

  private void removeExpiredRequests(Instant now) {
    this.pendingRequests.values().removeIf(request -> !request.livesAt(now));
  }
}
