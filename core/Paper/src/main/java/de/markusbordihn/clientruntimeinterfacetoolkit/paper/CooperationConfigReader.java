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

package de.markusbordihn.clientruntimeinterfacetoolkit.paper;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;

public final class CooperationConfigReader {

  private static final Pattern UUID_PATTERN =
      Pattern.compile("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}");

  private CooperationConfigReader() {}

  public static CooperationConfig read(ConfigurationSection configuration) {
    List<UUID> players = new ArrayList<>();
    List<String> playerNames = new ArrayList<>();
    for (String entry :
        configuration.getStringList(CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS.wireName())) {
      String candidate = entry.trim();
      if (candidate.isEmpty()) {
        continue;
      }

      if (UUID_PATTERN.matcher(candidate).matches()) {
        players.add(UUID.fromString(candidate));
      } else {
        playerNames.add(candidate);
      }
    }

    return new CooperationConfig(
        configuration.getBoolean(CooperationConfigKey.COOPERATION_ENABLED.wireName()),
        players,
        playerNames,
        false,
        configuration.getBoolean(CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE.wireName()));
  }
}
