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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RecordingRegistry {

  static final long ANSWER_TIMEOUT_SECONDS = 10;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<String, RecordingProvider> providers = new ConcurrentSkipListMap<>();
  private final Map<String, RecordingState> announcedStates = new ConcurrentHashMap<>();
  private final String builtInProviderId;
  private final Consumer<RecordingStatus> stateChanged;
  private final Runnable recordingEnded;

  private volatile RecordingProvider activeProvider;
  private volatile String selectedProviderId;
  private volatile String ownerSessionId;

  public RecordingRegistry(RecordingProvider builtInProvider) {
    this(builtInProvider, status -> {});
  }

  public RecordingRegistry(
      RecordingProvider builtInProvider, Consumer<RecordingStatus> stateChanged) {
    this(builtInProvider, stateChanged, () -> {});
  }

  public RecordingRegistry(
      RecordingProvider builtInProvider,
      Consumer<RecordingStatus> stateChanged,
      Runnable recordingEnded) {
    this.builtInProviderId = builtInProvider.id();
    this.stateChanged = Objects.requireNonNull(stateChanged, "stateChanged");
    this.recordingEnded = Objects.requireNonNull(recordingEnded, "recordingEnded");
    this.providers.put(this.builtInProviderId, builtInProvider);
    this.listenTo(builtInProvider);
  }

  public void register(RecordingProvider provider) {
    String providerId = provider.id();
    if (providerId == null || providerId.isBlank()) {
      log.warn("Ignored a recording provider of {} without an id.", provider.getClass().getName());
      return;
    }

    if (this.providers.putIfAbsent(providerId, provider) != null) {
      log.warn(
          "Ignored recording provider {} of {}, the id is already taken.",
          providerId,
          provider.getClass().getName());
      return;
    }

    this.listenTo(provider);
  }

  private void listenTo(RecordingProvider provider) {
    try {
      provider.setStatusListener(status -> this.reported(provider, status));
    } catch (RuntimeException e) {
      log.warn("Recording provider {} refused its status listener.", provider.id(), e);
    }
  }

  private void reported(RecordingProvider provider, RecordingStatus status) {
    if (status == null || this.providers.get(provider.id()) != provider) {
      return;
    }

    if (status.state() != RecordingState.ACTIVE && this.activeProvider == provider) {
      log.warn(
          "Recording provider {} stopped without a request: {}", provider.id(), status.detail());
      this.endRecordingOf(provider);
    }
    this.announce(provider, status);
  }

  private RecordingStatus announce(RecordingProvider provider, RecordingStatus status) {
    if (this.announcedStates.put(provider.id(), status.state()) == status.state()) {
      return status;
    }

    try {
      this.stateChanged.accept(status);
    } catch (RuntimeException e) {
      log.warn("Could not announce the state of recording provider {}.", provider.id(), e);
    }
    return status;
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

  public String selectedProviderId() {
    return this.selectedProviderId;
  }

  public RecordingStatus select(String providerId) {
    RecordingProvider provider = this.providers.get(providerId);
    if (provider == null) {
      return RecordingStatus.unavailable(providerId, "The provider is not installed.");
    }

    this.selectedProviderId = providerId;

    return this.statusOf(provider);
  }

  public boolean isRecording() {
    return this.activeProvider != null;
  }

  public RecordingStatus status() {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      provider = this.providers.get(this.preferredProviderId());
    }
    if (provider == null) {
      return RecordingStatus.unavailable(this.preferredProviderId(), "No provider is installed.");
    }

    return this.statusOf(provider);
  }

  public List<RecordingStatus> statuses() {
    return this.providers.values().stream().map(this::statusOf).toList();
  }

  public boolean recordsGameWindow(String providerId) {
    RecordingProvider provider = this.providers.get(this.requestedProviderId(providerId));

    return provider != null && provider.recordsGameWindow();
  }

  public CompletableFuture<RecordingStatus> start(
      String providerId, RunDescriptor descriptor, RecordingPreset preset) {
    String requestedId = this.requestedProviderId(providerId);
    RecordingProvider provider = this.providers.get(requestedId);
    if (provider == null) {
      return CompletableFuture.completedFuture(
          RecordingStatus.unavailable(requestedId, "The provider is not installed."));
    }

    CompletableFuture<RecordingStatus> previousStopped = CompletableFuture.completedFuture(null);
    RecordingProvider running = this.activeProvider;
    if (running != null && running != provider) {
      previousStopped = this.call(running, RecordingProvider::stop);
    }
    this.activeProvider = provider;
    this.ownerSessionId = descriptor.sessionId();

    return previousStopped.thenCompose(
        stoppedStatus ->
            this.call(provider, startingProvider -> startingProvider.start(descriptor, preset)));
  }

  public CompletableFuture<RecordingStatus> marker(String label) {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      return CompletableFuture.completedFuture(RecordingStatus.idle(this.preferredProviderId()));
    }

    return this.call(provider, markingProvider -> markingProvider.marker(label));
  }

  public CompletableFuture<RecordingStatus> stop() {
    RecordingProvider provider = this.activeProvider;
    if (provider == null) {
      return CompletableFuture.completedFuture(RecordingStatus.idle(this.preferredProviderId()));
    }

    this.activeProvider = null;
    this.ownerSessionId = null;

    return this.call(provider, RecordingProvider::stop)
        .whenComplete((status, throwable) -> this.announceRecordingEnded());
  }

  public void sessionClosed(String sessionId) {
    if (this.activeProvider == null || !sessionId.equals(this.ownerSessionId)) {
      return;
    }

    log.info(
        "Recording of provider {} stops because the session that started it closed.",
        this.activeProvider.id());
    this.stop();
  }

  public void close() {
    RecordingProvider recordingProvider = this.activeProvider;
    if (recordingProvider != null) {
      this.endRecordingOf(recordingProvider);
    }
    for (RecordingProvider provider : this.providers.values()) {
      try {
        provider.close();
      } catch (RuntimeException e) {
        log.warn("Recording provider {} failed while closing.", provider.id(), e);
      }
    }
  }

  private String requestedProviderId(String providerId) {
    return providerId == null ? this.preferredProviderId() : providerId;
  }

  private String preferredProviderId() {
    String selected = this.selectedProviderId;

    return selected == null ? this.builtInProviderId : selected;
  }

  private RecordingStatus statusOf(RecordingProvider provider) {
    try {
      RecordingStatus status = provider.status();

      return status == null ? RecordingStatus.idle(provider.id()) : status;
    } catch (RuntimeException e) {
      return this.remove(provider, e);
    }
  }

  private CompletableFuture<RecordingStatus> call(
      RecordingProvider provider,
      Function<RecordingProvider, CompletableFuture<RecordingStatus>> call) {
    CompletableFuture<RecordingStatus> answer;
    try {
      answer = call.apply(provider);
    } catch (RuntimeException e) {
      return CompletableFuture.completedFuture(this.announce(provider, this.remove(provider, e)));
    }

    if (answer == null) {
      return CompletableFuture.completedFuture(
          this.announce(provider, RecordingStatus.idle(provider.id())));
    }

    return answer
        .copy()
        .orTimeout(ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .handle(
            (status, throwable) -> {
              if (throwable != null) {
                return this.failed(provider, throwable);
              }

              return status == null ? RecordingStatus.idle(provider.id()) : status;
            })
        .thenApply(status -> this.announce(provider, status));
  }

  private RecordingStatus failed(RecordingProvider provider, Throwable throwable) {
    Throwable cause = throwable;
    if (cause instanceof CompletionException && cause.getCause() != null) {
      cause = cause.getCause();
    }
    log.warn("Recording provider {} did not complete its call.", provider.id(), cause);
    this.endRecordingOf(provider);
    if (cause instanceof TimeoutException) {
      return RecordingStatus.unavailable(
          provider.id(),
          "The provider did not answer within " + ANSWER_TIMEOUT_SECONDS + " seconds.");
    }

    return RecordingStatus.unavailable(provider.id(), cause.getMessage());
  }

  private RecordingStatus remove(RecordingProvider provider, RuntimeException e) {
    log.error("Recording provider {} failed and was removed.", provider.id(), e);
    this.providers.remove(provider.id(), provider);
    this.endRecordingOf(provider);
    if (provider.id().equals(this.selectedProviderId)) {
      this.selectedProviderId = null;
    }

    return RecordingStatus.unavailable(provider.id(), e.getMessage());
  }

  private void endRecordingOf(RecordingProvider provider) {
    if (this.activeProvider != provider) {
      return;
    }

    this.activeProvider = null;
    this.ownerSessionId = null;
    this.announceRecordingEnded();
  }

  private void announceRecordingEnded() {
    try {
      this.recordingEnded.run();
    } catch (RuntimeException e) {
      log.warn("Could not announce the end of a recording.", e);
    }
  }
}
