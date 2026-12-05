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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunBundle;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceFileName;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceScreenshotSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RunService {

  public static final int MAXIMUM_NAME_LENGTH = 64;
  public static final int MAXIMUM_TAGS = 16;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final DateTimeFormatter RUN_ID_TIME =
      DateTimeFormatter.ofPattern("HHmmss").withZone(ZoneId.systemDefault());
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int RUN_ID_SUFFIX_BOUND = 0x10000;
  private static final String CHECKPOINT_FILE_NAME_PREFIX = "checkpoint";
  private static final String ABANDONED_REASON = "The session closed before run.end.";

  private final Map<String, RunContext> runs = new ConcurrentHashMap<>();
  private final RuntimeStateService runtimeStateService;
  private final EvidenceWriter evidenceWriter;
  private final EvidenceScreenshotSource screenshotSource;
  private final RunLifecycleListener runLifecycleListener;
  private final boolean enabled;
  private final int ringSize;

  public RunService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      EvidenceWriter evidenceWriter,
      EvidenceScreenshotSource screenshotSource) {
    this(config, runtimeStateService, evidenceWriter, screenshotSource, RunLifecycleListener.NONE);
  }

  public RunService(
      ToolkitConfig config,
      RuntimeStateService runtimeStateService,
      EvidenceWriter evidenceWriter,
      EvidenceScreenshotSource screenshotSource,
      RunLifecycleListener runLifecycleListener) {
    this.runtimeStateService = runtimeStateService;
    this.evidenceWriter = evidenceWriter;
    this.screenshotSource = screenshotSource;
    this.runLifecycleListener =
        Objects.requireNonNull(runLifecycleListener, "runLifecycleListener");
    this.enabled = config.evidenceEnabled();
    this.ringSize = config.evidenceSnapshotRingSize();
  }

  public static ApiError noActiveRun() {
    return ApiError.policyDenied("The session has no active run.");
  }

  private static String nextRunId(Instant startedAt) {
    return RUN_ID_TIME.format(startedAt)
        + "-"
        + String.format(Locale.ROOT, "%04x", RANDOM.nextInt(RUN_ID_SUFFIX_BOUND));
  }

  public boolean hasActiveRun() {
    return !this.runs.isEmpty();
  }

  public CommandResult begin(CommandContext context, String name, List<String> tags) {
    if (!this.enabled) {
      return CommandResult.failed(ApiError.capabilityUnavailable("run, evidence is turned off"));
    }

    String sessionId = context.session().id();
    Instant startedAt = Instant.now();
    RunDescriptor descriptor =
        new RunDescriptor(nextRunId(startedAt), name, tags, sessionId, startedAt);
    if (this.runs.putIfAbsent(sessionId, new RunContext(descriptor, this.ringSize)) != null) {
      return CommandResult.failed(ApiError.policyDenied("The session already runs a test."));
    }

    this.runLifecycleListener.runBegun(descriptor);

    return CommandResult.ok(RunResponses.begun(descriptor));
  }

  public CommandResult checkpoint(CommandContext context, String name, boolean screenshot) {
    RunContext run = this.runs.get(context.session().id());
    if (run == null) {
      return CommandResult.failed(noActiveRun());
    }

    RuntimeSnapshot snapshot = this.runtimeStateService.published();
    RunCheckpoint checkpoint =
        new RunCheckpoint(name, Instant.now(), snapshot.sequence(), snapshot.gameTick(), null);
    if (!screenshot || this.screenshotSource == null) {
      this.recordCheckpoint(run, checkpoint);

      return CommandResult.ok(RunResponses.checkpoint(run.descriptor(), checkpoint));
    }

    String fileName =
        EvidenceFileName.screenshot(CHECKPOINT_FILE_NAME_PREFIX, run.nextCheckpointNumber(), name);
    CompletableFuture<CommandResult> result =
        this.screenshotSource
            .captureEvidenceImage()
            .thenCompose(
                image -> this.evidenceWriter.writeScreenshot(run.descriptor(), fileName, image))
            .handle(
                (path, throwable) -> this.completeCheckpoint(run, checkpoint, fileName, throwable));

    return CommandResult.deferred(result);
  }

  public CommandResult end(
      CommandContext context, RunStatus status, String reason, boolean keepEvidence) {
    RunContext run = this.runs.remove(context.session().id());
    if (run == null) {
      return CommandResult.failed(noActiveRun());
    }

    this.runLifecycleListener.runEnded(run.descriptor(), status);

    Instant endedAt = Instant.now();
    if (status.keepsEvidence() && reason != null) {
      run.recordFailure(new RunFailure(endedAt, RunFailure.SOURCE_RUN_END, reason, null));
    }
    long durationMillis = Duration.between(run.descriptor().startedAt(), endedAt).toMillis();
    if (!this.writesEvidence(run, status, keepEvidence)) {
      return CommandResult.ok(RunResponses.ended(run.descriptor(), status, null, durationMillis));
    }

    RunBundle bundle = run.bundle(status, reason, endedAt);
    CompletableFuture<CommandResult> result =
        this.failureScreenshot(run, status)
            .thenCombine(this.evidenceWriter.write(bundle), (ignoredScreenshot, path) -> path)
            .handle(
                (path, throwable) ->
                    this.completeEnd(run.descriptor(), status, durationMillis, path, throwable));

    return CommandResult.deferred(result);
  }

  public RunDescriptor activeRun(String sessionId) {
    RunContext run = this.runs.get(sessionId);

    return run == null ? null : run.descriptor();
  }

  public void markEvidenceOnDisk(String sessionId) {
    RunContext run = this.runs.get(sessionId);
    if (run != null) {
      run.markEvidenceOnDisk();
    }
  }

  public void recordAction(String sessionId, String requestId, String command, String outcome) {
    RunContext run = this.runs.get(sessionId);
    if (run != null) {
      run.recordAction(new RecordedAction(Instant.now(), requestId, command, outcome));
    }
  }

  public void recordFailure(String sessionId, String source, String reason, ApiError error) {
    RunContext run = this.runs.get(sessionId);
    if (run != null) {
      run.recordFailure(new RunFailure(Instant.now(), source, reason, error));
    }
  }

  public boolean addNote(RunDescriptor descriptor, RunNote note) {
    RunContext run = this.runs.get(descriptor.sessionId());
    if (run == null || !run.runId().equals(descriptor.runId())) {
      return false;
    }

    run.recordNote(note);
    return true;
  }

  public void tick(RuntimeSnapshot published, List<ToolkitEvent> events) {
    if (this.runs.isEmpty()) {
      return;
    }

    Instant now = Instant.now();
    for (RunContext run : this.runs.values()) {
      run.recordSnapshot(published);
      for (ToolkitEvent event : events) {
        run.recordEvent(
            new RecordedEvent(now, event.wireName(), event.sequence(), event.gameTick()));
      }
    }
  }

  public void sessionClosed(String sessionId) {
    RunContext run = this.runs.remove(sessionId);
    if (run == null) {
      return;
    }

    this.runLifecycleListener.runEnded(run.descriptor(), RunStatus.ABORTED);

    Instant endedAt = Instant.now();
    run.recordFailure(
        new RunFailure(endedAt, RunFailure.SOURCE_SESSION_CLOSED, ABANDONED_REASON, null));
    if (!this.writesEvidence(run, RunStatus.ABORTED, false)) {
      return;
    }

    this.evidenceWriter
        .write(run.bundle(RunStatus.ABORTED, ABANDONED_REASON, endedAt))
        .whenComplete((path, throwable) -> this.completeAbandoned(run.runId(), path, throwable));
  }

  public void stop() {
    this.runs.clear();
    this.evidenceWriter.stop();
  }

  private void completeAbandoned(String runId, Path evidencePath, Throwable throwable) {
    if (throwable != null) {
      log.error("Could not write the evidence bundle of abandoned run {}.", runId, throwable);

      return;
    }

    log.info(
        "Run {} ended as aborted because its session closed, evidence in {}.",
        runId,
        this.evidenceWriter.reportedPath(evidencePath));
  }

  private boolean writesEvidence(RunContext run, RunStatus status, boolean keepEvidence) {
    return this.enabled && (status.keepsEvidence() || keepEvidence || run.hasEvidenceOnDisk());
  }

  private CompletableFuture<Path> failureScreenshot(RunContext run, RunStatus status) {
    if (this.screenshotSource == null || !status.keepsEvidence()) {
      return CompletableFuture.completedFuture(null);
    }

    return this.screenshotSource
        .captureEvidenceImage()
        .thenCompose(
            image ->
                this.evidenceWriter.writeScreenshot(
                    run.descriptor(), EvidenceWriter.FILE_SCREENSHOT, image))
        .exceptionally(
            throwable -> {
              log.warn("Could not capture the screenshot of run {}.", run.runId(), throwable);
              return null;
            });
  }

  private CommandResult completeCheckpoint(
      RunContext run, RunCheckpoint checkpoint, String fileName, Throwable throwable) {
    if (throwable != null) {
      log.warn("Could not store the screenshot of checkpoint {}.", checkpoint.name(), throwable);
      this.recordCheckpoint(run, checkpoint);

      return CommandResult.ok(RunResponses.checkpoint(run.descriptor(), checkpoint));
    }

    RunCheckpoint stored = checkpoint.withScreenshotFile(fileName);
    this.recordCheckpoint(run, stored);
    run.markEvidenceOnDisk();

    return CommandResult.ok(RunResponses.checkpoint(run.descriptor(), stored));
  }

  private void recordCheckpoint(RunContext run, RunCheckpoint checkpoint) {
    run.recordCheckpoint(checkpoint);
    this.runLifecycleListener.checkpointRecorded(run.descriptor(), checkpoint);
  }

  private CommandResult completeEnd(
      RunDescriptor descriptor,
      RunStatus status,
      long durationMillis,
      Path evidencePath,
      Throwable throwable) {
    if (throwable != null) {
      log.error("Could not write the evidence bundle of run {}.", descriptor.runId(), throwable);

      return CommandResult.failed(ApiError.internal());
    }

    return CommandResult.ok(
        RunResponses.ended(
            descriptor, status, this.evidenceWriter.reportedPath(evidencePath), durationMillis));
  }
}
