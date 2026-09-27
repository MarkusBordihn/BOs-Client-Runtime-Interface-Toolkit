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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class SessionRotateCommandHandler implements CommandHandler {

  public static final String COMMAND = "session.rotate";

  private final SessionSecretService secretService;
  private final Clock clock;

  public SessionRotateCommandHandler(SessionSecretService secretService) {
    this(secretService, Clock.systemUTC());
  }

  public SessionRotateCommandHandler(SessionSecretService secretService, Clock clock) {
    this.secretService = Objects.requireNonNull(secretService, "secretService");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.SESSION.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (context.session().accessScope() != SessionAccessScope.FULL) {
      return CommandResult.failed(
          ApiError.policyDenied("A granted browser page cannot rotate the session secret."));
    }

    SessionSecret rotated = this.secretService.rotate();

    JsonObject result = new JsonObject();
    result.addProperty("secret", rotated.value());
    result.addProperty("rotatedAt", Instant.now(this.clock).toString());
    return CommandResult.ok(result);
  }
}
