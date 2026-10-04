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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

public final class ActionPolicy {

  private final boolean allowMultiplayerControl;
  private final BooleanSupplier coopControlGranted;

  public ActionPolicy(boolean allowMultiplayerControl, BooleanSupplier coopControlGranted) {
    this.allowMultiplayerControl = allowMultiplayerControl;
    this.coopControlGranted = Objects.requireNonNull(coopControlGranted, "coopControlGranted");
  }

  public Optional<ApiError> refusalFor(ClientAction action, ConnectionMode connectionMode) {
    if (action instanceof ReleaseAllAction || connectionMode != ConnectionMode.MULTIPLAYER) {
      return Optional.empty();
    }

    if (!this.allowMultiplayerControl && !this.coopControlGranted.getAsBoolean()) {
      return Optional.of(
          ApiError.policyDenied(
              "Synthetic input is denied on multiplayer servers, enable"
                  + " allow_multiplayer_control to change this."));
    }

    return Optional.empty();
  }

  public Optional<ApiError> refusalFor(ClientAction action, InputEnvironment environment) {
    Optional<ApiError> refusal = this.refusalFor(action, environment.connectionMode());
    if (refusal.isPresent()) {
      return refusal;
    }

    if (action instanceof ReleaseAllAction
        || environment.connectionMode() != ConnectionMode.MULTIPLAYER
        || !environment.publicTextScreenOpen()) {
      return Optional.empty();
    }

    return Optional.of(
        ApiError.policyDenied(
            "Synthetic input into chat, signs, books and command blocks is always denied on"
                + " multiplayer servers."));
  }
}
