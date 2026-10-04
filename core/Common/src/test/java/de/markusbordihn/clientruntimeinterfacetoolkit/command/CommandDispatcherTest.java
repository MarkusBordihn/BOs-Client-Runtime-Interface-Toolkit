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
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import java.util.function.Supplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class CommandDispatcherTest {

  private static final Capability ALWAYS_AVAILABLE =
      new Capability(
          "state.client",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);
  private static final Capability NEEDS_WORLD =
      new Capability(
          "world.query",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.WORLD,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  private static final CommandContract STATUS =
      CommandContract.of("status.get", "Reads the status.");
  private static final CommandContract WORLD_QUERY =
      CommandContract.of("world.query", "Reads the world.");

  private final CapabilityRegistry registry = new CapabilityRegistry();

  private CommandDispatcher dispatcher;
  private Session session;

  @BeforeEach
  void setUp() {
    this.registry.register(ALWAYS_AVAILABLE);
    this.registry.register(NEEDS_WORLD);
    this.dispatcher = new CommandDispatcher(new AccessPolicy(this.registry));
    this.session = this.session(20, 40);
  }

  @Test
  @DisplayName("Registered command is dispatched to its handler")
  void registeredCommandIsDispatched() {
    this.dispatcher.register(
        STATUS, this.handler(ALWAYS_AVAILABLE, () -> CommandResult.ok(new JsonPrimitive("ok"))));

    CommandResult.Ok result =
        Assertions.assertInstanceOf(CommandResult.Ok.class, this.dispatch("status.get"));
    Assertions.assertEquals("ok", result.result().getAsString());
  }

  @Test
  @DisplayName("Registering the same command twice is refused")
  void duplicateCommandRegistrationIsRefused() {
    CommandHandler handler =
        this.handler(ALWAYS_AVAILABLE, () -> CommandResult.ok(new JsonObject()));
    this.dispatcher.register(STATUS, handler);

    Assertions.assertThrows(
        IllegalStateException.class, () -> this.dispatcher.register(STATUS, handler));
  }

  @Test
  @DisplayName("Unknown command is refused with UNKNOWN_COMMAND")
  void unknownCommandIsRefused() {
    Assertions.assertEquals(ApiErrorCode.UNKNOWN_COMMAND, this.errorCode(this.dispatch("nope")));
  }

  @Test
  @DisplayName("Exhausted request budget is refused before the handler lookup")
  void exhaustedBudgetIsRefusedBeforeHandlerLookup() {
    this.session = this.session(1, 1);

    Assertions.assertEquals(ApiErrorCode.UNKNOWN_COMMAND, this.errorCode(this.dispatch("nope")));
    Assertions.assertEquals(ApiErrorCode.RATE_LIMITED, this.errorCode(this.dispatch("nope")));
  }

  @Test
  @DisplayName("Capability policy is applied before the handler runs")
  void capabilityPolicyIsAppliedBeforeHandler() {
    this.dispatcher.register(
        WORLD_QUERY,
        this.handler(
            NEEDS_WORLD,
            () -> {
              throw new AssertionError("Handler must not run while the policy refuses.");
            }));

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED, this.errorCode(this.dispatch("world.query")));
  }

  @Test
  @DisplayName("Handler failure is reported as INTERNAL without leaking the cause")
  void handlerFailureIsReportedAsInternal() {
    this.dispatcher.register(
        STATUS,
        this.handler(
            ALWAYS_AVAILABLE,
            () -> {
              throw new IllegalStateException("secret detail");
            }));

    CommandResult.Failed failed =
        Assertions.assertInstanceOf(CommandResult.Failed.class, this.dispatch("status.get"));
    Assertions.assertEquals(ApiErrorCode.INTERNAL, failed.error().code());
    Assertions.assertFalse(failed.error().message().contains("secret detail"));
  }

  @Test
  @DisplayName("A lambda handler receives the request context and parameters")
  void lambdaHandlerReceivesContextAndParameters() {
    this.dispatcher.register(
        STATUS,
        CommandHandler.of(
            ALWAYS_AVAILABLE,
            (context, params) ->
                CommandResult.ok(new JsonPrimitive(context.requestId() + ":" + params.size()))));

    CommandResult.Ok result =
        Assertions.assertInstanceOf(CommandResult.Ok.class, this.dispatch("status.get"));
    Assertions.assertEquals("r1:0", result.result().getAsString());
  }

  @Test
  @DisplayName("A lambda handler reports the capability it was created with")
  void lambdaHandlerReportsItsCapability() {
    Assertions.assertSame(
        NEEDS_WORLD,
        CommandHandler.of(NEEDS_WORLD, (context, params) -> CommandResult.ok(new JsonObject()))
            .capability());
  }

  private CommandResult dispatch(String command) {
    return this.dispatcher.dispatch(
        new CommandContext(this.session, ConnectionMode.MENU, "r1"),
        new RequestMessage("r1", command, new JsonObject()));
  }

  private ApiErrorCode errorCode(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private Session session(double permitsPerSecond, int burst) {
    return new Session(
        "s1",
        Mockito.mock(Session.Channel.class),
        new RequestRateLimiter(permitsPerSecond, burst, () -> 0L));
  }

  private CommandHandler handler(Capability capability, Supplier<CommandResult> result) {
    return CommandHandler.of(capability, (context, params) -> result.get());
  }
}
