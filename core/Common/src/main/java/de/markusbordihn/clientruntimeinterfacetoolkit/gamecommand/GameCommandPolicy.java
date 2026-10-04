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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;

public final class GameCommandPolicy {

  private final GameCommandGrants grants;
  private final BooleanSupplier coopControlGranted;
  private final boolean enabled;
  private final boolean allowMultiplayerControl;
  private final Set<String> configuredRoots;
  private final Set<String> blockedRoots;

  public GameCommandPolicy(
      ToolkitConfig config, GameCommandGrants grants, BooleanSupplier coopControlGranted) {
    this.grants = Objects.requireNonNull(grants, "grants");
    this.coopControlGranted = Objects.requireNonNull(coopControlGranted, "coopControlGranted");
    this.enabled = config.commandRunEnabled();
    this.allowMultiplayerControl = config.allowMultiplayerControl();
    this.configuredRoots = Set.copyOf(config.commandAllowlist());
    this.blockedRoots = Set.copyOf(config.commandBlocklist());
  }

  public Optional<String> releasedBy(GameCommandRequest request) {
    String root = request.root();
    if (this.blockedRoots.contains(root)) {
      return Optional.empty();
    }

    if (this.configuredRoots.contains(root)) {
      return Optional.of(ConfigKey.COMMAND_ALLOWLIST.wireName());
    }

    return this.grants.releasedBy(root);
  }

  public Optional<ApiError> refusalFor(GameCommandRequest request, ConnectionMode connectionMode) {
    if (!this.enabled) {
      return Optional.of(
          ApiError.policyDenied(
              "Game commands are switched off by " + ConfigKey.COMMAND_RUN_ENABLED + "=false."));
    }

    String root = request.root();
    if (this.blockedRoots.contains(root)) {
      return Optional.of(
          ApiError.policyDenied(
              "Command " + root + " is refused by " + ConfigKey.COMMAND_BLOCKLIST + "."));
    }
    if (this.releasedBy(request).isEmpty()) {
      return Optional.of(
          ApiError.policyDenied(
              "No mod released the command "
                  + root
                  + ". Released commands: "
                  + this.releasedCommands()
                  + "."));
    }
    if (connectionMode == ConnectionMode.MULTIPLAYER
        && !this.allowMultiplayerControl
        && !this.coopControlGranted.getAsBoolean()) {
      return Optional.of(
          ApiError.policyDenied(
              "Game commands are denied on multiplayer servers, enable "
                  + ConfigKey.ALLOW_MULTIPLAYER_CONTROL
                  + " to change this."));
    }

    return Optional.empty();
  }

  public String releasedCommands() {
    Set<String> released = new TreeSet<>(this.grants.roots());
    released.addAll(this.configuredRoots);
    released.removeAll(this.blockedRoots);
    if (released.isEmpty()) {
      return "none";
    }

    return String.join(", ", released);
  }
}
