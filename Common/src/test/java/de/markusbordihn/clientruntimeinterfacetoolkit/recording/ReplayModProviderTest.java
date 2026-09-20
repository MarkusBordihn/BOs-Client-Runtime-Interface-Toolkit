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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.replaymod.ReplayModRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReplayModProviderTest {

  private static final RunDescriptor DESCRIPTOR =
      new RunDescriptor("101112-abcd", "hotbar", List.of(), "s1", Instant.EPOCH);

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();

  @Test
  @DisplayName("A missing ReplayMod is listed as unavailable instead of failing")
  void missingReplayModIsListedAsUnavailable() {
    ReplayModProvider provider = new ReplayModProvider(Optional.empty(), this.clientTaskExecutor);

    RecordingStatus status = provider.start(DESCRIPTOR);

    Assertions.assertEquals(ReplayModProvider.PROVIDER_ID, status.provider());
    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertNotNull(status.detail());
  }

  @Test
  @DisplayName("A ReplayMod that is not recording reports its own detail")
  void replayModThatIsNotRecordingReportsItsOwnDetail() {
    FakeRecorder recorder = new FakeRecorder();
    recorder.detail = "The ReplayMod recording API failed: boom";
    ReplayModProvider provider =
        new ReplayModProvider(Optional.of(recorder), this.clientTaskExecutor);

    RecordingStatus status = provider.status();

    Assertions.assertEquals(RecordingState.UNAVAILABLE, status.state());
    Assertions.assertEquals(recorder.detail, status.detail());
  }

  @Test
  @DisplayName("Starting marks the run and every marker reaches ReplayMod on the client tick")
  void startingMarksTheRunAndEveryMarkerReachesReplayMod() {
    FakeRecorder recorder = new FakeRecorder();
    recorder.recording = true;
    ReplayModProvider provider =
        new ReplayModProvider(Optional.of(recorder), this.clientTaskExecutor);

    provider.start(DESCRIPTOR);
    RecordingStatus status = provider.marker("before the click");

    Assertions.assertEquals(RecordingState.ACTIVE, status.state());
    Assertions.assertEquals(1, status.markers());
    Assertions.assertEquals(DESCRIPTOR.runId(), status.detail());
    Assertions.assertEquals(List.of(), recorder.labels);

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(List.of(DESCRIPTOR.runId(), "before the click"), recorder.labels);
  }

  @Test
  @DisplayName("A marker without a started run reaches nothing")
  void markerWithoutAStartedRunReachesNothing() {
    FakeRecorder recorder = new FakeRecorder();
    recorder.recording = true;
    ReplayModProvider provider =
        new ReplayModProvider(Optional.of(recorder), this.clientTaskExecutor);

    Assertions.assertEquals(RecordingState.IDLE, provider.marker("first").state());

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(List.of(), recorder.labels);
  }

  @Test
  @DisplayName("A ReplayMod that stops recording mid-run turns unavailable without throwing")
  void replayModStoppingMidRunTurnsUnavailable() {
    FakeRecorder recorder = new FakeRecorder();
    recorder.recording = true;
    ReplayModProvider provider =
        new ReplayModProvider(Optional.of(recorder), this.clientTaskExecutor);
    provider.start(DESCRIPTOR);
    recorder.recording = false;

    Assertions.assertEquals(RecordingState.UNAVAILABLE, provider.marker("second").state());
    Assertions.assertEquals(RecordingState.UNAVAILABLE, provider.stop().state());
  }

  private static final class FakeRecorder implements ReplayModRecorder {

    private final List<String> labels = new ArrayList<>();

    private boolean recording;
    private String detail;

    @Override
    public boolean isRecording() {
      return this.recording;
    }

    @Override
    public boolean addMarker(String label) {
      this.labels.add(label);

      return true;
    }

    @Override
    public String detail() {
      return this.detail;
    }
  }
}
