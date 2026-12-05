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

package de.markusbordihn.clientruntimeinterfacetoolkit.extension;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ExtensionEventDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ExtensionHost implements RunLifecycleListener {

  public static final int MAX_EVENT_DATA_LENGTH = 4096;
  public static final int MAX_QUEUED_EVENTS = 64;

  static final String OBS_WEBSOCKET_URL = "obs_websocket_url";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Pattern COMMAND_PREFIX = Pattern.compile("[a-z][a-z0-9_]{0,31}");
  private static final String ADDON_NAME = "Client Runtime Interface Toolkit Add-on";

  private final List<ToolkitExtension> extensions;
  private final boolean controlEnabled;
  private final Map<ToolkitExtension, ExtensionContext> contexts = new IdentityHashMap<>();
  private final List<Contribution<RunLifecycleListener>> runLifecycleListeners;
  private final List<Contribution<ToolkitLifecycleListener>> toolkitLifecycleListeners;
  private final List<Contribution<ClientTickHook>> clientTickHooks;
  private final List<Contribution<RenderFrameHook>> renderFrameHooks;
  private final Map<String, String> eventOwners;
  private final BlockingQueue<QueuedEvent> queuedEvents =
      new ArrayBlockingQueue<>(MAX_QUEUED_EVENTS);

  private volatile CommandDispatcher commandDispatcher;
  private volatile BiPredicate<RunDescriptor, RunNote> runNoteSink = (run, note) -> false;
  private volatile BooleanSupplier listening = () -> false;

  public ExtensionHost(
      List<ToolkitExtension> extensions,
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      Path configDirectory) {
    this.extensions = List.copyOf(extensions);
    this.controlEnabled = config.controlAccess() != ControlAccess.NONE;
    Map<String, String> eventPrefixes = new HashMap<>();
    Map<String, String> eventOwners = new LinkedHashMap<>();
    for (ToolkitExtension extension : this.extensions) {
      declareEvents(extension, eventPrefixes, eventOwners);
    }
    this.eventOwners = Collections.unmodifiableMap(eventOwners);
    for (ToolkitExtension extension : this.extensions) {
      String modId = extension.modId();
      String eventPrefix = eventPrefixes.get(modId);
      this.contexts.put(
          extension,
          new ExtensionContext(
              config,
              clientTaskExecutor,
              configDirectory,
              this::runCommand,
              (run, name, data) -> this.addRunNote(modId, run, name, data),
              (localName, data) ->
                  eventPrefix != null
                      && this.publishEvent(modId, eventPrefix + "." + localName, data)));
    }
    this.runLifecycleListeners =
        this.contributions(
            "a run lifecycle listener",
            ToolkitExtension::runLifecycleListener,
            RunLifecycleListener.NONE);
    this.toolkitLifecycleListeners =
        this.contributions(
            "a toolkit lifecycle listener",
            ToolkitExtension::toolkitLifecycleListener,
            ToolkitLifecycleListener.NONE);
    this.clientTickHooks =
        new CopyOnWriteArrayList<>(
            this.contributions(
                "a client tick hook", ToolkitExtension::clientTickHook, ClientTickHook.NONE));
    this.renderFrameHooks =
        new CopyOnWriteArrayList<>(
            this.contributions(
                "a render frame hook", ToolkitExtension::renderFrameHook, RenderFrameHook.NONE));
  }

  private static <T> T contribution(String modId, String what, Supplier<T> supplier, T fallback) {
    try {
      return Objects.requireNonNullElse(supplier.get(), fallback);
    } catch (RuntimeException e) {
      log.warn("Extension {} failed to contribute {}.", modId, what, e);
      return fallback;
    }
  }

  private static String namespaceOf(String command) {
    int separator = command.indexOf('.');
    return separator < 0 ? command : command.substring(0, separator);
  }

  private static void declareEvents(
      ToolkitExtension extension,
      Map<String, String> eventPrefixes,
      Map<String, String> eventOwners) {
    String modId = extension.modId();
    Set<String> localNames =
        contribution(modId, "events", () -> Set.copyOf(extension.events()), Set.of());
    if (localNames.isEmpty()) {
      return;
    }

    String prefix = contribution(modId, "a command prefix", extension::commandPrefix, "");
    if (!COMMAND_PREFIX.matcher(prefix).matches()
        || ExtensionEventName.isCoreNamespace(prefix)
        || eventPrefixes.containsValue(prefix)) {
      log.warn("Ignored the events of {}, the prefix '{}' is invalid or taken.", modId, prefix);
      return;
    }

    eventPrefixes.put(modId, prefix);
    for (String localName : localNames.stream().sorted().toList()) {
      String name = prefix + "." + localName;
      if (ExtensionEventName.isLocalName(localName) && ExtensionEventName.isWellFormed(name)) {
        eventOwners.put(name, modId);
      } else {
        log.warn(
            "Ignored event {} of {}, it must be lower case and at most {} characters long.",
            name,
            modId,
            ExtensionEventName.MAX_LENGTH);
      }
    }
  }

  private static <T> void notifyListeners(
      List<Contribution<T>> listeners, String event, Consumer<T> notification) {
    for (Contribution<T> listener : listeners) {
      try {
        notification.accept(listener.value());
      } catch (RuntimeException e) {
        log.warn("Listener of {} failed on {}.", listener.modId(), event, e);
      }
    }
  }

  private <T> List<Contribution<T>> contributions(
      String what, BiFunction<ToolkitExtension, ExtensionContext, T> contributor, T none) {
    List<Contribution<T>> collected = new ArrayList<>();
    for (ToolkitExtension extension : this.extensions) {
      String modId = extension.modId();
      T value =
          contribution(
              modId, what, () -> contributor.apply(extension, this.contextOf(extension)), none);
      if (value != none) {
        collected.add(new Contribution<>(modId, value));
      }
    }

    return List.copyOf(collected);
  }

  private ExtensionContext contextOf(ToolkitExtension extension) {
    return this.contexts.get(extension);
  }

  public void connect(
      CommandDispatcher commandDispatcher, BiPredicate<RunDescriptor, RunNote> runNoteSink) {
    this.commandDispatcher = Objects.requireNonNull(commandDispatcher, "commandDispatcher");
    this.runNoteSink = Objects.requireNonNull(runNoteSink, "runNoteSink");
  }

  private CommandResult runCommand(CommandContext context, String command, JsonObject params) {
    CommandDispatcher dispatcher = this.commandDispatcher;
    if (dispatcher == null) {
      return CommandResult.failed(ApiError.internal());
    }

    return dispatcher.dispatch(
        context,
        new RequestMessage(
            context.requestId(), command, params == null ? new JsonObject() : params));
  }

  public void connectEvents(BooleanSupplier listening) {
    this.listening = Objects.requireNonNull(listening, "listening");
  }

  public boolean isDeclaredEvent(String name) {
    return this.eventOwners.containsKey(name);
  }

  public List<ExtensionEventDescriptor> declaredEvents() {
    return this.eventOwners.entrySet().stream()
        .map(
            declared ->
                new ExtensionEventDescriptor(
                    declared.getKey(), Contributor.extension(declared.getValue())))
        .toList();
  }

  private boolean publishEvent(String modId, String name, JsonObject data) {
    if (!modId.equals(this.eventOwners.get(name))
        || data == null
        || data.toString().length() > MAX_EVENT_DATA_LENGTH
        || !this.listening.getAsBoolean()) {
      return false;
    }

    return this.queuedEvents.offer(new QueuedEvent(name, data.deepCopy()));
  }

  public List<ToolkitEvent> drainEvents(long sequence, Long gameTick) {
    if (this.queuedEvents.isEmpty()) {
      return List.of();
    }

    List<QueuedEvent> drained = new ArrayList<>();
    this.queuedEvents.drainTo(drained);
    return drained.stream()
        .map(
            queued ->
                new ToolkitEvent(
                    EventName.EXTENSION_EVENT, queued.name(), sequence, gameTick, queued.data(), false))
        .toList();
  }

  private boolean addRunNote(String modId, RunDescriptor run, String name, JsonObject data) {
    if (run == null || name == null || name.isBlank() || data == null) {
      return false;
    }

    return this.runNoteSink.test(
        run, new RunNote(Instant.now(), Contributor.extension(modId), name, data.deepCopy()));
  }

  public void installRecordingProviders(RecordingRegistry recordingRegistry) {
    for (ToolkitExtension extension : this.extensions) {
      List<RecordingProvider> providers =
          contribution(
              extension.modId(),
              "recording providers",
              () -> List.copyOf(extension.recordingProviders(this.contextOf(extension))),
              List.of());
      providers.forEach(recordingRegistry::register);
    }
  }

  public void installCommands(
      CommandDispatcher commandDispatcher, CapabilityRegistry capabilityRegistry) {
    if (!this.controlEnabled) {
      if (!this.extensions.isEmpty()) {
        log.info(
            "{}=none leaves out every extension command, they may drive the client.",
            ConfigKey.CONTROL_ACCESS);
      }
      return;
    }

    Set<String> reservedPrefixes = new HashSet<>();
    for (String command : commandDispatcher.commands()) {
      reservedPrefixes.add(namespaceOf(command));
    }
    for (ToolkitExtension extension : this.extensions) {
      String modId = extension.modId();
      this.installCapabilities(capabilityRegistry, extension, modId);
      List<ExtensionCommand> commands =
          contribution(
              modId,
              "commands",
              () -> List.copyOf(extension.commands(this.contextOf(extension))),
              List.of());
      if (commands.isEmpty()) {
        continue;
      }

      String prefix = contribution(modId, "a command prefix", extension::commandPrefix, "");
      if (!COMMAND_PREFIX.matcher(prefix).matches() || !reservedPrefixes.add(prefix)) {
        log.warn("Ignored the commands of {}, the prefix '{}' is invalid or taken.", modId, prefix);
        continue;
      }

      for (ExtensionCommand command : commands) {
        this.installCommand(commandDispatcher, modId, prefix, command);
      }
    }
  }

  private void installCapabilities(
      CapabilityRegistry capabilityRegistry, ToolkitExtension extension, String modId) {
    List<Capability> capabilities =
        contribution(
            modId,
            "capabilities",
            () -> List.copyOf(extension.capabilities(this.contextOf(extension))),
            List.of());
    for (Capability capability : capabilities) {
      try {
        capabilityRegistry.register(capability, Contributor.extension(modId));
      } catch (IllegalStateException e) {
        log.warn("Ignored capability {} of {}, the id is taken.", capability.id(), modId);
      }
    }
  }

  private void installCommand(
      CommandDispatcher commandDispatcher, String modId, String prefix, ExtensionCommand command) {
    String commandId = command.contract().command();
    if (commandId == null
        || !commandId.startsWith(prefix + ".")
        || commandId.length() == prefix.length() + 1) {
      log.warn("Ignored command {} of {}, it must start with '{}.'.", commandId, modId, prefix);
      return;
    }

    if (command.handler().allowsUnauthenticatedSession()) {
      log.warn("Ignored command {} of {}, it must require authentication.", commandId, modId);
      return;
    }

    try {
      commandDispatcher.register(
          command.contract(), command.handler(), Contributor.extension(modId));
    } catch (IllegalStateException e) {
      log.warn("Ignored command {} of {}, the id is taken.", commandId, modId);
    }
  }

  public void warnAboutUnclaimedSettings(ToolkitConfig config) {
    if (this.isUnclaimed(config, OBS_WEBSOCKET_URL)) {
      log.warn("The setting {} has no effect without the {}.", OBS_WEBSOCKET_URL, ADDON_NAME);
    }
  }

  boolean isUnclaimed(ToolkitConfig config, String key) {
    if (config.property(key).isBlank()) {
      return false;
    }

    for (ToolkitExtension extension : this.extensions) {
      Set<String> claimedKeys =
          contribution(
              extension.modId(),
              "claimed settings",
              () -> Set.copyOf(extension.claimedConfigKeys()),
              Set.of());
      if (claimedKeys.contains(key)) {
        return false;
      }
    }
    return true;
  }

  public void runClientTickHooks() {
    for (Contribution<ClientTickHook> clientTickHook : this.clientTickHooks) {
      try {
        clientTickHook.value().clientTick();
      } catch (RuntimeException e) {
        log.error("Client tick hook of {} failed and is turned off.", clientTickHook.modId(), e);
        this.clientTickHooks.remove(clientTickHook);
      }
    }
  }

  public void runRenderFrameHooks(float partialTick) {
    for (Contribution<RenderFrameHook> renderFrameHook : this.renderFrameHooks) {
      try {
        renderFrameHook.value().renderFrameStarting(partialTick);
      } catch (RuntimeException e) {
        log.error("Render frame hook of {} failed and is turned off.", renderFrameHook.modId(), e);
        this.renderFrameHooks.remove(renderFrameHook);
        this.endRenderFrame(renderFrameHook);
      }
    }
  }

  public void runRenderFrameEndHooks() {
    for (Contribution<RenderFrameHook> renderFrameHook : this.renderFrameHooks) {
      if (!this.endRenderFrame(renderFrameHook)) {
        this.renderFrameHooks.remove(renderFrameHook);
      }
    }
  }

  private boolean endRenderFrame(Contribution<RenderFrameHook> renderFrameHook) {
    try {
      renderFrameHook.value().renderFrameEnded();
      return true;
    } catch (RuntimeException e) {
      log.error("Render frame end of {} failed and is turned off.", renderFrameHook.modId(), e);
      return false;
    }
  }

  public void sessionClosed(String sessionId) {
    notifyListeners(
        this.toolkitLifecycleListeners,
        "a session end",
        listener -> listener.sessionClosed(sessionId));
  }

  public void toolkitStopping() {
    notifyListeners(
        this.toolkitLifecycleListeners,
        "the toolkit stop",
        ToolkitLifecycleListener::toolkitStopping);
  }

  @Override
  public void runBegun(RunDescriptor descriptor) {
    notifyListeners(
        this.runLifecycleListeners, "run begin", listener -> listener.runBegun(descriptor));
  }

  @Override
  public void checkpointRecorded(RunDescriptor descriptor, RunCheckpoint checkpoint) {
    notifyListeners(
        this.runLifecycleListeners,
        "a checkpoint",
        listener -> listener.checkpointRecorded(descriptor, checkpoint));
  }

  @Override
  public void runEnded(RunDescriptor descriptor, RunStatus status) {
    notifyListeners(
        this.runLifecycleListeners, "run end", listener -> listener.runEnded(descriptor, status));
  }

  private record Contribution<T>(String modId, T value) {}

  private record QueuedEvent(String name, JsonObject data) {}
}
