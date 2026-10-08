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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecordingRegistryTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);

  private final List<RecordingStatus> announced = new ArrayList<>();
  private final AtomicInteger endedRecordings = new AtomicInteger();
  private final RecordingProvider builtIn = new FakeRecordingProvider("built-in");
  private final RecordingRegistry registry =
      new RecordingRegistry(
          this.builtIn, this.announced::add, this.endedRecordings::incrementAndGet);

  @Test
  @DisplayName("The built-in provider is registered and records without a name")
  void builtInProviderRecordsWithoutAName() {
    Assertions.assertEquals("built-in", this.registry.builtInProviderId());
    Assertions.assertTrue(this.registry.knows("built-in"));
    Assertions.assertFalse(this.registry.isRecording());

    RecordingStatus started =
        this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals("built-in", started.provider());
    Assertions.assertEquals(RecordingState.ACTIVE, started.state());
    Assertions.assertTrue(this.registry.isRecording());
  }

  @Test
  @DisplayName("An unknown provider answers unavailable and starts nothing")
  void unknownProviderAnswersUnavailable() {
    RecordingStatus status =
        this.registry.start("missing", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals("missing", status.provider());
    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("Starting another provider stops the running one")
  void startingAnotherProviderStopsTheRunningOne() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.start("other", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals(RecordingState.IDLE, this.builtIn.status().state());
    Assertions.assertEquals(RecordingState.ACTIVE, other.status().state());
    Assertions.assertEquals(List.of("built-in", "other"), List.copyOf(this.registry.providerIds()));
  }

  @Test
  @DisplayName("A marker without a running provider counts nothing")
  void markerWithoutARunningProviderCountsNothing() {
    RecordingStatus status = this.registry.marker("before the click").join();

    Assertions.assertEquals(RecordingState.IDLE, status.state());
    Assertions.assertEquals(0, status.markers());
  }

  @Test
  @DisplayName("A marker of a running provider raises the counter")
  void markerOfARunningProviderRaisesTheCounter() {
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.marker("first").join();

    Assertions.assertEquals(2, this.registry.marker("second").join().markers());
  }

  @Test
  @DisplayName("Stopping twice answers idle instead of failing")
  void stoppingTwiceAnswersIdle() {
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals(RecordingState.IDLE, this.registry.stop().join().state());
    Assertions.assertEquals(RecordingState.IDLE, this.registry.stop().join().state());
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A closed owning session stops the recording it started")
  void closedOwningSessionStopsTheRecording() {
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.sessionClosed(DESCRIPTOR.sessionId());

    Assertions.assertFalse(this.registry.isRecording());
    Assertions.assertEquals(RecordingState.IDLE, this.builtIn.status().state());
  }

  @Test
  @DisplayName("A closed session of another driver keeps the recording running")
  void closedSessionOfAnotherDriverKeepsTheRecordingRunning() {
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.sessionClosed("s2");

    Assertions.assertTrue(this.registry.isRecording());
    Assertions.assertEquals(RecordingState.ACTIVE, this.builtIn.status().state());
  }

  @Test
  @DisplayName("A provider that throws is removed instead of failing the run")
  void aProviderThatThrowsIsRemoved() {
    FakeRecordingProvider failing = new FakeRecordingProvider("failing");
    failing.failOnMarker = true;
    this.registry.register(failing);
    this.registry.start("failing", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    RecordingStatus status = this.registry.marker("boom").join();

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertFalse(this.registry.knows("failing"));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A provider without an id is ignored")
  void providerWithoutAnIdIsIgnored() {
    this.registry.register(new FakeRecordingProvider(" "));

    Assertions.assertEquals(List.of("built-in"), List.copyOf(this.registry.providerIds()));
  }

  @Test
  @DisplayName("A provider answering null is reported as idle")
  void providerAnsweringNullIsReportedAsIdle() {
    FakeRecordingProvider silent = new FakeRecordingProvider("silent");
    silent.answerNull = true;
    this.registry.register(silent);

    Assertions.assertEquals(
        RecordingState.IDLE,
        this.registry.start("silent", DESCRIPTOR, RecordingPreset.UNCHANGED).join().state());
  }

  @Test
  @DisplayName("Every installed provider reports its own status")
  void everyInstalledProviderReportsItsOwnStatus() {
    this.registry.register(new FakeRecordingProvider("other"));

    Assertions.assertEquals(
        List.of("built-in", "other"),
        this.registry.statuses().stream().map(RecordingStatus::provider).toList());
  }

  @Test
  @DisplayName("A selected provider records without a name")
  void selectedProviderRecordsWithoutAName() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);

    Assertions.assertEquals(RecordingState.IDLE, this.registry.select("other").state());
    Assertions.assertEquals("other", this.registry.selectedProviderId());
    Assertions.assertEquals(
        "other",
        this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join().provider());
  }

  @Test
  @DisplayName("Selecting an unknown provider changes nothing")
  void selectingAnUnknownProviderChangesNothing() {
    RecordingStatus status = this.registry.select("missing");

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertNull(this.registry.selectedProviderId());
  }

  @Test
  @DisplayName("A removed provider loses the selection")
  void removedProviderLosesTheSelection() {
    FakeRecordingProvider failing = new FakeRecordingProvider("failing");
    failing.failOnMarker = true;
    this.registry.register(failing);
    this.registry.select("failing");
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.marker("boom").join();

    Assertions.assertNull(this.registry.selectedProviderId());
    Assertions.assertEquals("built-in", this.registry.status().provider());
  }

  @Test
  @DisplayName("Closing the registry closes every provider")
  void closingTheRegistryClosesEveryProvider() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.close();

    Assertions.assertTrue(((FakeRecordingProvider) this.builtIn).closed);
    Assertions.assertTrue(other.closed);
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A provider failing to close does not stop the others")
  void providerFailingToCloseDoesNotStopTheOthers() {
    FakeRecordingProvider failing = new FakeRecordingProvider("failing");
    failing.failOnClose = true;
    this.registry.register(failing);
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);
    this.registry.close();

    Assertions.assertTrue(other.closed);
  }

  @Test
  @DisplayName("A second provider with a taken id is ignored instead of replacing the first")
  void secondProviderWithATakenIdIsIgnored() {
    FakeRecordingProvider first = new FakeRecordingProvider("other");
    this.registry.register(first);
    this.registry.register(new FakeRecordingProvider("other"));
    this.registry.start("other", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals(RecordingState.ACTIVE, first.status().state());
  }

  @Test
  @DisplayName("A provider failing its answer later stays installed and answers unavailable")
  void providerFailingItsAnswerLaterStaysInstalled() {
    FakeRecordingProvider failing = new FakeRecordingProvider("failing");
    failing.failAnswerLater = true;
    this.registry.register(failing);

    RecordingStatus status =
        this.registry.start("failing", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertEquals("The recorder refused.", status.detail());
    Assertions.assertTrue(this.registry.knows("failing"));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A provider that has not answered yet does not block the caller")
  void pendingAnswerDoesNotBlockTheCaller() {
    FakeRecordingProvider pending = new FakeRecordingProvider("pending");
    pending.answer = new CompletableFuture<>();
    this.registry.register(pending);

    CompletableFuture<RecordingStatus> started =
        this.registry.start("pending", DESCRIPTOR, RecordingPreset.UNCHANGED);

    Assertions.assertFalse(started.isDone());
    pending.answer.complete(RecordingStatus.idle("pending"));
    Assertions.assertEquals(RecordingState.IDLE, started.join().state());
  }

  @Test
  @DisplayName("A change of the recording state is announced once")
  void stateChangeIsAnnouncedOnce() {
    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.marker("first").join();
    this.registry.stop().join();
    this.registry.stop().join();

    Assertions.assertEquals(
        List.of(RecordingState.ACTIVE, RecordingState.IDLE),
        this.announced.stream().map(RecordingStatus::state).toList());
  }

  @Test
  @DisplayName("A provider that stops on its own frees the recording and is announced")
  void unrequestedStopFreesTheRecording() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);
    this.registry.start("other", DESCRIPTOR, RecordingPreset.UNCHANGED).join();

    other.recording = false;
    other.statusListener.accept(RecordingStatus.unavailable("other", "The recorder closed."));

    Assertions.assertFalse(this.registry.isRecording());
    Assertions.assertEquals(RecordingState.UNAVAILABLE, this.announced.get(1).state());
  }

  @Test
  @DisplayName("Every way a recording ends is announced once")
  void everyEndOfARecordingIsAnnouncedOnce() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    this.registry.register(other);

    this.registry.start(null, DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    this.registry.stop().join();
    this.registry.stop().join();
    this.registry.start("other", DESCRIPTOR, RecordingPreset.UNCHANGED).join();
    other.statusListener.accept(RecordingStatus.unavailable("other", "The recorder closed."));

    Assertions.assertEquals(2, this.endedRecordings.get());
  }

  @Test
  @DisplayName("A provider recording the game window is told apart from a frames-only one")
  void providerRecordingTheGameWindowIsToldApart() {
    FakeRecordingProvider other = new FakeRecordingProvider("other");
    other.recordsGameWindow = true;
    this.registry.register(other);

    Assertions.assertFalse(this.registry.recordsGameWindow(null));
    Assertions.assertTrue(this.registry.recordsGameWindow("other"));
    Assertions.assertFalse(this.registry.recordsGameWindow("missing"));
  }
}
