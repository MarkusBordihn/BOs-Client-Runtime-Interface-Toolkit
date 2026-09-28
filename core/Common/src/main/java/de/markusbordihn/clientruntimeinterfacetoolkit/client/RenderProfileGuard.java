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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfileStatus;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RenderProfileGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long DAY_TICKS = 24000L;

  private static ParticleStatus particlePreference;
  private static CloudStatus cloudPreference;
  private static Boolean hudPreference;
  private static boolean hudHiddenByProfile;
  private static CameraType perspectivePreference;
  private static boolean toastsSuppressed;
  private static volatile boolean fogSuppressed;
  private static volatile WorldPreference worldPreference;

  private RenderProfileGuard() {}

  public static RenderProfileStatus apply(RenderProfile profile) {
    if (!profile.deterministic()) {
      return restore();
    }

    Minecraft minecraft = Minecraft.getInstance();
    applyOptions(minecraft.options, profile);
    applyPresentation(minecraft, profile);
    String detail = applyWorld(minecraft, profile);
    return new RenderProfileStatus(effectiveProfile(minecraft, profile), detail == null, detail);
  }

  // Options.notificationDisplayTime only shortens a toast, 1.20.1 has no option turning them off.
  public static void tick() {
    if (toastsSuppressed) {
      Minecraft.getInstance().getToasts().clear();
    }
  }

  public static FogOverride fogOverride() {
    if (fogSuppressed) {
      return FogOverride.CLEAR;
    }

    return FogOverride.NONE;
  }

  public static boolean hidesHud() {
    return hudHiddenByProfile && Minecraft.getInstance().options.hideGui;
  }

  public static RenderProfileStatus restore() {
    if (particlePreference == null
        && cloudPreference == null
        && !toastsSuppressed
        && !fogSuppressed
        && worldPreference == null
        && hudPreference == null
        && perspectivePreference == null) {
      return RenderProfileStatus.vanilla(false);
    }

    Minecraft minecraft = Minecraft.getInstance();
    restorePresentation(minecraft);
    restoreOptions(minecraft.options);
    return RenderProfileStatus.vanilla(restoreWorld(minecraft));
  }

  private static void applyOptions(Options options, RenderProfile profile) {
    if (profile.particlesMinimal() && particlePreference == null) {
      particlePreference = options.particles().get();
      options.particles().set(ParticleStatus.MINIMAL);
      log.info("Pinned the particles to minimal while a render profile is applied.");
    }
    if (profile.cloudsOff() && cloudPreference == null) {
      cloudPreference = options.cloudStatus().get();
      options.cloudStatus().set(CloudStatus.OFF);
      log.info("Turned the clouds off while a render profile is applied.");
    }
    if (profile.toastsOff() && !toastsSuppressed) {
      toastsSuppressed = true;
      Minecraft.getInstance().getToasts().clear();
      log.info("Suppressed the toasts while a render profile is applied.");
    }
    if (profile.fogOff() && !fogSuppressed) {
      fogSuppressed = true;
      log.info("Turned the fog off while a render profile is applied.");
    }
  }

  private static void applyPresentation(Minecraft minecraft, RenderProfile profile) {
    Options options = minecraft.options;
    if (profile.hud() != null) {
      if (hudPreference == null) {
        hudPreference = options.hideGui;
      }
      hudHiddenByProfile = profile.hud().hidden();
      options.hideGui = hudHiddenByProfile;
      log.info("Set the HUD to {} while a render profile is applied.", profile.hud().wireName());
    }
    if (profile.perspective() != null) {
      if (perspectivePreference == null) {
        perspectivePreference = options.getCameraType();
      }
      setCameraType(minecraft, cameraTypeOf(profile.perspective()));
      log.info(
          "Set the camera perspective to {} while a render profile is applied.",
          profile.perspective().wireName());
    }
  }

  private static void restorePresentation(Minecraft minecraft) {
    if (hudPreference != null) {
      minecraft.options.hideGui = hudPreference;
      hudPreference = null;
      hudHiddenByProfile = false;
      log.info("Restored the HUD of the player.");
    }
    if (perspectivePreference != null) {
      setCameraType(minecraft, perspectivePreference);
      perspectivePreference = null;
      log.info("Restored the camera perspective of the player.");
    }
  }

  // Same steps as the perspective key in Minecraft.handleKeybinds, not only Options.setCameraType.
  private static void setCameraType(Minecraft minecraft, CameraType cameraType) {
    CameraType previous = minecraft.options.getCameraType();
    minecraft.options.setCameraType(cameraType);
    if (!previous.isFirstPerson() && cameraType.isFirstPerson()) {
      minecraft.gameRenderer.checkEntityPostEffect(minecraft.getCameraEntity());
    } else if (previous.isFirstPerson() && !cameraType.isFirstPerson()) {
      minecraft.gameRenderer.checkEntityPostEffect(null);
    }
    minecraft.levelRenderer.needsUpdate();
  }

  private static CameraType cameraTypeOf(CameraPerspective perspective) {
    return switch (perspective) {
      case FIRST -> CameraType.FIRST_PERSON;
      case BACK -> CameraType.THIRD_PERSON_BACK;
      case FRONT -> CameraType.THIRD_PERSON_FRONT;
    };
  }

  private static void restoreOptions(Options options) {
    toastsSuppressed = false;
    fogSuppressed = false;
    if (particlePreference == null && cloudPreference == null) {
      return;
    }

    if (particlePreference != null) {
      options.particles().set(particlePreference);
      particlePreference = null;
    }
    if (cloudPreference != null) {
      options.cloudStatus().set(cloudPreference);
      cloudPreference = null;
    }
    options.save();
    log.info("Restored the particle and cloud options of the player.");
  }

  private static String applyWorld(Minecraft minecraft, RenderProfile profile) {
    if (minecraft.level == null) {
      return "No world is loaded, the day time and the weather stay as they are.";
    }
    IntegratedServer server = minecraft.getSingleplayerServer();
    if (server == null) {
      return "A server owns the day time and the weather, only the client side was pinned.";
    }

    ResourceKey<Level> dimension = minecraft.level.dimension();
    server.execute(() -> freezeWorld(server, dimension, profile));
    return null;
  }

  private static void freezeWorld(
      IntegratedServer server, ResourceKey<Level> dimension, RenderProfile profile) {
    ServerLevel level = server.getLevel(dimension);
    if (level == null) {
      return;
    }

    GameRules gameRules = server.getGameRules();
    if (worldPreference == null) {
      worldPreference =
          new WorldPreference(
              dimension,
              level.getDayTime(),
              level.isRaining(),
              level.isThundering(),
              gameRules.getBoolean(GameRules.RULE_DAYLIGHT),
              gameRules.getBoolean(GameRules.RULE_WEATHER_CYCLE));
    }
    gameRules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
    gameRules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
    if (profile.dayTime() != null) {
      level.setDayTime(profile.dayTime());
    }
    if (profile.weather() != null) {
      level.setWeatherParameters(0, 0, profile.weather().raining(), profile.weather().thundering());
    }
    log.info("Froze the day time and the weather of {}.", dimension.location());
  }

  private static boolean restoreWorld(Minecraft minecraft) {
    WorldPreference preference = worldPreference;
    if (preference == null) {
      return false;
    }

    worldPreference = null;
    IntegratedServer server = minecraft.getSingleplayerServer();
    if (server == null) {
      return false;
    }

    server.execute(() -> thawWorld(server, preference));
    return true;
  }

  private static void thawWorld(IntegratedServer server, WorldPreference preference) {
    ServerLevel level = server.getLevel(preference.dimension());
    if (level == null) {
      return;
    }

    GameRules gameRules = server.getGameRules();
    gameRules.getRule(GameRules.RULE_DAYLIGHT).set(preference.daylightCycle(), server);
    gameRules.getRule(GameRules.RULE_WEATHER_CYCLE).set(preference.weatherCycle(), server);
    level.setDayTime(preference.dayTime());
    level.setWeatherParameters(0, 0, preference.raining(), preference.thundering());
    log.info("Restored the day time and the weather of {}.", preference.dimension().location());
  }

  private static RenderProfile effectiveProfile(Minecraft minecraft, RenderProfile profile) {
    if (profile.dayTime() != null || minecraft.level == null) {
      return profile;
    }

    return profile.withDayTime(minecraft.level.getDayTime() % DAY_TICKS);
  }

  private record WorldPreference(
      ResourceKey<Level> dimension,
      long dayTime,
      boolean raining,
      boolean thundering,
      boolean daylightCycle,
      boolean weatherCycle) {}
}
