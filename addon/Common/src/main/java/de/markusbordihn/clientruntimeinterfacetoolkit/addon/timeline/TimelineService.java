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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.Timeline;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.timeline.TimelineStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ClientTickHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.CommandRunner;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsResetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class TimelineService
    implements ToolkitLifecycleListener, RunLifecycleListener, ClientTickHook {

  public static final Capability CAPABILITY =
      new Capability(
          ToolkitAddonExtension.COMMAND_PREFIX + ".timeline",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.WORLD,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);

  static final String CANCELLED = "The timeline was cancelled.";
  static final String SESSION_CLOSED = "The session that started the timeline closed.";
  static final String TOOLKIT_STOPPING = "The toolkit stopped.";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long NANOS_PER_MILLISECOND = 1_000_000L;

  private final CommandRunner commandRunner;
  private final BooleanSupplier worldTicking;
  private final LongSupplier nanoTimeSource;
  private final List<Awaiter> awaiters = new ArrayList<>();
  private CommandContext ownerContext;
  private TimelinePlayback playback;
  private long lastTimelineId;

  public TimelineService(
      CommandRunner commandRunner, BooleanSupplier worldTicking, LongSupplier nanoTimeSource) {
    this.commandRunner = Objects.requireNonNull(commandRunner, "commandRunner");
    this.worldTicking = Objects.requireNonNull(worldTicking, "worldTicking");
    this.nanoTimeSource = Objects.requireNonNull(nanoTimeSource, "nanoTimeSource");
  }

  public synchronized TimelineStatus status() {
    return this.playback == null ? null : this.playback.status();
  }

  public synchronized TimelineStatus start(CommandContext context, Timeline timeline) {
    if (this.playback != null && this.playback.isActive()) {
      throw new IllegalStateException(
          "Timeline "
              + this.lastTimelineId
              + " is still "
              + this.playback.state().wireName()
              + "; cancel it before starting another.");
    }

    this.playback =
        new TimelinePlayback(
            this.lastTimelineId + 1, timeline, this.commandRunner, context, this.nanoTimeSource);
    this.lastTimelineId++;
    this.ownerContext = context;
    return this.playback.status();
  }

  public synchronized CommandResult await(int timeoutMillis) {
    if (this.playback == null || !this.playback.isActive()) {
      return CommandResult.ok(TimelineResponses.result(this.status()));
    }

    CompletableFuture<CommandResult> future = new CompletableFuture<>();
    this.awaiters.add(
        new Awaiter(
            future,
            this.nanoTimeSource.getAsLong() + timeoutMillis * NANOS_PER_MILLISECOND,
            timeoutMillis));
    return CommandResult.deferred(future);
  }

  public synchronized boolean cancel() {
    if (this.playback == null || !this.playback.end(TimelineState.CANCELLED, CANCELLED)) {
      return false;
    }

    this.tearDown();
    this.settleAwaiters();
    return true;
  }

  public synchronized boolean pause() {
    return this.playback != null && this.playback.pause();
  }

  public synchronized boolean resume() {
    return this.playback != null && this.playback.resume();
  }

  @Override
  public synchronized void clientTick() {
    if (this.playback != null && this.playback.isTicking()) {
      this.tickPlayback();
    }
    this.settleAwaiters();
  }

  @Override
  public synchronized void sessionClosed(String sessionId) {
    if (this.isOwnedBy(sessionId)) {
      this.playback.end(TimelineState.CANCELLED, SESSION_CLOSED);
      this.settleAwaiters();
    }
  }

  @Override
  public synchronized void toolkitStopping() {
    if (this.playback != null) {
      this.playback.end(TimelineState.CANCELLED, TOOLKIT_STOPPING);
    }
    this.settleAwaiters();
  }

  @Override
  public synchronized void runEnded(RunDescriptor descriptor, RunStatus status) {
    if (status != RunStatus.PASS
        && this.isOwnedBy(descriptor.sessionId())
        && this.playback.end(
            TimelineState.CANCELLED, "The run ended with status " + status.wireName() + ".")) {
      this.tearDown();
      this.settleAwaiters();
    }
  }

  private void tickPlayback() {
    try {
      if (this.worldTicking.getAsBoolean()) {
        this.playback.tick();
      }
    } catch (RuntimeException e) {
      log.error("Timeline {} failed:", this.lastTimelineId, e);
      this.playback.failInternally(String.valueOf(e.getMessage()));
    }
    if (this.playback.state() == TimelineState.FAILED) {
      this.tearDown();
    } else if (this.playback.state() == TimelineState.COMPLETED) {
      this.resetRenderSettings();
    }
  }

  private void settleAwaiters() {
    if (this.awaiters.isEmpty()) {
      return;
    }

    if (!this.playback.isActive()) {
      CommandResult result = CommandResult.ok(TimelineResponses.result(this.playback.status()));
      this.awaiters.forEach(awaiter -> awaiter.future().complete(result));
      this.awaiters.clear();
      return;
    }

    long now = this.nanoTimeSource.getAsLong();
    Iterator<Awaiter> pending = this.awaiters.iterator();
    while (pending.hasNext()) {
      Awaiter awaiter = pending.next();
      if (now - awaiter.deadlineNanos() >= 0) {
        awaiter
            .future()
            .complete(
                CommandResult.failed(
                    ApiError.timeout(
                        "Timeline "
                            + this.lastTimelineId
                            + " was still "
                            + this.playback.state().wireName()
                            + " after "
                            + awaiter.timeoutMillis()
                            + " ms.")));
        pending.remove();
      }
    }
  }

  private boolean isOwnedBy(String sessionId) {
    return this.playback != null
        && this.playback.isActive()
        && this.ownerContext.session().id().equals(sessionId);
  }

  private void tearDown() {
    if (this.playback.sentCameraCommand()) {
      this.runQuietly(CameraReleaseCommandHandler.COMMAND, new JsonObject());
    }
    this.runQuietly(ReleaseAllAction.COMMAND, new JsonObject());
    this.resetRenderSettings();
  }

  private void resetRenderSettings() {
    List<String> keys = this.playback.sentRenderSettingKeys();
    if (keys.isEmpty()) {
      return;
    }

    JsonArray keyValues = new JsonArray();
    keys.forEach(keyValues::add);
    JsonObject params = new JsonObject();
    params.add(RenderSettingsResetCommandHandler.PARAM_KEYS, keyValues);
    this.runQuietly(RenderSettingsService.RESET_COMMAND, params);
  }

  private void runQuietly(String command, JsonObject params) {
    try {
      CommandResult result = this.commandRunner.run(this.ownerContext, command, params);
      if (result instanceof CommandResult.Failed failed) {
        log.warn(
            "Timeline {} could not run {}: {}",
            this.lastTimelineId,
            command,
            failed.error().message());
      }
    } catch (RuntimeException e) {
      log.warn("Timeline {} could not run {}:", this.lastTimelineId, command, e);
    }
  }

  private record Awaiter(
      CompletableFuture<CommandResult> future, long deadlineNanos, int timeoutMillis) {}
}
