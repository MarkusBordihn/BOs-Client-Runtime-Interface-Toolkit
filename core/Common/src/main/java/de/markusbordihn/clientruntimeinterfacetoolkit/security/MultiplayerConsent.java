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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ServerIdentity;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MultiplayerConsent {

  private static final String MARKER_PREFIX = "[" + Constants.MOD_ID + ":allow";
  public static final String MARKER = MARKER_PREFIX + "]";
  public static final String DENIAL_REASON =
      "This server did not consent: it has to run the toolkit or its Paper plugin granting this"
          + " player, or show "
          + MARKER
          + " in its MOTD. Only an offline-mode server on this machine is allowed without, unless "
          + ConfigKey.ALLOW_MULTIPLAYER_CONTROL
          + "=false.";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final Pattern MARKER_PATTERN =
      Pattern.compile(
          Pattern.quote(MARKER_PREFIX) + "(?:=([^\\]]*))?\\]", Pattern.CASE_INSENSITIVE);
  private static final List<String> CONSENTED_CAPABILITIES =
      List.of(
          ToolkitCapability.STATE_BLOCK.capability().id(),
          ToolkitCapability.STATE_ENTITIES.capability().id(),
          ToolkitCapability.COOP_CONTROL.capability().id());

  private final CapabilityRegistry registry;
  private final boolean allowMultiplayerControl;
  private final BooleanSupplier serverGrantsControl;

  private volatile ServerIdentity server = ServerIdentity.NONE;
  private volatile MultiplayerConsentSource localSource = MultiplayerConsentSource.NONE;

  public MultiplayerConsent(
      CapabilityRegistry registry,
      boolean allowMultiplayerControl,
      BooleanSupplier serverGrantsControl) {
    this.registry = Objects.requireNonNull(registry, "registry");
    this.allowMultiplayerControl = allowMultiplayerControl;
    this.serverGrantsControl = Objects.requireNonNull(serverGrantsControl, "serverGrantsControl");
  }

  static MultiplayerConsentSource localSourceOf(
      ServerIdentity server, boolean allowMultiplayerControl) {
    if (markerAdmits(server.plainMotd(), server.playerName())) {
      return MultiplayerConsentSource.SERVER_MARKER;
    }

    if (allowMultiplayerControl && server.loopbackAddress() && !server.encryptedConnection()) {
      return MultiplayerConsentSource.LOOPBACK_SERVER;
    }

    return MultiplayerConsentSource.NONE;
  }

  static boolean markerAdmits(String plainMotd, String playerName) {
    Matcher marker = MARKER_PATTERN.matcher(plainMotd);
    while (marker.find()) {
      String admittedPlayers = marker.group(1);
      if (admittedPlayers == null) {
        return true;
      }

      for (String admittedPlayer : admittedPlayers.split(",")) {
        String trimmed = admittedPlayer.trim();
        if (!trimmed.isEmpty() && trimmed.equalsIgnoreCase(playerName)) {
          return true;
        }
      }
    }

    return false;
  }

  public void serverObserved(ServerIdentity observed) {
    if (observed.equals(this.server)) {
      return;
    }

    this.server = observed;
    MultiplayerConsentSource source = localSourceOf(observed, this.allowMultiplayerControl);
    if (source == this.localSource) {
      return;
    }

    this.localSource = source;
    if (source == MultiplayerConsentSource.NONE) {
      this.registry.revokeConsentedCapabilities();
      log.info("Multiplayer consent: the server no longer consents without a grant.");
      return;
    }

    this.registry.grantConsentedCapabilities(CONSENTED_CAPABILITIES);
    log.info("Multiplayer consent: {} lets the toolkit control this client.", source.wireName());
  }

  public MultiplayerConsentSource source() {
    if (this.serverGrantsControl.getAsBoolean()) {
      return MultiplayerConsentSource.SERVER_GRANT;
    }

    return this.localSource;
  }

  public boolean controlConsented() {
    return this.source() != MultiplayerConsentSource.NONE;
  }
}
