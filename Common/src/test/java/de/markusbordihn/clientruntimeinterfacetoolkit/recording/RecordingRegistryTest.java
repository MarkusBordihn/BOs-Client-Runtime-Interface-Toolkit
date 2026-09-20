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
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecordingRegistryTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);

  private final RecordingProvider builtIn = new FakeProvider("built-in");
  private final RecordingRegistry registry = new RecordingRegistry(this.builtIn);

  @Test
  @DisplayName("The built-in provider is registered and records without a name")
  void builtInProviderRecordsWithoutAName() {
    Assertions.assertEquals("built-in", this.registry.builtInProviderId());
    Assertions.assertTrue(this.registry.knows("built-in"));
    Assertions.assertFalse(this.registry.isRecording());

    RecordingStatus started = this.registry.start(null, DESCRIPTOR);

    Assertions.assertEquals("built-in", started.provider());
    Assertions.assertEquals(RecordingState.ACTIVE, started.state());
    Assertions.assertTrue(this.registry.isRecording());
  }

  @Test
  @DisplayName("An unknown provider answers unavailable and starts nothing")
  void unknownProviderAnswersUnavailable() {
    RecordingStatus status = this.registry.start("obs", DESCRIPTOR);

    Assertions.assertEquals("obs", status.provider());
    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("Starting another provider stops the running one")
  void startingAnotherProviderStopsTheRunningOne() {
    FakeProvider other = new FakeProvider("other");
    this.registry.register(other);
    this.registry.start(null, DESCRIPTOR);
    this.registry.start("other", DESCRIPTOR);

    Assertions.assertEquals(RecordingState.IDLE, this.builtIn.status().state());
    Assertions.assertEquals(RecordingState.ACTIVE, other.status().state());
    Assertions.assertEquals(List.of("built-in", "other"), List.copyOf(this.registry.providerIds()));
  }

  @Test
  @DisplayName("A marker without a running provider counts nothing")
  void markerWithoutARunningProviderCountsNothing() {
    RecordingStatus status = this.registry.marker("before the click");

    Assertions.assertEquals(RecordingState.IDLE, status.state());
    Assertions.assertEquals(0, status.markers());
  }

  @Test
  @DisplayName("A marker of a running provider raises the counter")
  void markerOfARunningProviderRaisesTheCounter() {
    this.registry.start(null, DESCRIPTOR);
    this.registry.marker("first");

    Assertions.assertEquals(2, this.registry.marker("second").markers());
  }

  @Test
  @DisplayName("Stopping twice answers idle instead of failing")
  void stoppingTwiceAnswersIdle() {
    this.registry.start(null, DESCRIPTOR);

    Assertions.assertEquals(RecordingState.IDLE, this.registry.stop().state());
    Assertions.assertEquals(RecordingState.IDLE, this.registry.stop().state());
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A closed owning session stops the recording it started")
  void closedOwningSessionStopsTheRecording() {
    this.registry.start(null, DESCRIPTOR);
    this.registry.sessionClosed(DESCRIPTOR.sessionId());

    Assertions.assertFalse(this.registry.isRecording());
    Assertions.assertEquals(RecordingState.IDLE, this.builtIn.status().state());
  }

  @Test
  @DisplayName("A closed session of another driver keeps the recording running")
  void closedSessionOfAnotherDriverKeepsTheRecordingRunning() {
    this.registry.start(null, DESCRIPTOR);
    this.registry.sessionClosed("s2");

    Assertions.assertTrue(this.registry.isRecording());
    Assertions.assertEquals(RecordingState.ACTIVE, this.builtIn.status().state());
  }

  @Test
  @DisplayName("A provider that throws is removed instead of failing the run")
  void aProviderThatThrowsIsRemoved() {
    FakeProvider failing = new FakeProvider("failing");
    failing.failOnMarker = true;
    this.registry.register(failing);
    this.registry.start("failing", DESCRIPTOR);

    RecordingStatus status = this.registry.marker("boom");

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertFalse(this.registry.knows("failing"));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A provider without an id is ignored")
  void providerWithoutAnIdIsIgnored() {
    this.registry.register(new FakeProvider(" "));

    Assertions.assertEquals(List.of("built-in"), List.copyOf(this.registry.providerIds()));
  }

  @Test
  @DisplayName("A provider answering null is reported as idle")
  void providerAnsweringNullIsReportedAsIdle() {
    FakeProvider silent = new FakeProvider("silent");
    silent.answerNull = true;
    this.registry.register(silent);

    Assertions.assertEquals(RecordingState.IDLE, this.registry.start("silent", DESCRIPTOR).state());
  }

  @Test
  @DisplayName("Every installed provider reports its own status")
  void everyInstalledProviderReportsItsOwnStatus() {
    this.registry.register(new FakeProvider("other"));

    Assertions.assertEquals(
        List.of("built-in", "other"),
        this.registry.statuses().stream().map(RecordingStatus::provider).toList());
  }

  @Test
  @DisplayName("A selected provider records without a name")
  void selectedProviderRecordsWithoutAName() {
    FakeProvider other = new FakeProvider("other");
    this.registry.register(other);

    Assertions.assertEquals(RecordingState.IDLE, this.registry.select("other").state());
    Assertions.assertEquals("other", this.registry.selectedProviderId());
    Assertions.assertEquals("other", this.registry.start(null, DESCRIPTOR).provider());
  }

  @Test
  @DisplayName("Selecting an unknown provider changes nothing")
  void selectingAnUnknownProviderChangesNothing() {
    RecordingStatus status = this.registry.select("obs");

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertNull(this.registry.selectedProviderId());
  }

  @Test
  @DisplayName("A removed provider loses the selection")
  void removedProviderLosesTheSelection() {
    FakeProvider failing = new FakeProvider("failing");
    failing.failOnMarker = true;
    this.registry.register(failing);
    this.registry.select("failing");
    this.registry.start(null, DESCRIPTOR);
    this.registry.marker("boom");

    Assertions.assertNull(this.registry.selectedProviderId());
    Assertions.assertEquals("built-in", this.registry.status().provider());
  }

  @Test
  @DisplayName("Closing the registry closes every provider")
  void closingTheRegistryClosesEveryProvider() {
    FakeProvider other = new FakeProvider("other");
    this.registry.register(other);
    this.registry.start(null, DESCRIPTOR);
    this.registry.close();

    Assertions.assertTrue(((FakeProvider) this.builtIn).closed);
    Assertions.assertTrue(other.closed);
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A provider failing to close does not stop the others")
  void providerFailingToCloseDoesNotStopTheOthers() {
    FakeProvider failing = new FakeProvider("failing");
    failing.failOnClose = true;
    this.registry.register(failing);
    FakeProvider other = new FakeProvider("other");
    this.registry.register(other);
    this.registry.close();

    Assertions.assertTrue(other.closed);
  }

  private static final class FakeProvider implements RecordingProvider {

    private final String id;

    private boolean failOnMarker;
    private boolean failOnClose;
    private boolean answerNull;
    private boolean recording;
    private boolean closed;
    private int markers;

    private FakeProvider(String id) {
      this.id = id;
    }

    @Override
    public String id() {
      return this.id;
    }

    @Override
    public RecordingStatus status() {
      if (!this.recording) {
        return RecordingStatus.idle(this.id);
      }

      return new RecordingStatus(this.id, RecordingState.ACTIVE, this.markers, null);
    }

    @Override
    public RecordingStatus start(RunDescriptor descriptor) {
      if (this.answerNull) {
        return null;
      }
      this.recording = true;
      this.markers = 0;

      return this.status();
    }

    @Override
    public RecordingStatus marker(String label) {
      if (this.failOnMarker) {
        throw new IllegalStateException("The recorder is gone.");
      }
      this.markers++;

      return this.status();
    }

    @Override
    public RecordingStatus stop() {
      this.recording = false;

      return this.status();
    }

    @Override
    public void close() {
      if (this.failOnClose) {
        throw new IllegalStateException("The recorder is gone.");
      }
      this.closed = true;
    }
  }
}
