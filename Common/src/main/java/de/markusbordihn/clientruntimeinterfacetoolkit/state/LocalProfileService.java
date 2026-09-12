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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public final class LocalProfileService {

  private final ExecutorService decoderExecutor =
      Executors.newSingleThreadExecutor(LocalProfileService::createWorker);

  private volatile ProfileSource currentSource;
  private volatile ProfileSnapshot snapshot;

  private static Thread createWorker(Runnable task) {
    Thread worker = new Thread(task, Constants.MOD_ID + "-profile-textures");
    worker.setDaemon(true);
    return worker;
  }

  public void update(ProfileSource source) {
    if (source == null) {
      this.currentSource = null;
      this.snapshot = null;
      return;
    }

    if (source.equals(this.currentSource)) {
      return;
    }

    this.currentSource = source;
    if (source.texturesProperty() == null || source.texturesProperty().isEmpty()) {
      this.snapshot = ProfileSnapshot.withoutTextures(source.name(), source.uuid());
      return;
    }

    this.snapshot = ProfileSnapshot.pending(source.name(), source.uuid());
    try {
      this.decoderExecutor.execute(() -> this.decode(source));
    } catch (RejectedExecutionException e) {
      this.snapshot = ProfileSnapshot.withoutTextures(source.name(), source.uuid());
    }
  }

  public ProfileSnapshot latest() {
    return this.snapshot;
  }

  public void stop() {
    this.decoderExecutor.shutdownNow();
    try {
      this.decoderExecutor.awaitTermination(1, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    this.currentSource = null;
    this.snapshot = null;
  }

  private void decode(ProfileSource source) {
    ProfileSnapshot decoded = ProfileTextureDecoder.decode(source);
    if (source.equals(this.currentSource)) {
      this.snapshot = decoded;
    }
  }
}
