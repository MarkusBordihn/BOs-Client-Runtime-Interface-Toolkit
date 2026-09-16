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

package de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionRuntime;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsActionsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsEventsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsExecutorField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsRequestsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsSessionsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.DiagnosticsSnapshotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public final class DiagnosticsHandler {

  private static final int P50 = 50;
  private static final int P99 = 99;

  private final Metrics metrics;
  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final EventDispatcher eventDispatcher;
  private final Optional<ActionRuntime> actionRuntime;
  private final Clock clock;

  public DiagnosticsHandler(
      Metrics metrics,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      EventDispatcher eventDispatcher,
      Optional<ActionRuntime> actionRuntime) {
    this(
        metrics,
        runtimeStateService,
        clientTaskExecutor,
        eventDispatcher,
        actionRuntime,
        Clock.systemUTC());
  }

  public DiagnosticsHandler(
      Metrics metrics,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      EventDispatcher eventDispatcher,
      Optional<ActionRuntime> actionRuntime,
      Clock clock) {
    this.metrics = Objects.requireNonNull(metrics, "metrics");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher");
    this.actionRuntime = Objects.requireNonNull(actionRuntime, "actionRuntime");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public JsonObject diagnostics() {
    JsonObject diagnostics = new JsonObject();
    diagnostics.addProperty("uptimeMillis", this.metrics.uptimeMillis());
    diagnostics.add("snapshot", this.describeSnapshot());
    diagnostics.add("requests", this.describeRequests());
    diagnostics.add("executor", this.describeExecutor());
    diagnostics.add("actions", this.describeActions());
    diagnostics.add("events", this.describeEvents());
    diagnostics.add("sessions", this.describeSessions());
    return diagnostics;
  }

  private JsonObject describeSnapshot() {
    RuntimeSnapshot published = this.runtimeStateService.published();

    JsonObject described = new JsonObject();
    described.addProperty(
        DiagnosticsSnapshotField.AGE_MILLIS.wireName(), this.snapshotAgeMillis(published));
    described.addProperty(DiagnosticsSnapshotField.SEQUENCE.wireName(), published.sequence());
    described.addProperty(
        DiagnosticsSnapshotField.TICK_MICROS_P50.wireName(), this.metrics.tickMicros(P50));
    described.addProperty(
        DiagnosticsSnapshotField.TICK_MICROS_P99.wireName(), this.metrics.tickMicros(P99));
    return described;
  }

  private long snapshotAgeMillis(RuntimeSnapshot published) {
    if (published.sequence() == 0L) {
      return 0L;
    }

    return Math.max(0L, Duration.between(published.capturedAt(), this.clock.instant()).toMillis());
  }

  private JsonObject describeRequests() {
    JsonObject described = new JsonObject();
    described.addProperty(DiagnosticsRequestsField.TOTAL.wireName(), this.metrics.requestCount());
    described.addProperty(
        DiagnosticsRequestsField.LATENCY_MILLIS_P50.wireName(),
        this.metrics.requestLatencyMillis(P50));
    described.addProperty(
        DiagnosticsRequestsField.LATENCY_MILLIS_P99.wireName(),
        this.metrics.requestLatencyMillis(P99));
    described.addProperty(
        DiagnosticsRequestsField.UNAUTHORIZED.wireName(), this.metrics.unauthorizedCount());
    described.addProperty(
        DiagnosticsRequestsField.RATE_LIMITED.wireName(), this.metrics.rateLimitedCount());
    described.addProperty(DiagnosticsRequestsField.FAILED.wireName(), this.metrics.failedCount());
    return described;
  }

  private JsonObject describeExecutor() {
    JsonObject described = new JsonObject();
    described.addProperty(
        DiagnosticsExecutorField.CLIENT_QUEUE_DEPTH.wireName(),
        this.clientTaskExecutor.queueDepth(ThreadAffinity.CLIENT_TICK));
    described.addProperty(
        DiagnosticsExecutorField.RENDER_QUEUE_DEPTH.wireName(),
        this.clientTaskExecutor.queueDepth(ThreadAffinity.RENDER_FRAME));
    described.addProperty(
        DiagnosticsExecutorField.REJECTED.wireName(), this.clientTaskExecutor.rejectedCount());
    described.addProperty(
        DiagnosticsExecutorField.TIMEOUTS.wireName(), this.clientTaskExecutor.timeoutCount());
    return described;
  }

  private JsonObject describeActions() {
    JsonObject described = new JsonObject();
    described.addProperty(
        DiagnosticsActionsField.QUEUE_DEPTH.wireName(),
        this.actionRuntime.map(ActionRuntime::queueDepth).orElse(0));
    described.addProperty(
        DiagnosticsActionsField.REJECTED.wireName(),
        this.actionRuntime.map(ActionRuntime::rejectedCount).orElse(0L));
    return described;
  }

  private JsonObject describeEvents() {
    JsonObject described = new JsonObject();
    described.addProperty(
        DiagnosticsEventsField.DELIVERED.wireName(), this.eventDispatcher.deliveredCount());
    described.addProperty(
        DiagnosticsEventsField.DROPPED.wireName(), this.eventDispatcher.droppedCount());
    described.addProperty(
        DiagnosticsEventsField.SUBSCRIBERS.wireName(), this.eventDispatcher.subscriberCount());
    return described;
  }

  private JsonObject describeSessions() {
    JsonObject described = new JsonObject();
    described.addProperty(
        DiagnosticsSessionsField.ACTIVE.wireName(), this.metrics.activeSessions());
    described.addProperty(DiagnosticsSessionsField.PEAK.wireName(), this.metrics.peakSessions());
    described.addProperty(
        DiagnosticsSessionsField.REJECTED.wireName(), this.metrics.rejectedSessionCount());
    return described;
  }
}
