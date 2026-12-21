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

import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class AssertionService {

  private static final String TASK_NAME = AssertStateCommandHandler.COMMAND;
  private static final Function<Throwable, CommandResult> INSPECTION_FAILED =
      ClientTaskFailures.failedResult(
          "The client was not inspected before the deadline.",
          "The assertion could not inspect the client.");

  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final CaptureSchedule captureSchedule;
  private final ClientInspectors inspectors;
  private final RunService runService;
  private final GuiQuery screenQuery;

  public AssertionService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      CaptureSchedule captureSchedule,
      ClientInspectors inspectors,
      RunService runService) {
    this.runtimeStateService = runtimeStateService;
    this.clientTaskExecutor = clientTaskExecutor;
    this.captureSchedule = captureSchedule;
    this.inspectors = inspectors;
    this.runService = runService;
    this.screenQuery = new GuiQuery(false, config.guiMaxDepth(), config.guiMaxWidgets());
  }

  public CommandResult evaluate(
      CommandContext context, ConditionSet conditions, boolean recordsFailure) {
    if (conditions.requiresObservation()) {
      return CommandResult.failed(
          ApiError.invalidParams(
              "assert.state reads the current state only, eventReceived, chatMessage,"
                  + " movedBeyond, ticksElapsed, settled and playerStill need wait.until."));
    }
    Optional<String> missingInspector = this.inspectors.missingInspector(conditions);
    if (missingInspector.isPresent()) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(
              "assert.state, no " + missingInspector.get() + " inspector is installed"));
    }

    CompletableFuture<RuntimeSnapshot> snapshot = this.snapshot(conditions);
    if (!conditions.requiresClientInspection()) {
      ClientReading nothingRead = new ClientReading(null, this.conditionContext());
      if (snapshot.isDone()) {
        return this.describe(
            context, conditions, recordsFailure, snapshot.join(), nothingRead);
      }

      return CommandResult.deferred(
          snapshot
              .thenApply(
                  published ->
                      this.describe(
                          context, conditions, recordsFailure, published, nothingRead))
              .exceptionally(INSPECTION_FAILED));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.read(conditions))
            .thenCombine(
                snapshot,
                (reading, published) ->
                    this.describe(context, conditions, recordsFailure, published, reading))
            .exceptionally(INSPECTION_FAILED);

    return CommandResult.deferred(result);
  }

  private ClientReading read(ConditionSet conditions) {
    GuiSnapshot gui =
        conditions.requiresScreenInspection()
            ? this.inspectors.screen().inspect(this.screenQuery)
            : null;

    return new ClientReading(gui, this.inspectors.read(conditions, this.conditionContext()));
  }

  private ConditionContext conditionContext() {
    return new ConditionContext(
        this.runtimeStateService.screenStableSince(),
        this.runtimeStateService.playerStillSince(),
        this.clientTaskExecutor.queueDepth(ThreadAffinity.CLIENT_TICK));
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

    return this.runtimeStateService.nextWithInventory();
  }

  private CommandResult describe(
      CommandContext context,
      ConditionSet conditions,
      boolean recordsFailure,
      RuntimeSnapshot snapshot,
      ClientReading reading) {
    ConditionContext conditionContext = reading.context();
    GuiSnapshot gui = reading.gui();
    List<ConditionOutcome> outcomes =
        ConditionEvaluator.inspect(conditions, snapshot, gui, Set.of(), conditionContext);
    if (ConditionEvaluator.satisfied(conditions, snapshot, gui, Set.of(), conditionContext)) {
      return CommandResult.ok(AssertionResponses.passed(snapshot.sequence(), outcomes));
    }

    ApiError error =
        AssertionResponses.failed(snapshot.sequence(), conditions.requireAll(), outcomes);
    if (recordsFailure) {
      this.runService.recordFailure(
          context.session().id(), RunFailure.SOURCE_ASSERTION, error.message(), error);
    }

    return CommandResult.failed(error);
  }

  private record ClientReading(GuiSnapshot gui, ConditionContext context) {}
}
