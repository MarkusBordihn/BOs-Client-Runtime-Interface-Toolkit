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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

final class FakeRecordingProvider implements RecordingProvider {

  private final String id;

  boolean failOnMarker;
  boolean failOnClose;
  boolean failAnswerLater;
  boolean answerNull;
  boolean recording;
  boolean closed;
  boolean recordsGameWindow;
  CompletableFuture<RecordingStatus> answer;
  Consumer<RecordingStatus> statusListener = status -> {};
  private int markers;

  FakeRecordingProvider(String id) {
    this.id = id;
  }

  @Override
  public String id() {
    return this.id;
  }

  @Override
  public boolean recordsGameWindow() {
    return this.recordsGameWindow;
  }

  @Override
  public RecordingStatus status() {
    if (!this.recording) {
      return RecordingStatus.idle(this.id);
    }

    return new RecordingStatus(this.id, RecordingState.ACTIVE, this.markers, null, null, null);
  }

  @Override
  public CompletableFuture<RecordingStatus> start(RunDescriptor descriptor) {
    if (this.answerNull) {
      return null;
    }

    if (this.failAnswerLater) {
      return CompletableFuture.failedFuture(new IllegalStateException("The recorder refused."));
    }
    if (this.answer != null) {
      return this.answer;
    }

    this.recording = true;
    this.markers = 0;

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> marker(String label) {
    if (this.failOnMarker) {
      throw new IllegalStateException("The recorder is gone.");
    }
    this.markers++;

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public CompletableFuture<RecordingStatus> stop() {
    this.recording = false;

    return CompletableFuture.completedFuture(this.status());
  }

  @Override
  public void setStatusListener(Consumer<RecordingStatus> statusListener) {
    this.statusListener = statusListener;
  }

  @Override
  public void close() {
    if (this.failOnClose) {
      throw new IllegalStateException("The recorder is gone.");
    }
    this.closed = true;
  }
}
