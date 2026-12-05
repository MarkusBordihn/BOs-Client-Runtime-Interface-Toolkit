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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CommandDispatcher {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<String, Registration> registrations = new ConcurrentHashMap<>();
  private final AccessPolicy accessPolicy;
  private final ActionRecorder actionRecorder;

  public CommandDispatcher(AccessPolicy accessPolicy) {
    this(accessPolicy, ActionRecorder.NONE);
  }

  public CommandDispatcher(AccessPolicy accessPolicy, ActionRecorder actionRecorder) {
    this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy");
    this.actionRecorder = Objects.requireNonNull(actionRecorder, "actionRecorder");
  }

  public static CommandResult resultOf(
      CommandHandler handler, CommandContext context, JsonObject params) {
    try {
      return handler.handle(context, params);
    } catch (InvalidParameterException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }
  }

  public void register(CommandContract contract, CommandHandler handler) {
    this.register(contract, handler, Contributor.CORE);
  }

  public void register(CommandContract contract, CommandHandler handler, Contributor contributor) {
    Objects.requireNonNull(contract, "contract");
    Objects.requireNonNull(handler, "handler");
    Objects.requireNonNull(contributor, "contributor");
    Registration previous =
        this.registrations.putIfAbsent(
            contract.command(), new Registration(contract, handler, contributor));
    if (previous != null) {
      throw new IllegalStateException("Command is already registered: " + contract.command());
    }
  }

  public boolean allowsUnauthenticated(String command) {
    Registration registration = this.registrations.get(command);
    return registration != null && registration.handler().allowsUnauthenticatedSession();
  }

  public Set<String> commands() {
    return Collections.unmodifiableSet(new TreeSet<>(this.registrations.keySet()));
  }

  public List<CommandDescriptor> describe() {
    return new TreeMap<>(this.registrations)
        .values().stream()
            .map(
                registration ->
                    new CommandDescriptor(
                        registration.contract(),
                        registration.handler().capability(),
                        registration.contributor()))
            .toList();
  }

  public CommandResult dispatch(CommandContext context, RequestMessage request) {
    CommandResult result = this.handle(context, request);
    this.actionRecorder.record(context, request, result);

    return result;
  }

  private CommandResult handle(CommandContext context, RequestMessage request) {
    if (!context.session().tryAcquireRequestBudget()) {
      return CommandResult.failed(context.session().requestBudgetExceeded());
    }

    Registration registration = this.registrations.get(request.command());
    if (registration == null) {
      return CommandResult.failed(ApiError.unknownCommand(request.command()));
    }

    CommandHandler handler = registration.handler();
    Capability capability = handler.capability();
    Optional<ApiError> refusal =
        this.accessPolicy.refusalFor(
            capability, context.connectionMode(), context.session().accessScope());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    try {
      return resultOf(handler, context, request.params());
    } catch (RuntimeException e) {
      log.error(
          "Command {} of {} failed unexpectedly.",
          request.command(),
          registration.contributor().wireName(),
          e);
      return CommandResult.failed(ApiError.internal());
    }
  }

  private record Registration(
      CommandContract contract, CommandHandler handler, Contributor contributor) {}
}
