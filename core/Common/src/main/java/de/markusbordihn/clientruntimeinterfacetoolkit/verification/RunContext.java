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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunBundle;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public final class RunContext {

  private final RunDescriptor descriptor;
  private final RingBuffer<RecordedAction> actions;
  private final RingBuffer<RecordedEvent> events;
  private final RingBuffer<RuntimeSnapshot> snapshots;
  private final RingBuffer<RunCheckpoint> checkpoints;
  private final RingBuffer<RunNote> notes;
  private final AtomicInteger checkpointCounter = new AtomicInteger();

  private RunFailure failure;
  private boolean evidenceOnDisk;

  public RunContext(RunDescriptor descriptor, int ringSize) {
    this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
    this.actions = new RingBuffer<>(ringSize);
    this.events = new RingBuffer<>(ringSize);
    this.snapshots = new RingBuffer<>(ringSize);
    this.checkpoints = new RingBuffer<>(ringSize);
    this.notes = new RingBuffer<>(ringSize);
  }

  public RunDescriptor descriptor() {
    return this.descriptor;
  }

  public String runId() {
    return this.descriptor.runId();
  }

  public void recordAction(RecordedAction action) {
    this.actions.add(action);
  }

  public void recordEvent(RecordedEvent event) {
    this.events.add(event);
  }

  public void recordSnapshot(RuntimeSnapshot snapshot) {
    this.snapshots.add(snapshot);
  }

  public int nextCheckpointNumber() {
    return this.checkpointCounter.incrementAndGet();
  }

  public void recordCheckpoint(RunCheckpoint checkpoint) {
    this.checkpoints.add(checkpoint);
  }

  public void recordNote(RunNote note) {
    this.notes.add(note);
  }

  public synchronized void recordFailure(RunFailure runFailure) {
    if (this.failure == null) {
      this.failure = runFailure;
    }
  }

  public synchronized RunFailure failure() {
    return this.failure;
  }

  public synchronized void markEvidenceOnDisk() {
    this.evidenceOnDisk = true;
  }

  public synchronized boolean hasEvidenceOnDisk() {
    return this.evidenceOnDisk;
  }

  public List<RecordedAction> actions() {
    return this.actions.entries();
  }

  public List<RecordedEvent> events() {
    return this.events.entries();
  }

  public List<RuntimeSnapshot> snapshots() {
    return this.snapshots.entries();
  }

  public List<RunCheckpoint> checkpoints() {
    return this.checkpoints.entries();
  }

  public List<RunNote> notes() {
    return this.notes.entries();
  }

  public long droppedSnapshots() {
    return this.snapshots.dropped();
  }

  public long droppedActions() {
    return this.actions.dropped();
  }

  public long droppedEvents() {
    return this.events.dropped();
  }

  public RunBundle bundle(RunStatus status, String reason, Instant endedAt) {
    return new RunBundle(
        this.descriptor,
        status,
        reason,
        endedAt,
        this.checkpoints(),
        this.actions(),
        this.events(),
        this.snapshots(),
        this.notes(),
        this.failure(),
        this.droppedActions(),
        this.droppedEvents(),
        this.droppedSnapshots(),
        this.notes.dropped());
  }
}
