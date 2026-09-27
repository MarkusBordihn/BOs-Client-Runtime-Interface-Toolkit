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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.replaymod;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ReplayModProvider implements RecordingProvider {

  public static final String PROVIDER_ID = "replaymod";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String MARKER_TASK = "recording.marker.replaymod";
  private static final String NOT_INSTALLED = "ReplayMod is not installed.";
  private static final String NOT_RECORDING =
      "ReplayMod is installed but not recording, start its recording first.";

  private final ReplayModRecorder recorder;
  private final ClientTaskExecutor clientTaskExecutor;
  private final AtomicInteger markerCounter = new AtomicInteger();

  private volatile RunDescriptor descriptor;

  public ReplayModProvider(
      Optional<? extends ReplayModRecorder> recorder, ClientTaskExecutor clientTaskExecutor) {
    this.recorder = recorder.orElse(null);
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  @Override
  public String id() {
    return PROVIDER_ID;
  }

  @Override
  public RecordingStatus status() {
    if (this.recorder == null) {
      return RecordingStatus.unavailable(PROVIDER_ID, NOT_INSTALLED);
    }

    if (!this.recorder.isRecording()) {
      String detail = this.recorder.detail();

      return RecordingStatus.unavailable(PROVIDER_ID, detail == null ? NOT_RECORDING : detail);
    }

    RunDescriptor active = this.descriptor;
    if (active == null) {
      return RecordingStatus.idle(PROVIDER_ID);
    }

    return new RecordingStatus(
        PROVIDER_ID, RecordingState.ACTIVE, this.markerCounter.get(), active.runId(), null, null);
  }

  @Override
  public CompletableFuture<RecordingStatus> start(RunDescriptor runDescriptor) {
    RecordingStatus status = this.status();
    if (status.state() == RecordingState.UNAVAILABLE) {
      return CompletableFuture.completedFuture(status);
    }
    this.markerCounter.set(0);
    this.descriptor = runDescriptor;
    this.submitMarker(runDescriptor.runId());

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> marker(String label) {
    if (this.descriptor == null) {
      return CompletableFuture.completedFuture(this.status());
    }
    this.markerCounter.incrementAndGet();
    this.submitMarker(label == null ? PROVIDER_ID : label);

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> stop() {
    this.descriptor = null;

    return CompletableFuture.completedFuture(this.status());
  }

  private void submitMarker(String label) {
    this.clientTaskExecutor
        .submit(ThreadAffinity.CLIENT_TICK, MARKER_TASK, () -> this.recorder.addMarker(label))
        .exceptionally(
            throwable -> {
              log.warn("Could not add the ReplayMod marker {}.", label, throwable);

              return false;
            });
  }
}
