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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.OriginGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.PairingAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.PairingRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.OriginGrantService;
import java.util.Objects;
import java.util.Optional;

public final class BrowserPairCommandHandler implements CommandHandler {

  public static final String COMMAND = "browser.pair";

  private final OriginGrantService grantService;

  public BrowserPairCommandHandler(OriginGrantService grantService) {
    this.grantService = Objects.requireNonNull(grantService, "grantService");
  }

  private static String stringParam(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (value == null || !value.isJsonPrimitive()) {
      return null;
    }

    return value.getAsString();
  }

  private static JsonObject describe(
      PairingAction action, String origin, String pairingId, OriginGrant grant) {
    JsonObject result = new JsonObject();
    result.addProperty("action", action.wireName());
    result.addProperty("origin", origin);
    result.addProperty("pairingId", pairingId);
    result.addProperty("expiresAt", grant.expiresAt().toString());
    result.addProperty("token", grant.token());
    result.addProperty("accessScope", SessionAccessScope.OBSERVING.wireName());
    return result;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.BROWSER.capability();
  }

  @Override
  public boolean allowsUnauthenticatedSession() {
    return true;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    PairingAction action =
        WireNamed.fromWireName(PairingAction.class, stringParam(params, "action"));
    if (action == null) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "Parameter action must be one of " + WireNamed.wireNames(PairingAction.class) + "."));
    }

    if (action == PairingAction.ALLOW) {
      return this.allow(context, params);
    }

    String origin = context.session().origin();
    if (origin == null) {
      return CommandResult.failed(
          ApiError.policyDenied("Pairing needs a browser origin and this session sent none."));
    }

    if (action == PairingAction.REQUEST) {
      return this.request(origin);
    }

    return this.confirm(context, params, origin);
  }

  private CommandResult request(String origin) {
    Optional<PairingRequest> pairingRequest = this.grantService.request(origin);
    if (pairingRequest.isEmpty()) {
      return CommandResult.failed(
          ApiError.policyDenied("No pairing code can be issued for " + origin + " right now."));
    }

    JsonObject result = new JsonObject();
    result.addProperty("action", PairingAction.REQUEST.wireName());
    result.addProperty("origin", origin);
    result.addProperty("pairingId", pairingRequest.get().pairingId());
    result.addProperty("expiresAt", pairingRequest.get().expiresAt().toString());
    result.addProperty("token", (String) null);
    result.addProperty("accessScope", (String) null);
    return CommandResult.ok(result);
  }

  private CommandResult allow(CommandContext context, JsonObject params) {
    if (context.session().accessScope() != SessionAccessScope.FULL) {
      return CommandResult.failed(
          ApiError.policyDenied("Only a session holding the session secret can allow a pairing."));
    }

    String pairingId = stringParam(params, "pairingId");
    if (pairingId == null) {
      return CommandResult.failed(
          ApiError.invalidParams("Parameter pairingId is required to allow a pairing."));
    }

    Optional<OriginGrant> grant = this.grantService.allow(pairingId);
    if (grant.isEmpty()) {
      return CommandResult.failed(
          ApiError.policyDenied("No pairing is waiting under the id " + pairingId + "."));
    }

    return CommandResult.ok(
        describe(PairingAction.ALLOW, grant.get().origin(), pairingId, grant.get()));
  }

  private CommandResult confirm(CommandContext context, JsonObject params, String origin) {
    String pairingId = stringParam(params, "pairingId");
    String code = stringParam(params, "code");
    if (pairingId == null || code == null) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "Parameters pairingId and code are required to confirm a pairing."));
    }

    Optional<OriginGrant> grant = this.grantService.confirm(pairingId, code, origin);
    if (grant.isEmpty()) {
      return CommandResult.failed(
          ApiError.policyDenied("The pairing code was not accepted, ask for a new one."));
    }

    context.session().markAuthenticated(SessionAccessScope.OBSERVING);

    return CommandResult.ok(describe(PairingAction.CONFIRM, origin, pairingId, grant.get()));
  }
}
