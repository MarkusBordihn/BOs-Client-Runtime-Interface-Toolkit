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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceFileName;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceScreenshotSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ScreenshotOnlyProvider implements RecordingProvider {

  public static final String PROVIDER_ID = "screenshot";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String FILE_NAME_PREFIX = "marker";

  private final EvidenceScreenshotSource screenshotSource;
  private final EvidenceWriter evidenceWriter;
  private final AtomicInteger markerCounter = new AtomicInteger();
  private final Set<CompletableFuture<Path>> pendingMarkerWrites = ConcurrentHashMap.newKeySet();

  private volatile RunDescriptor descriptor;

  public ScreenshotOnlyProvider(
      EvidenceScreenshotSource screenshotSource, EvidenceWriter evidenceWriter) {
    this.screenshotSource = screenshotSource;
    this.evidenceWriter = evidenceWriter;
  }

  @Override
  public String id() {
    return PROVIDER_ID;
  }

  @Override
  public RecordingStatus status() {
    if (this.screenshotSource == null) {
      return RecordingStatus.unavailable(PROVIDER_ID, "No screenshot source is installed.");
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
    if (this.screenshotSource == null) {
      return CompletableFuture.completedFuture(
          RecordingStatus.unavailable(PROVIDER_ID, "No screenshot source is installed."));
    }
    this.markerCounter.set(0);
    this.descriptor = runDescriptor;

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> marker(String label) {
    RunDescriptor active = this.descriptor;
    if (active == null) {
      return CompletableFuture.completedFuture(this.status());
    }

    String fileName =
        EvidenceFileName.screenshot(FILE_NAME_PREFIX, this.markerCounter.incrementAndGet(), label);
    CompletableFuture<Path> markerWrite =
        this.screenshotSource
            .captureEvidenceImage()
            .thenCompose(image -> this.evidenceWriter.writeScreenshot(active, fileName, image))
            .exceptionally(
                throwable -> {
                  log.warn("Could not store the screenshot of marker {}.", label, throwable);
                  return null;
                });
    this.pendingMarkerWrites.add(markerWrite);
    markerWrite.whenComplete((path, throwable) -> this.pendingMarkerWrites.remove(markerWrite));

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> stop() {
    this.descriptor = null;

    return CompletableFuture.allOf(this.pendingMarkerWrites.toArray(CompletableFuture[]::new))
        .handle((ignored, throwable) -> this.status());
  }
}
