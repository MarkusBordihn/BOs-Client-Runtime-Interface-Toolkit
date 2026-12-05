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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.GrantedOrigins;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrantState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class StatusService {

  private final CapabilityRegistry capabilityRegistry;
  private final RuntimeStateService runtimeStateService;
  private final ToolkitConfig config;
  private final OriginGrantService grantService;
  private final Supplier<CoopGrantState> cooperationGrantState;
  private final Supplier<MultiplayerConsentSource> multiplayerConsentSource;

  public StatusService(
      CapabilityRegistry capabilityRegistry,
      RuntimeStateService runtimeStateService,
      ToolkitConfig config,
      OriginGrantService grantService,
      Supplier<CoopGrantState> cooperationGrantState,
      Supplier<MultiplayerConsentSource> multiplayerConsentSource) {
    this.capabilityRegistry = Objects.requireNonNull(capabilityRegistry, "capabilityRegistry");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.config = Objects.requireNonNull(config, "config");
    this.grantService = Objects.requireNonNull(grantService, "grantService");
    this.cooperationGrantState =
        Objects.requireNonNull(cooperationGrantState, "cooperationGrantState");
    this.multiplayerConsentSource =
        Objects.requireNonNull(multiplayerConsentSource, "multiplayerConsentSource");
  }

  private static JsonObject describe(Capability capability) {
    JsonObject described = new JsonObject();
    described.addProperty("id", capability.id());
    described.addProperty("version", capability.version());
    described.addProperty("stability", capability.stability().wireName());
    described.addProperty("environment", capability.environment().name());
    described.addProperty("scope", capability.scope().name());
    described.addProperty("source", capability.source().wireName());
    return described;
  }

  private JsonObject describeLimits() {
    JsonObject limits = new JsonObject();
    limits.addProperty("maxTextFrameBytes", ToolkitConfig.MAX_TEXT_FRAME_BYTES);
    limits.addProperty("maxBinaryFrameBytes", this.config.maxBinaryFrameBytes());
    limits.addProperty("maxWaitTimeoutMillis", this.config.waitMaxTimeoutMillis());
    limits.addProperty(
        "companionFeedMaxRatePerSecond", this.config.companionFeedMaxRatePerSecond());
    return limits;
  }

  public JsonObject status(ConnectionMode connectionMode) {
    return this.status(connectionMode, Optional.empty());
  }

  public JsonObject status(ConnectionMode connectionMode, Optional<String> sessionLabel) {
    RuntimeSnapshot snapshot = this.runtimeStateService.latest();

    JsonObject status = new JsonObject();
    status.addProperty("apiVersion", ApiVersion.CURRENT);
    status.addProperty("toolkitVersion", Constants.MOD_VERSION);
    status.addProperty("minecraftVersion", Constants.MINECRAFT_VERSION);
    status.addProperty("loader", Constants.LOADER_NAME);
    JsonArray loadedModIds = new JsonArray();
    Constants.LOADED_MOD_IDS.forEach(loadedModIds::add);
    status.add("mods", loadedModIds);
    JsonArray modLoadingWarnings = new JsonArray();
    Constants.MOD_LOADING_WARNINGS.forEach(modLoadingWarnings::add);
    status.add("modLoadingWarnings", modLoadingWarnings);
    status.addProperty("runtimeProfile", this.config.runtimeProfile().wireName());
    status.addProperty("controlAccess", this.config.controlAccess().wireName());
    status.addProperty("connectionMode", connectionMode.name());
    status.addProperty("worldLoaded", connectionMode.hasWorld());
    status.addProperty("playerAvailable", snapshot.playerAvailable());
    status.addProperty("sessionLabel", sessionLabel.orElse(null));

    JsonArray capabilities = new JsonArray();
    for (Capability capability : this.capabilityRegistry.active(connectionMode)) {
      capabilities.add(describe(capability));
    }
    status.add("capabilities", capabilities);
    status.add("limits", this.describeLimits());
    status.add("grantedOrigins", GrantedOrigins.describe(this.grantService));
    status.add("cooperation", CoopResponses.grantState(this.cooperationGrantState.get()));
    status.addProperty("multiplayerConsent", this.multiplayerConsentSource.get().wireName());
    return status;
  }
}
