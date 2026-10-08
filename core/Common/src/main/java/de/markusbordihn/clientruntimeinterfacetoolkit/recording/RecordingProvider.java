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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public interface RecordingProvider {

  String id();

  RecordingStatus status();

  CompletableFuture<RecordingStatus> start(RunDescriptor descriptor);

  default CompletableFuture<RecordingStatus> start(
      RunDescriptor descriptor, RecordingPreset preset) {
    return this.start(descriptor);
  }

  default boolean recordsGameWindow() {
    return false;
  }

  CompletableFuture<RecordingStatus> marker(String label);

  CompletableFuture<RecordingStatus> stop();

  /**
   * Called once on registration. The toolkit already reports the answers to its own calls; report
   * here what happens without a call, such as a recorder that stopped or lost its connection.
   */
  default void setStatusListener(Consumer<RecordingStatus> statusListener) {}

  default void close() {}
}
