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

package de.markusbordihn.clientruntimeinterfacetoolkit.command;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CommandDispatcher {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<String, CommandHandler> handlers = new ConcurrentHashMap<>();
  private final AccessPolicy accessPolicy;

  public CommandDispatcher(AccessPolicy accessPolicy) {
    this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy");
  }

  public void register(String command, CommandHandler handler) {
    CommandHandler previous = this.handlers.putIfAbsent(command, handler);
    if (previous != null) {
      throw new IllegalStateException("Command is already registered: " + command);
    }
  }

  public Set<String> commands() {
    return Collections.unmodifiableSet(new TreeSet<>(this.handlers.keySet()));
  }

  public CommandResult dispatch(CommandContext context, RequestMessage request) {
    if (!context.session().tryAcquireRequestBudget()) {
      return CommandResult.failed(ApiError.rateLimited());
    }

    CommandHandler handler = this.handlers.get(request.command());
    if (handler == null) {
      return CommandResult.failed(ApiError.unknownCommand(request.command()));
    }

    Capability capability = handler.capability();
    Optional<ApiError> refusal = this.accessPolicy.refusalFor(capability, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    try {
      return handler.handle(context, request.params());
    } catch (RuntimeException e) {
      log.error("Command {} failed unexpectedly.", request.command(), e);
      return CommandResult.failed(ApiError.internal());
    }
  }
}
