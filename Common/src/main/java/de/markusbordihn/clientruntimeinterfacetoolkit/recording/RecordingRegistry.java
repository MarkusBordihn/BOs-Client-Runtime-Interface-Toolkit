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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RecordingRegistry {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<String, RecordingProvider> providers = new ConcurrentSkipListMap<>();
  private final String builtInProviderId;

  private volatile RecordingProvider activeProvider;

  public RecordingRegistry(RecordingProvider builtInProvider) {
    this.builtInProviderId = builtInProvider.id();
    this.providers.put(this.builtInProviderId, builtInProvider);
    for (RecordingProvider provider : ServiceLoader.load(RecordingProvider.class)) {
      this.register(provider);
    }
  }

  public void register(RecordingProvider provider) {
    String providerId = provider.id();
    if (providerId == null || providerId.isBlank()) {
      log.warn("Ignored a recording provider of {} without an id.", provider.getClass().getName());
      return;
    }

    if (this.providers.put(providerId, provider) != null) {
      log.warn("Recording provider {} replaced {}.", provider.getClass().getName(), providerId);
    }
  }

  public Collection<String> providerIds() {
    return List.copyOf(this.providers.keySet());
  }

  public boolean knows(String providerId) {
    return this.providers.containsKey(providerId);
  }

  public String builtInProviderId() {
    return this.builtInProviderId;
  }

  public boolean isRecording() {
    return this.activeProvider != null;
  }

  public RecordingStatus status() {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      provider = this.providers.get(this.builtInProviderId);
    }
    if (provider == null) {
      return RecordingStatus.unavailable(this.builtInProviderId, "No provider is installed.");
    }

    return this.call(provider, RecordingProvider::status);
  }

  public List<RecordingStatus> statuses() {
    return this.providers.values().stream()
        .map(provider -> this.call(provider, RecordingProvider::status))
        .toList();
  }

  public RecordingStatus start(String providerId, RunDescriptor descriptor) {
    String requestedId = providerId == null ? this.builtInProviderId : providerId;
    RecordingProvider provider = this.providers.get(requestedId);
    if (provider == null) {
      return RecordingStatus.unavailable(requestedId, "The provider is not installed.");
    }

    RecordingProvider running = this.activeProvider;
    if (running != null && running != provider) {
      this.call(running, RecordingProvider::stop);
    }
    this.activeProvider = provider;

    return this.call(provider, startingProvider -> startingProvider.start(descriptor));
  }

  public RecordingStatus marker(String label) {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      return RecordingStatus.idle(this.builtInProviderId);
    }

    return this.call(provider, markingProvider -> markingProvider.marker(label));
  }

  public RecordingStatus stop() {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      return RecordingStatus.idle(this.builtInProviderId);
    }
    this.activeProvider = null;

    return this.call(provider, RecordingProvider::stop);
  }

  private RecordingStatus call(
      RecordingProvider provider, Function<RecordingProvider, RecordingStatus> call) {
    try {
      RecordingStatus status = call.apply(provider);

      return status == null ? RecordingStatus.idle(provider.id()) : status;
    } catch (RuntimeException e) {
      log.error("Recording provider {} failed and was removed.", provider.id(), e);
      this.providers.remove(provider.id(), provider);
      if (this.activeProvider == provider) {
        this.activeProvider = null;
      }

      return RecordingStatus.unavailable(provider.id(), e.getMessage());
    }
  }
}
