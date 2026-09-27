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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionEvaluator;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class AssertionService {

  private static final String TASK_NAME = AssertStateCommandHandler.COMMAND;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final CaptureSchedule captureSchedule;
  private final ScreenInspector screenInspector;
  private final BlockInspector blockInspector;
  private final RunService runService;
  private final GuiQuery screenQuery;

  public AssertionService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      CaptureSchedule captureSchedule,
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      RunService runService) {
    this.runtimeStateService = runtimeStateService;
    this.clientTaskExecutor = clientTaskExecutor;
    this.captureSchedule = captureSchedule;
    this.screenInspector = screenInspector;
    this.blockInspector = blockInspector;
    this.runService = runService;
    this.screenQuery = new GuiQuery(false, config.guiMaxDepth(), config.guiMaxWidgets());
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The client was not inspected before the deadline.");
    }

    log.error("The assertion could not inspect the client.", cause);
    return ApiError.internal();
  }

  public CommandResult evaluate(CommandContext context, ConditionSet conditions) {
    if (conditions.requiresObservation()) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "assert.state reads the current state only, eventReceived, ticksElapsed and settled"
                  + " need wait.until."));
    }
    if (conditions.requiresScreenInspection() && this.screenInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("assert.state, no screen inspector is installed"));
    }
    if (conditions.requiresBlockInspection() && this.blockInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("assert.state, no block inspector is installed"));
    }

    CompletableFuture<RuntimeSnapshot> snapshot = this.snapshot(conditions);
    if (!conditions.requiresScreenInspection() && !conditions.requiresBlockInspection()) {
      ClientReading nothingRead = new ClientReading(null, Map.of());
      if (snapshot.isDone()) {
        return this.describe(context, conditions, snapshot.join(), nothingRead);
      }

      return CommandResult.deferred(
          snapshot
              .thenApply(published -> this.describe(context, conditions, published, nothingRead))
              .exceptionally(throwable -> CommandResult.failed(failureOf(throwable))));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.read(conditions))
            .thenCombine(
                snapshot,
                (reading, published) -> this.describe(context, conditions, published, reading))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  private ClientReading read(ConditionSet conditions) {
    GuiSnapshot gui =
        conditions.requiresScreenInspection()
            ? this.screenInspector.inspect(this.screenQuery)
            : null;
    Map<BlockPositionSnapshot, BlockStateSnapshot> blocks =
        conditions.requiresBlockInspection()
            ? this.blockInspector.inspectAll(conditions.blockPositions())
            : Map.of();

    return new ClientReading(gui, blocks);
  }

  private CompletableFuture<RuntimeSnapshot> snapshot(ConditionSet conditions) {
    if (!conditions.requiresInventory()) {
      return CompletableFuture.completedFuture(this.runtimeStateService.published());
    }
    this.captureSchedule.markInventoryRead();
    RuntimeSnapshot snapshot = this.runtimeStateService.published();
    if (snapshot.inventory() != null || !snapshot.playerAvailable()) {
      return CompletableFuture.completedFuture(snapshot);
    }

    return this.runtimeStateService.next();
  }

  private CommandResult describe(
      CommandContext context,
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      ClientReading reading) {
    ConditionContext conditionContext =
        new ConditionContext(
            this.runtimeStateService.screenStableSince(),
            this.clientTaskExecutor.queueDepth(ThreadAffinity.CLIENT_TICK),
            reading.blocks());
    GuiSnapshot gui = reading.gui();
    List<ConditionOutcome> outcomes =
        ConditionEvaluator.inspect(conditions, snapshot, gui, Set.of(), conditionContext);
    if (ConditionEvaluator.satisfied(conditions, snapshot, gui, Set.of(), conditionContext)) {
      return CommandResult.ok(AssertionResponses.passed(snapshot.sequence(), outcomes));
    }

    ApiError error =
        AssertionResponses.failed(snapshot.sequence(), conditions.requireAll(), outcomes);
    this.runService.recordFailure(
        context.session().id(), RunFailure.SOURCE_ASSERTION, error.message(), error);

    return CommandResult.failed(error);
  }

  private record ClientReading(
      GuiSnapshot gui, Map<BlockPositionSnapshot, BlockStateSnapshot> blocks) {}
}
