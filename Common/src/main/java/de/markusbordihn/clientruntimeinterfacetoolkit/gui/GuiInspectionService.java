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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GuiInspectionService {

  public static final String TASK_NAME = GuiStateCommandHandler.COMMAND;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long WORKER_SHUTDOWN_TIMEOUT_MILLIS = 2000L;

  private final ClientTaskExecutor clientTaskExecutor;
  private final RuntimeStateService runtimeStateService;
  private final ScreenInspector screenInspector;
  private final int maxDepth;
  private final int maxWidgets;
  private final ExecutorService responseWorker =
      Executors.newSingleThreadExecutor(GuiInspectionService::responseWorkerThread);

  public GuiInspectionService(
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      RuntimeStateService runtimeStateService,
      ScreenInspector screenInspector) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.screenInspector = screenInspector;
    this.maxDepth = config.guiMaxDepth();
    this.maxWidgets = config.guiMaxWidgets();
  }

  private static Thread responseWorkerThread(Runnable body) {
    Thread worker = new Thread(body, Constants.MOD_ID + "-gui-worker");
    worker.setDaemon(true);
    return worker;
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The screen was not inspected before the deadline.");
    }

    log.error("Screen inspection failed.", cause);
    return ApiError.internal();
  }

  public GuiQuery defaultQuery() {
    return new GuiQuery(
        false, Math.min(GuiQuery.DEFAULT_MAX_DEPTH, this.maxDepth), this.maxWidgets);
  }

  public int maxDepth() {
    return this.maxDepth;
  }

  public int maxWidgets() {
    return this.maxWidgets;
  }

  public CommandResult request(GuiQuery query) {
    if (this.screenInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("state.gui, no screen inspector is installed"));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.screenInspector.inspect(query))
            .thenApplyAsync(this::describe, this.responseWorker)
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  public void stop() {
    this.responseWorker.shutdownNow();
    try {
      this.responseWorker.awaitTermination(WORKER_SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private CommandResult describe(GuiSnapshot gui) {
    return CommandResult.ok(GuiResponses.gui(this.runtimeStateService.latest().sequence(), gui));
  }
}
