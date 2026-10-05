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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.gamerules.GameRules;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldPins {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static MinecraftServer pinnedServer;
  private static Long dayTimePreference;
  private static Boolean daylightCyclePreference;
  private static WeatherPreference weatherPreference;
  private static Boolean weatherCyclePreference;

  private WorldPins() {}

  // DerivedLevelData (Nether, End) drops time and weather writes, and Level.isRaining is false.
  public static void pin(MinecraftServer server, RenderSettings settings) {
    if (pinnedServer != server) {
      forget();
      pinnedServer = server;
    }
    ServerLevel overworld = server.overworld();
    GameRules gameRules = overworld.getGameRules();
    if (settings.dayTime() != null) {
      if (dayTimePreference == null) {
        dayTimePreference = overworld.getOverworldClockTime();
      }
      setDayTime(overworld, settings.dayTime());
    }
    if (settings.daylightCycle() != null) {
      if (daylightCyclePreference == null) {
        daylightCyclePreference = gameRules.get(GameRules.ADVANCE_TIME);
      }
      gameRules.set(GameRules.ADVANCE_TIME, settings.daylightCycle(), server);
    }
    if (settings.weather() != null) {
      if (weatherPreference == null) {
        weatherPreference = new WeatherPreference(overworld.isRaining(), overworld.isThundering());
      }
      server.setWeatherParameters(
          0, 0, settings.weather().raining(), settings.weather().thundering());
    }
    if (settings.weatherCycle() != null) {
      if (weatherCyclePreference == null) {
        weatherCyclePreference = gameRules.get(GameRules.ADVANCE_WEATHER);
      }
      gameRules.set(GameRules.ADVANCE_WEATHER, settings.weatherCycle(), server);
    }
    log.info("Pinned the day time and the weather settings {}.", settings.keys());
  }

  public static void restore(MinecraftServer server, Set<RenderSettingKey> keys) {
    if (pinnedServer != server) {
      return;
    }

    ServerLevel overworld = server.overworld();
    GameRules gameRules = overworld.getGameRules();
    if (keys.contains(RenderSettingKey.DAYLIGHT_CYCLE) && daylightCyclePreference != null) {
      gameRules.set(GameRules.ADVANCE_TIME, daylightCyclePreference, server);
      daylightCyclePreference = null;
    }
    if (keys.contains(RenderSettingKey.WEATHER_CYCLE) && weatherCyclePreference != null) {
      gameRules.set(GameRules.ADVANCE_WEATHER, weatherCyclePreference, server);
      weatherCyclePreference = null;
    }
    if (keys.contains(RenderSettingKey.DAY_TIME) && dayTimePreference != null) {
      setDayTime(overworld, dayTimePreference);
      dayTimePreference = null;
    }
    if (keys.contains(RenderSettingKey.WEATHER) && weatherPreference != null) {
      server.setWeatherParameters(
          0, 0, weatherPreference.raining(), weatherPreference.thundering());
      weatherPreference = null;
    }
    if (dayTimePreference == null
        && daylightCyclePreference == null
        && weatherPreference == null
        && weatherCyclePreference == null) {
      pinnedServer = null;
    }
    log.info("Restored the day time and the weather settings {}.", keys);
  }

  // Fabric SERVER_STOPPING and Forge ServerStoppingEvent run before the world save.
  public static void serverStopping(MinecraftServer server) {
    restore(server, EnumSet.allOf(RenderSettingKey.class));
  }

  private static void setDayTime(ServerLevel level, long dayTime) {
    level
        .clockManager()
        .setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), dayTime);
  }

  private static void forget() {
    pinnedServer = null;
    dayTimePreference = null;
    daylightCyclePreference = null;
    weatherPreference = null;
    weatherCyclePreference = null;
  }

  private record WeatherPreference(boolean raining, boolean thundering) {}
}
