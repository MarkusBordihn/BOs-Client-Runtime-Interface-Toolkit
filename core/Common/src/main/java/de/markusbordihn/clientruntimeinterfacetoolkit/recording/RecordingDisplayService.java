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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplay;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RecordingDisplayService {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final String TASK_NAME = "recording.display";

  private final ClientTaskExecutor clientTaskExecutor;
  private final RecordingDisplayController recordingDisplayController;
  private final RecordingDisplayMode monitorFillingMode;

  public RecordingDisplayService(
      ClientTaskExecutor clientTaskExecutor,
      RecordingDisplayController recordingDisplayController,
      RecordingDisplayMode monitorFillingMode) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.recordingDisplayController = recordingDisplayController;
    this.monitorFillingMode = Objects.requireNonNull(monitorFillingMode, "monitorFillingMode");
  }

  public CompletableFuture<RecordingDisplay> takeOver(
      RecordingPreset preset, boolean recordsGameWindow) {
    if (!preset.changesDisplay() && !recordsGameWindow) {
      return CompletableFuture.completedFuture(RecordingDisplay.UNCHANGED);
    }

    if (this.recordingDisplayController == null) {
      if (!preset.changesDisplay()) {
        return CompletableFuture.completedFuture(RecordingDisplay.UNCHANGED);
      }

      return CompletableFuture.failedFuture(
          new RecordingDisplayRefusedException(
              "No display controller is installed, so preset "
                  + preset.wireName()
                  + " cannot resize the game window."));
    }

    return this.clientTaskExecutor.submit(
        ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.takeOverOnClientThread(preset));
  }

  private RecordingDisplay takeOverOnClientThread(RecordingPreset preset) {
    if (this.recordingDisplayController.isGameWindowMinimized()) {
      throw new GameWindowMinimizedException();
    }

    if (!preset.changesDisplay()) {
      return RecordingDisplay.UNCHANGED;
    }

    return new RecordingDisplay(
        preset, this.recordingDisplayController.takeOver(preset, this.monitorFillingMode));
  }

  public void release() {
    if (this.recordingDisplayController == null) {
      return;
    }

    this.clientTaskExecutor
        .submit(
            ThreadAffinity.CLIENT_TICK,
            TASK_NAME,
            () -> {
              this.recordingDisplayController.release();
              return null;
            })
        .exceptionally(
            throwable -> {
              log.warn("Unable to restore the game window after the recording.", throwable);
              return null;
            });
  }
}
