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

package de.markusbordihn.clientruntimeinterfacetoolkit.wait;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WaitCommandHandlerTest {

  private static final String PENDING_CONDITION = "{\"all\":[{\"worldLoaded\":false}]}";

  private final AtomicLong clock = new AtomicLong();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final WaitService waitService =
      new WaitService(
          ToolkitConfig.DEFAULT,
          this.runtimeStateService,
          new LocalProfileService(),
          new CaptureSchedule(),
          null,
          new ClientTaskExecutor(),
          this.clock::get);
  private final WaitCommandHandler handler =
      new WaitCommandHandler(this.waitService, new AccessPolicy(registry()));

  private static CapabilityRegistry registry() {
    CapabilityRegistry registry = new CapabilityRegistry();
    ToolkitCapability.ALL.forEach(registry::register);
    return registry;
  }

  @BeforeEach
  void publishFirstSnapshot() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
  }

  @Test
  @DisplayName("The command needs the wait capability")
  void commandNeedsTheWaitCapability() {
    Assertions.assertEquals(ToolkitCapability.WAIT.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("A condition that already holds is answered right away")
  void conditionThatAlreadyHoldsIsAnsweredRightAway() {
    JsonObject result = CommandFixtures.resultOf(this.handle("{\"all\":[{\"worldLoaded\":true}]}"));

    Assertions.assertTrue(result.get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("A missing timeout falls back to the configured maximum")
  void missingTimeoutFallsBackToTheConfiguredMaximum() {
    CompletableFuture<CommandResult> future =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, this.handle(PENDING_CONDITION))
            .future();

    this.clock.set(TimeUnit.MILLISECONDS.toNanos(this.waitService.maxTimeoutMillis()) - 1L);
    this.waitService.expireOverdue();
    Assertions.assertNull(future.getNow(null));

    this.clock.set(TimeUnit.MILLISECONDS.toNanos(this.waitService.maxTimeoutMillis()));
    this.waitService.expireOverdue();
    this.assertFailed(future.getNow(null), ApiErrorCode.TIMEOUT);
  }

  @Test
  @DisplayName("A requested timeout replaces the configured maximum")
  void requestedTimeoutReplacesTheConfiguredMaximum() {
    JsonObject params = this.params(PENDING_CONDITION);
    params.addProperty("timeoutMillis", 250);
    CompletableFuture<CommandResult> future =
        Assertions.assertInstanceOf(
                CommandResult.Deferred.class,
                this.handler.handle(CommandFixtures.context(), params))
            .future();

    this.clock.set(TimeUnit.MILLISECONDS.toNanos(250));
    this.waitService.expireOverdue();

    this.assertFailed(future.getNow(null), ApiErrorCode.TIMEOUT);
  }

  @Test
  @DisplayName("A timeout outside the allowed range is refused")
  void timeoutOutsideTheAllowedRangeIsRefused() {
    this.assertInvalid(0);
    this.assertInvalid(-1);
    this.assertInvalid(this.waitService.maxTimeoutMillis() + 1);
  }

  @Test
  @DisplayName("A timeout that is not a number is refused")
  void timeoutThatIsNotANumberIsRefused() {
    JsonObject params = this.params(PENDING_CONDITION);
    params.addProperty("timeoutMillis", "soon");

    this.assertFailed(
        this.handler.handle(CommandFixtures.context(), params), ApiErrorCode.INVALID_PARAMS);
  }

  @Test
  @DisplayName("A malformed condition set is refused")
  void malformedConditionSetIsRefused() {
    this.assertFailed(this.handle("{}"), ApiErrorCode.INVALID_PARAMS);
    this.assertFailed(this.handle("{\"all\":[{\"moodAtLeast\":3}]}"), ApiErrorCode.INVALID_PARAMS);
  }

  @Test
  @DisplayName("A widget condition is refused while no screen inspector is installed")
  void widgetConditionIsRefusedWithoutScreenInspector() {
    this.assertFailed(
        this.handle("{\"all\":[{\"widgetPresent\":{\"text\":\"Done\"}}]}"),
        ApiErrorCode.CAPABILITY_UNAVAILABLE);
  }

  private CommandResult handle(String params) {
    return this.handler.handle(CommandFixtures.context(), this.params(params));
  }

  private JsonObject params(String params) {
    return JsonParser.parseString(params).getAsJsonObject();
  }

  private void assertInvalid(int timeoutMillis) {
    JsonObject params = this.params(PENDING_CONDITION);
    params.addProperty("timeoutMillis", timeoutMillis);

    this.assertFailed(
        this.handler.handle(CommandFixtures.context(), params), ApiErrorCode.INVALID_PARAMS);
  }

  private void assertFailed(CommandResult result, ApiErrorCode code) {
    CommandResult.Failed failed = Assertions.assertInstanceOf(CommandResult.Failed.class, result);
    Assertions.assertEquals(code, failed.error().code());
  }
}
