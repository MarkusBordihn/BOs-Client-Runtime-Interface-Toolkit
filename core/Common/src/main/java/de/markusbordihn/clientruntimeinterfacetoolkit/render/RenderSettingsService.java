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

package de.markusbordihn.clientruntimeinterfacetoolkit.render;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfileStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingsStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RenderSettingsService {

  public static final String SET_COMMAND = "render.settings.set";
  public static final String GET_COMMAND = "render.settings.get";
  public static final String RESET_COMMAND = "render.settings.reset";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final RenderSettingsController renderSettingsController;
  private final AtomicReference<String> owningSessionId = new AtomicReference<>();

  public RenderSettingsService(
      ClientTaskExecutor clientTaskExecutor, RenderSettingsController renderSettingsController) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.renderSettingsController = renderSettingsController;
  }

  private static CommandResult unavailable(String command) {
    return CommandResult.failed(
        ApiError.capabilityUnavailable(command + ", no render settings controller is installed"));
  }

  private static RenderProfileStatus profileStatusOf(
      RenderProfile profile, RenderSettingsStatus status) {
    String detail =
        status.unsupported().stream().map(RenderSettingRefusal::reason).findFirst().orElse(null);
    RenderProfile effectiveProfile = profile;
    if (profile.dayTime() == null && status.levelDayTime() != null) {
      effectiveProfile = profile.withDayTime(status.levelDayTime());
    }

    return new RenderProfileStatus(effectiveProfile, detail == null, detail);
  }

  public CommandResult set(String sessionId, RenderSettings settings) {
    if (this.renderSettingsController == null) {
      return unavailable(SET_COMMAND);
    }

    this.owningSessionId.set(sessionId);
    return this.settingsResult(
        SET_COMMAND,
        () -> this.renderSettingsController.apply(settings),
        "The render settings were not applied before the deadline.",
        "Applying the render settings failed.");
  }

  public CommandResult get() {
    if (this.renderSettingsController == null) {
      return unavailable(GET_COMMAND);
    }

    return this.settingsResult(
        GET_COMMAND,
        this.renderSettingsController::status,
        "The render settings were not read before the deadline.",
        "Reading the render settings failed.");
  }

  public CommandResult reset(Set<RenderSettingKey> keys) {
    if (this.renderSettingsController == null) {
      return unavailable(RESET_COMMAND);
    }

    return this.settingsResult(
        RESET_COMMAND,
        () -> this.resetAndRelease(keys),
        "The render settings were not reset before the deadline.",
        "Resetting the render settings failed.");
  }

  public CommandResult profile(String sessionId, RenderProfile profile) {
    if (this.renderSettingsController == null) {
      return unavailable(RenderProfileCommandHandler.COMMAND);
    }

    Callable<RenderProfileStatus> task;
    if (profile.deterministic()) {
      this.owningSessionId.set(sessionId);
      task =
          () -> profileStatusOf(profile, this.renderSettingsController.apply(profile.settings()));
    } else {
      this.owningSessionId.set(null);
      task = this::resetProfile;
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, RenderProfileCommandHandler.COMMAND, task)
            .thenApply(status -> CommandResult.ok(RenderResponses.profile(status)))
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The render profile was not applied before the deadline.",
                    "Applying the render profile failed."));

    return CommandResult.deferred(result);
  }

  public CommandResult clearChat(boolean sentHistory) {
    if (this.renderSettingsController == null) {
      return unavailable(ChatClearCommandHandler.COMMAND);
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                ChatClearCommandHandler.COMMAND,
                () -> {
                  this.renderSettingsController.clearChat(sentHistory);
                  return sentHistory;
                })
            .thenApply(cleared -> CommandResult.ok(RenderResponses.chatCleared(cleared)))
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The chat was not cleared before the deadline.", "Clearing the chat failed."));

    return CommandResult.deferred(result);
  }

  public void sessionClosed(String sessionId) {
    if (this.renderSettingsController == null
        || !this.owningSessionId.compareAndSet(sessionId, null)) {
      return;
    }

    this.clientTaskExecutor
        .submit(
            ThreadAffinity.CLIENT_TICK,
            RESET_COMMAND,
            () -> this.renderSettingsController.reset(EnumSet.allOf(RenderSettingKey.class)))
        .exceptionally(
            throwable -> {
              log.warn(
                  "Unable to restore the render settings of session {}.", sessionId, throwable);
              return null;
            });
  }

  public void stop() {
    this.owningSessionId.set(null);
  }

  private RenderProfileStatus resetProfile() {
    boolean worldApplied = this.renderSettingsController.status().settings().pinsWorld();
    this.resetAndRelease(RenderSettingKey.profileBound());
    return RenderProfileStatus.vanilla(worldApplied);
  }

  private RenderSettingsStatus resetAndRelease(Set<RenderSettingKey> keys) {
    RenderSettingsStatus status = this.renderSettingsController.reset(keys);
    if (status.settings().isEmpty()) {
      this.owningSessionId.set(null);
    }

    return status;
  }

  private CommandResult settingsResult(
      String taskName,
      Callable<RenderSettingsStatus> task,
      String timeoutMessage,
      String failureMessage) {
    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, taskName, task)
            .thenApply(status -> CommandResult.ok(RenderResponses.settings(status)))
            .exceptionally(ClientTaskFailures.failedResult(timeoutMessage, failureMessage));

    return CommandResult.deferred(result);
  }
}
