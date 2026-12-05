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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.List;
import java.util.Optional;

public record StatusGetResult(
    String apiVersion,
    String toolkitVersion,
    String minecraftVersion,
    String loader,
    List<String> mods,
    List<String> modLoadingWarnings,
    String runtimeProfile,
    String controlAccess,
    String connectionMode,
    boolean worldLoaded,
    boolean playerAvailable,
    Optional<String> sessionLabel,
    List<Capability> capabilities,
    Limits limits,
    List<GrantedOrigin> grantedOrigins,
    Cooperation cooperation,
    String multiplayerConsent) {

  public static StatusGetResult from(JsonValue value) {
    return new StatusGetResult(
        value.string("apiVersion"),
        value.string("toolkitVersion"),
        value.string("minecraftVersion"),
        value.string("loader"),
        value.list("mods").stream().map(JsonValue::asString).toList(),
        value.list("modLoadingWarnings").stream().map(JsonValue::asString).toList(),
        value.string("runtimeProfile"),
        value.string("controlAccess"),
        value.string("connectionMode"),
        value.flag("worldLoaded"),
        value.flag("playerAvailable"),
        value.optionalString("sessionLabel"),
        value.list("capabilities").stream().map(Capability::from).toList(),
        Limits.from(value.get("limits")),
        value.list("grantedOrigins").stream().map(GrantedOrigin::from).toList(),
        Cooperation.from(value.get("cooperation")),
        value.string("multiplayerConsent"));
  }
}
