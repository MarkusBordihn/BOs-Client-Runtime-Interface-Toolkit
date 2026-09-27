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

package de.markusbordihn.clientruntimeinterfacetoolkit.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfigKey;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Pattern;

public final class CooperationConfigLoader extends ConfigLoader<CooperationConfig> {

  public static final CooperationConfigLoader INSTANCE = new CooperationConfigLoader();

  private static final String FILE_NAME = "cooperation.properties";
  private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
  private static final String HEADER =
      """
      # Cooperation of this server with clients that run the Client Runtime Interface Toolkit.
      #
      # This file is read on the server side only. A client reads toolkit.properties instead and
      # decides with its own server_cooperation key whether it accepts anything granted here.
      #
      # None of these keys reach the owner of the world. The host of a singleplayer or opened world
      # is always granted everything, because it already owns the world these commands change.
      # Every other player is granted nothing until both of the first two keys name it.
      #
      # cooperation_enabled            Offers the cooperation channel to joining players. While
      #                                false a guest sees exactly what it sees on a vanilla server.
      # cooperation_allowed_players    Comma separated player names or UUIDs that may use the
      #                                granted capabilities. An empty list grants no guest anything.
      #                                A name is easier to write, a UUID survives a rename.
      # cooperation_world_setup        Second key for the world changing setup commands. Without it
      #                                a listed guest may drive its own client and read its own
      #                                confirmed state, but cannot change the time of the world.
      # cooperation_allow_offline_mode Allows cooperation although online-mode is false. A UUID is
      #                                not verified there, so any player can claim a listed one.
      """;

  private CooperationConfigLoader() {
    super(FILE_NAME, HEADER);
  }

  private static boolean looksLikeUuid(String candidate) {
    return candidate.indexOf('-') >= 0;
  }

  private static AllowedPlayers parsePlayers(String value) {
    List<UUID> players = new ArrayList<>();
    List<String> names = new ArrayList<>();
    for (String entry : value.split(",")) {
      String candidate = entry.trim();
      if (candidate.isEmpty()) {
        continue;
      }

      if (looksLikeUuid(candidate)) {
        try {
          UUID player = UUID.fromString(candidate);
          if (!players.contains(player)) {
            players.add(player);
          }
        } catch (IllegalArgumentException e) {
          log.warn(
              "Ignoring malformed player UUID in {}: {}",
              CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS,
              candidate);
        }
        continue;
      }
      if (!PLAYER_NAME.matcher(candidate).matches()) {
        log.warn(
            "Ignoring an entry in {} that is neither a player name nor a UUID: {}",
            CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS,
            candidate);
        continue;
      }
      if (names.stream().noneMatch(name -> name.equalsIgnoreCase(candidate))) {
        names.add(candidate);
      }
    }

    return new AllowedPlayers(List.copyOf(players), List.copyOf(names));
  }

  @Override
  public CooperationConfig sanitize(CooperationConfig config) {
    if (config.enabled() && !config.listsAnyPlayer()) {
      log.warn(
          "{}=true without a single entry in {}, so no client is granted anything.",
          CooperationConfigKey.COOPERATION_ENABLED,
          CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS);
    }
    if (config.enabled() && config.allowOfflineMode()) {
      log.warn(
          "{}=true: on an offline server anyone joining under a listed name or its offline UUID is"
              + " granted cooperation, keep it only behind a proxy that authenticates players.",
          CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE);
    }
    if (config.worldSetup() && !config.enabled()) {
      return new CooperationConfig(
          config.enabled(),
          config.allowedPlayers(),
          config.allowedPlayerNames(),
          false,
          config.allowOfflineMode());
    }

    return config;
  }

  @Override
  protected CooperationConfig defaultConfig() {
    return CooperationConfig.DEFAULT;
  }

  @Override
  protected CooperationConfig fromProperties(Properties properties) {
    normalizeBoolean(
        properties, CooperationConfigKey.COOPERATION_ENABLED, CooperationConfig.DEFAULT.enabled());
    normalizeString(properties, CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS, "");
    normalizeBoolean(
        properties,
        CooperationConfigKey.COOPERATION_WORLD_SETUP,
        CooperationConfig.DEFAULT.worldSetup());
    normalizeBoolean(
        properties,
        CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE,
        CooperationConfig.DEFAULT.allowOfflineMode());

    AllowedPlayers allowedPlayers =
        parsePlayers(
            properties.getProperty(CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS.wireName()));

    return new CooperationConfig(
        Boolean.parseBoolean(
            properties.getProperty(CooperationConfigKey.COOPERATION_ENABLED.wireName())),
        allowedPlayers.players(),
        allowedPlayers.names(),
        Boolean.parseBoolean(
            properties.getProperty(CooperationConfigKey.COOPERATION_WORLD_SETUP.wireName())),
        Boolean.parseBoolean(
            properties.getProperty(
                CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE.wireName())));
  }

  @Override
  protected Map<String, String> toProperties(CooperationConfig config) {
    Map<String, String> values = new LinkedHashMap<>();
    values.put(
        CooperationConfigKey.COOPERATION_ENABLED.wireName(), Boolean.toString(config.enabled()));
    List<String> listed = new ArrayList<>(config.allowedPlayerNames());
    config.allowedPlayers().stream().map(UUID::toString).forEach(listed::add);
    values.put(
        CooperationConfigKey.COOPERATION_ALLOWED_PLAYERS.wireName(), String.join(",", listed));
    values.put(
        CooperationConfigKey.COOPERATION_WORLD_SETUP.wireName(),
        Boolean.toString(config.worldSetup()));
    values.put(
        CooperationConfigKey.COOPERATION_ALLOW_OFFLINE_MODE.wireName(),
        Boolean.toString(config.allowOfflineMode()));
    return values;
  }

  private record AllowedPlayers(List<UUID> players, List<String> names) {}
}
