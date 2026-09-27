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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ExtensionHost implements RunLifecycleListener {

  static final String OBS_WEBSOCKET_URL = "obs_websocket_url";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Pattern COMMAND_PREFIX = Pattern.compile("[a-z][a-z0-9_]{0,31}");
  private static final String ADDON_NAME = "Client Runtime Interface Toolkit Add-on";

  private final List<ToolkitExtension> extensions;
  private final ExtensionContext context;
  private final List<Contribution<RunLifecycleListener>> runLifecycleListeners;
  private final List<Contribution<ClientTickHook>> clientTickHooks = new CopyOnWriteArrayList<>();

  public ExtensionHost(List<ToolkitExtension> extensions, ExtensionContext context) {
    this.extensions = List.copyOf(extensions);
    this.context = Objects.requireNonNull(context, "context");
    List<Contribution<RunLifecycleListener>> listeners = new ArrayList<>();
    for (ToolkitExtension extension : this.extensions) {
      String modId = extension.modId();
      RunLifecycleListener listener =
          contribution(
              modId,
              "a run lifecycle listener",
              () -> extension.runLifecycleListener(context),
              RunLifecycleListener.NONE);
      if (listener != RunLifecycleListener.NONE) {
        listeners.add(new Contribution<>(modId, listener));
      }
      ClientTickHook clientTickHook =
          contribution(
              modId,
              "a client tick hook",
              () -> extension.clientTickHook(context),
              ClientTickHook.NONE);
      if (clientTickHook != ClientTickHook.NONE) {
        this.clientTickHooks.add(new Contribution<>(modId, clientTickHook));
      }
    }
    this.runLifecycleListeners = List.copyOf(listeners);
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

  public void installRecordingProviders(RecordingRegistry recordingRegistry) {
    for (ToolkitExtension extension : this.extensions) {
      List<RecordingProvider> providers =
          contribution(
              extension.modId(),
              "recording providers",
              () -> List.copyOf(extension.recordingProviders(this.context)),
              List.of());
      providers.forEach(recordingRegistry::register);
    }
  }

  public void installCommands(
      CommandDispatcher commandDispatcher, CapabilityRegistry capabilityRegistry) {
    Set<String> reservedPrefixes = new HashSet<>();
    for (String command : commandDispatcher.commands()) {
      reservedPrefixes.add(namespaceOf(command));
    }
    for (ToolkitExtension extension : this.extensions) {
      String modId = extension.modId();
      this.installCapabilities(capabilityRegistry, extension, modId);
      List<ExtensionCommand> commands =
          contribution(
              modId, "commands", () -> List.copyOf(extension.commands(this.context)), List.of());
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
            () -> List.copyOf(extension.capabilities(this.context)),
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

  @Override
  public void runBegun(RunDescriptor descriptor) {
    this.notifyRunLifecycleListeners("run begin", listener -> listener.runBegun(descriptor));
  }

  @Override
  public void checkpointRecorded(RunDescriptor descriptor, RunCheckpoint checkpoint) {
    this.notifyRunLifecycleListeners(
        "a checkpoint", listener -> listener.checkpointRecorded(descriptor, checkpoint));
  }

  @Override
  public void runEnded(RunDescriptor descriptor, RunStatus status) {
    this.notifyRunLifecycleListeners("run end", listener -> listener.runEnded(descriptor, status));
  }

  private void notifyRunLifecycleListeners(
      String event, Consumer<RunLifecycleListener> notification) {
    for (Contribution<RunLifecycleListener> listener : this.runLifecycleListeners) {
      try {
        notification.accept(listener.value());
      } catch (RuntimeException e) {
        log.warn("Run lifecycle listener of {} failed on {}.", listener.modId(), event, e);
      }
    }
  }

  private record Contribution<T>(String modId, T value) {}
}
