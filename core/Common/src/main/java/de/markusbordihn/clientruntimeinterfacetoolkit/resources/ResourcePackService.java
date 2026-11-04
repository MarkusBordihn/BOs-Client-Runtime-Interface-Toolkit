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

package de.markusbordihn.clientruntimeinterfacetoolkit.resources;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackListing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ResourcePackService {

  public static final String GET_COMMAND = "resources.packs.get";
  public static final String SELECT_COMMAND = "resources.packs.select";
  public static final String RELOAD_COMMAND = "resources.reload";
  public static final String RESTORE_TASK_NAME = "resources.packs.restore";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final ResourcePackController resourcePackController;
  private final boolean allowMultiplayerControl;
  private final BooleanSupplier coopControlGranted;
  private final AtomicReference<List<String>> selectionBeforeFirstChange = new AtomicReference<>();

  public ResourcePackService(
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      ResourcePackController resourcePackController,
      BooleanSupplier coopControlGranted) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.resourcePackController = resourcePackController;
    this.allowMultiplayerControl = config.allowMultiplayerControl();
    this.coopControlGranted = Objects.requireNonNull(coopControlGranted, "coopControlGranted");
  }

  private static CommandResult listed(ResourcePackListing listing) {
    return CommandResult.ok(ResourceResponses.listing(listing));
  }

  private static Set<String> packIdsOf(ResourcePackListing listing) {
    return listing.packs().stream().map(ResourcePackDescriptor::id).collect(Collectors.toSet());
  }

  private static CommandResult deniedOnServer() {
    return CommandResult.failed(
        ApiError.policyDenied(
            "Changing the resource packs is denied on multiplayer servers, enable"
                + " allow_multiplayer_control to change this."));
  }

  private static CommandResult unavailable(String command) {
    return CommandResult.failed(
        ApiError.capabilityUnavailable(command + ", no resource pack controller is installed"));
  }

  public CommandResult listing() {
    if (this.resourcePackController == null) {
      return unavailable(GET_COMMAND);
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK, GET_COMMAND, this.resourcePackController::rescanListing)
            .thenApply(ResourcePackService::listed)
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The resource packs were not listed before the deadline.",
                    "Listing the resource packs failed."));

    return CommandResult.deferred(result);
  }

  public CommandResult select(CommandContext context, List<String> packIdsLowestFirst) {
    if (this.resourcePackController == null) {
      return unavailable(SELECT_COMMAND);
    }

    if (this.isDeniedOnServer(context)) {
      return deniedOnServer();
    }
    if (new HashSet<>(packIdsLowestFirst).size() != packIdsLowestFirst.size()) {
      return CommandResult.failed(
          ApiError.invalidParams("Parameter packs must not name a pack twice."));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                SELECT_COMMAND,
                () -> this.startSelection(packIdsLowestFirst))
            .thenCompose(Function.identity())
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The resource packs were not selected before the deadline.",
                    "Selecting the resource packs failed."));

    return CommandResult.deferred(result);
  }

  public CommandResult reload(CommandContext context) {
    if (this.resourcePackController == null) {
      return unavailable(RELOAD_COMMAND);
    }

    if (this.isDeniedOnServer(context)) {
      return deniedOnServer();
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, RELOAD_COMMAND, this.resourcePackController::reload)
            .thenCompose(Function.identity())
            .thenApply(ResourcePackService::listed)
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The resource reload did not start before the deadline.",
                    "Reloading the resources failed."));

    return CommandResult.deferred(result);
  }

  public void sessionClosed(int remainingSessions) {
    if (remainingSessions > 0 || this.resourcePackController == null) {
      return;
    }

    List<String> selectionToRestore = this.selectionBeforeFirstChange.getAndSet(null);
    if (selectionToRestore == null) {
      return;
    }

    this.clientTaskExecutor
        .submit(
            ThreadAffinity.CLIENT_TICK, RESTORE_TASK_NAME, () -> this.restore(selectionToRestore))
        .thenCompose(Function.identity())
        .exceptionally(
            throwable -> {
              log.warn("Unable to restore the resource packs {}.", selectionToRestore, throwable);
              return null;
            });
  }

  public void stop() {
    this.selectionBeforeFirstChange.set(null);
  }

  private CompletableFuture<CommandResult> startSelection(List<String> packIdsLowestFirst) {
    ResourcePackListing listing = this.resourcePackController.rescanListing();
    Set<String> knownPackIds = packIdsOf(listing);
    List<String> unknownPackIds =
        packIdsLowestFirst.stream().filter(packId -> !knownPackIds.contains(packId)).toList();
    if (!unknownPackIds.isEmpty()) {
      return CompletableFuture.completedFuture(
          CommandResult.failed(
              ApiError.invalidParams("Unknown resource packs " + unknownPackIds + ".")));
    }

    if (listing.selectedLowestFirst().equals(packIdsLowestFirst)) {
      return CompletableFuture.completedFuture(listed(listing));
    }

    this.selectionBeforeFirstChange.compareAndSet(null, listing.selectedLowestFirst());
    return this.resourcePackController
        .selectAndReload(packIdsLowestFirst)
        .thenApply(ResourcePackService::listed);
  }

  private CompletableFuture<ResourcePackListing> restore(List<String> selectionToRestore) {
    ResourcePackListing listing = this.resourcePackController.rescanListing();
    if (listing.selectedLowestFirst().equals(selectionToRestore)) {
      return CompletableFuture.completedFuture(listing);
    }

    Set<String> knownPackIds = packIdsOf(listing);
    log.info("Restoring the resource packs {} after the last session closed.", selectionToRestore);
    return this.resourcePackController.selectAndReload(
        selectionToRestore.stream().filter(knownPackIds::contains).toList());
  }

  private boolean isDeniedOnServer(CommandContext context) {
    return context.connectionMode() == ConnectionMode.MULTIPLAYER
        && !this.allowMultiplayerControl
        && !this.coopControlGranted.getAsBoolean();
  }
}
