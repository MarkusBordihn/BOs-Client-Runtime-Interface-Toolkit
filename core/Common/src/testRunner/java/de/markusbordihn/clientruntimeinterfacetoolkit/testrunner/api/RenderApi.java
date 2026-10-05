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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderProfileResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettingsGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettingsResetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettingsSetResult;

public final class RenderApi {

  public static final String COMMAND_PROFILE = "render.profile";
  public static final String COMMAND_SETTINGS_GET = "render.settings.get";
  public static final String COMMAND_SETTINGS_RESET = "render.settings.reset";
  public static final String COMMAND_SETTINGS_SET = "render.settings.set";

  private final GameClient client;

  RenderApi(GameClient client) {
    this.client = client;
  }

  public RenderProfileResult profile(Parameters parameters) {
    return RenderProfileResult.from(this.client.run(COMMAND_PROFILE, parameters));
  }

  public RenderProfileResult profile() {
    return this.profile(Parameters.of());
  }

  public RenderSettingsGetResult settingsGet(Parameters parameters) {
    return RenderSettingsGetResult.from(this.client.run(COMMAND_SETTINGS_GET, parameters));
  }

  public RenderSettingsGetResult settingsGet() {
    return this.settingsGet(Parameters.of());
  }

  public RenderSettingsResetResult settingsReset(Parameters parameters) {
    return RenderSettingsResetResult.from(this.client.run(COMMAND_SETTINGS_RESET, parameters));
  }

  public RenderSettingsResetResult settingsReset() {
    return this.settingsReset(Parameters.of());
  }

  public RenderSettingsSetResult settingsSet(Parameters parameters) {
    return RenderSettingsSetResult.from(this.client.run(COMMAND_SETTINGS_SET, parameters));
  }

  public RenderSettingsSetResult settingsSet() {
    return this.settingsSet(Parameters.of());
  }
}
