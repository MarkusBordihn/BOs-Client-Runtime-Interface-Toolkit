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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class RenderSettingsResetCommandHandler implements CommandHandler {

  public static final String PARAM_KEYS = "keys";

  private static final int MAXIMUM_KEY_LENGTH = 32;

  private final RenderSettingsService renderSettingsService;

  public RenderSettingsResetCommandHandler(RenderSettingsService renderSettingsService) {
    this.renderSettingsService =
        Objects.requireNonNull(renderSettingsService, "renderSettingsService");
  }

  private static Set<RenderSettingKey> keysOf(JsonObject params) {
    if (Parameters.isAbsent(params, PARAM_KEYS)) {
      return EnumSet.allOf(RenderSettingKey.class);
    }

    List<String> wireNames =
        Parameters.optionalTexts(
            params, PARAM_KEYS, RenderSettingKey.values().length, MAXIMUM_KEY_LENGTH);
    if (wireNames.isEmpty()) {
      throw new InvalidParameterException(
          "Parameter "
              + PARAM_KEYS
              + " must name at least one setting, leave it out to reset every setting.");
    }

    Set<RenderSettingKey> keys = EnumSet.noneOf(RenderSettingKey.class);
    for (String wireName : wireNames) {
      RenderSettingKey key = WireNamed.fromWireName(RenderSettingKey.class, wireName);
      if (key == null) {
        throw new InvalidParameterException(
            "Parameter "
                + PARAM_KEYS
                + " must only hold "
                + WireNamed.wireNames(RenderSettingKey.class)
                + " but held "
                + wireName
                + ".");
      }
      keys.add(key);
    }

    return keys;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RENDER_PROFILE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    Set<RenderSettingKey> keys = keysOf(params);

    return this.renderSettingsService.reset(keys);
  }
}
