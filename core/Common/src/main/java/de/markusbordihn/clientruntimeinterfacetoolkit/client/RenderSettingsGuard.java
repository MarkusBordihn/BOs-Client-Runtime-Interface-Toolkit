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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.FogOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingsStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.WorldPins;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

public final class RenderSettingsGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long DAY_TICKS = 24000L;
  private static final String NO_WORLD_REASON =
      "No world is loaded, the day time and the weather stay as they are.";
  private static final String REMOTE_SERVER_REASON =
      "A server owns the day time and the weather, only the client side was pinned.";
  private static final String DISTANCE_OUT_OF_RANGE_REASON =
      "Vanilla allows at most 16 chunks on 32 bit Java or with less than 1 GB of memory.";
  private static final String REMOTE_SIMULATION_DISTANCE_REASON =
      "A server owns the simulation distance, the client option has no effect there.";
  private static final String NO_RECIPE_VIEWER_REASON =
      "None of the recipe viewers EMI, JEI and REI is loaded.";

  private static volatile RenderSettings active = RenderSettings.EMPTY;
  private static Boolean hideGuiPreference;
  private static ParticleStatus particlePreference;
  private static CloudStatus cloudPreference;
  private static CameraType perspectivePreference;
  private static Double brightnessPreference;
  private static Integer renderDistancePreference;
  private static Integer simulationDistancePreference;
  private static Double soundVolumePreference;
  private static IntegratedServer pinnedServer;

  private RenderSettingsGuard() {}

  public static RenderSettingsStatus apply(RenderSettings requested) {
    Minecraft minecraft = Minecraft.getInstance();
    dropLeftWorld(minecraft);
    RenderSettings world = worldPartOf(requested);
    String worldRefusal = world.isEmpty() ? null : worldRefusalOf(minecraft);
    RenderSettings accepted = requested;
    List<RenderSettingRefusal> refusals = new ArrayList<>();
    if (worldRefusal != null) {
      accepted = requested.without(world.keys());
      world.keys().forEach(key -> refusals.add(new RenderSettingRefusal(key, worldRefusal)));
    }
    List<RenderSettingKey> distancesOutOfRange = distancesOutOfRange(minecraft.options, accepted);
    accepted = accepted.without(distancesOutOfRange);
    distancesOutOfRange.forEach(
        key -> refusals.add(new RenderSettingRefusal(key, DISTANCE_OUT_OF_RANGE_REASON)));
    if (accepted.simulationDistance() != null && isOnRemoteServer(minecraft)) {
      accepted = accepted.without(List.of(RenderSettingKey.SIMULATION_DISTANCE));
      refusals.add(
          new RenderSettingRefusal(
              RenderSettingKey.SIMULATION_DISTANCE, REMOTE_SIMULATION_DISTANCE_REASON));
    }
    if (accepted.recipeViewer() != null
        && !RecipeViewerOverlays.setAllVisible(accepted.recipeViewer())) {
      accepted = accepted.without(List.of(RenderSettingKey.RECIPE_VIEWER));
      refusals.add(
          new RenderSettingRefusal(RenderSettingKey.RECIPE_VIEWER, NO_RECIPE_VIEWER_REASON));
    }
    applyPresentation(minecraft, accepted);
    applyOptions(minecraft, accepted);
    if (worldRefusal == null && !world.isEmpty()) {
      IntegratedServer server = minecraft.getSingleplayerServer();
      pinnedServer = server;
      server.execute(() -> WorldPins.pin(server, world));
    }
    active = active.merge(accepted);
    log.info("Applied the render settings {}.", accepted.keys());
    return statusOf(minecraft, refusals);
  }

  public static RenderSettingsStatus reset(Set<RenderSettingKey> keys) {
    Minecraft minecraft = Minecraft.getInstance();
    dropLeftWorld(minecraft);
    Set<RenderSettingKey> activeKeys = active.keys();
    activeKeys.retainAll(keys);
    if (activeKeys.isEmpty()) {
      return statusOf(minecraft, List.of());
    }

    restorePresentation(minecraft, activeKeys);
    restoreOptions(minecraft, activeKeys);
    active = active.without(activeKeys);
    restoreWorld(activeKeys);
    log.info("Restored the render settings {} of the player.", activeKeys);
    return statusOf(minecraft, List.of());
  }

  public static RenderSettingsStatus status() {
    Minecraft minecraft = Minecraft.getInstance();
    dropLeftWorld(minecraft);
    return statusOf(minecraft, List.of());
  }

  // Options.notificationDisplayTime only shortens a toast, 26.2 has no option turning them off.
  public static void tick() {
    Minecraft minecraft = Minecraft.getInstance();
    dropLeftWorld(minecraft);
    if (isOff(active.toasts())) {
      minecraft.gui.toastManager().clear();
    }
    // MouseHandler.releaseMouse puts the cursor back to GLFW_CURSOR_NORMAL.
    if (isOff(active.systemCursor())) {
      setSystemCursorVisible(minecraft, false);
    }
  }

  public static FogOverride fogOverride() {
    if (isOff(active.fog())) {
      return FogOverride.CLEAR;
    }

    return FogOverride.NONE;
  }

  public static boolean hidesGui() {
    return isOff(active.gui()) && Minecraft.getInstance().gui.hud.isHidden();
  }

  public static boolean hidesHud() {
    return isOff(active.hud());
  }

  public static boolean hidesCrosshair() {
    return isOff(active.crosshair());
  }

  public static boolean hidesHand() {
    return isOff(active.hand());
  }

  public static boolean hidesChat() {
    return isOff(active.chat());
  }

  public static boolean hidesNameTags() {
    return isOff(active.nameTags());
  }

  public static boolean hidesAutosaveIndicator(boolean profileShowsAutosaveIndicator) {
    Boolean autosaveIndicator = active.autosaveIndicator();
    if (autosaveIndicator == null) {
      return !profileShowsAutosaveIndicator;
    }

    return !autosaveIndicator;
  }

  public static boolean hidesActionBar() {
    return isOff(active.actionBar());
  }

  public static boolean hidesScoreboard() {
    return isOff(active.scoreboard());
  }

  public static boolean showsPointer(boolean profileShowsPointer) {
    Boolean pointer = active.pointer();
    if (pointer == null) {
      return profileShowsPointer;
    }

    return pointer;
  }

  static boolean holdsOptions() {
    return particlePreference != null
        || cloudPreference != null
        || brightnessPreference != null
        || renderDistancePreference != null
        || simulationDistancePreference != null
        || soundVolumePreference != null;
  }

  private static boolean isOff(Boolean setting) {
    return Boolean.FALSE.equals(setting);
  }

  private static void applyPresentation(Minecraft minecraft, RenderSettings settings) {
    if (settings.gui() != null) {
      if (hideGuiPreference == null) {
        hideGuiPreference = minecraft.gui.hud.isHidden();
      }
      setHudHidden(minecraft, !settings.gui());
    }
    if (settings.perspective() != null) {
      if (perspectivePreference == null) {
        perspectivePreference = minecraft.options.getCameraType();
      }
      setCameraType(minecraft, cameraTypeOf(settings.perspective()));
    }
    if (settings.systemCursor() != null) {
      setSystemCursorVisible(minecraft, settings.systemCursor());
    }
  }

  private static void restorePresentation(Minecraft minecraft, Set<RenderSettingKey> keys) {
    if (keys.contains(RenderSettingKey.GUI) && hideGuiPreference != null) {
      setHudHidden(minecraft, hideGuiPreference);
      hideGuiPreference = null;
    }
    if (keys.contains(RenderSettingKey.PERSPECTIVE) && perspectivePreference != null) {
      setCameraType(minecraft, perspectivePreference);
      perspectivePreference = null;
    }
    if (keys.contains(RenderSettingKey.SYSTEM_CURSOR) && active.systemCursor() != null) {
      setSystemCursorVisible(minecraft, true);
    }
    if (keys.contains(RenderSettingKey.RECIPE_VIEWER) && active.recipeViewer() != null) {
      RecipeViewerOverlays.restore(active.recipeViewer());
    }
  }

  private static void setSystemCursorVisible(Minecraft minecraft, boolean visible) {
    if (minecraft.mouseHandler.isMouseGrabbed()) {
      return;
    }

    long window = minecraft.getWindow().handle();
    int cursorMode = visible ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_HIDDEN;
    if (GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR) != cursorMode) {
      GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, cursorMode);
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
  }

  // 26.2 moved the F1 state from Options.hideGui into Hud, which only offers toggle().
  private static void setHudHidden(Minecraft minecraft, boolean hidden) {
    if (minecraft.gui.hud.isHidden() != hidden) {
      minecraft.gui.hud.toggle();
    }
  }

  private static CameraType cameraTypeOf(CameraPerspective perspective) {
    return switch (perspective) {
      case FIRST -> CameraType.FIRST_PERSON;
      case BACK -> CameraType.THIRD_PERSON_BACK;
      case FRONT -> CameraType.THIRD_PERSON_FRONT;
    };
  }

  private static void applyOptions(Minecraft minecraft, RenderSettings settings) {
    Options options = minecraft.options;
    if (settings.particles() != null) {
      if (particlePreference == null) {
        particlePreference = options.particles().get();
      }
      options.particles().set(particleStatusOf(settings.particles()));
    }
    if (settings.clouds() != null) {
      if (cloudPreference == null) {
        cloudPreference = options.cloudStatus().get();
      }
      options.cloudStatus().set(cloudStatusOf(settings.clouds()));
    }
    if (settings.brightness() != null) {
      brightnessPreference =
          override(options.gamma(), brightnessPreference, fractionOf(settings.brightness()));
    }
    if (settings.renderDistance() != null) {
      renderDistancePreference =
          override(options.renderDistance(), renderDistancePreference, settings.renderDistance());
    }
    if (settings.simulationDistance() != null) {
      simulationDistancePreference =
          override(
              options.simulationDistance(),
              simulationDistancePreference,
              settings.simulationDistance());
    }
    if (settings.soundVolume() != null) {
      soundVolumePreference =
          override(
              options.getSoundSourceOptionInstance(SoundSource.MASTER),
              soundVolumePreference,
              fractionOf(settings.soundVolume()));
    }
    if (settings.guiScale() != null) {
      GuiScaleOverride.hold(settings.guiScale());
    }
    if (isOff(settings.toasts())) {
      minecraft.gui.toastManager().clear();
    }
  }

  private static void restoreOptions(Minecraft minecraft, Set<RenderSettingKey> keys) {
    Options options = minecraft.options;
    boolean optionsChanged = false;
    if (keys.contains(RenderSettingKey.PARTICLES) && particlePreference != null) {
      options.particles().set(particlePreference);
      particlePreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.CLOUDS) && cloudPreference != null) {
      options.cloudStatus().set(cloudPreference);
      cloudPreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.BRIGHTNESS) && brightnessPreference != null) {
      restoreUnlessChangedElsewhere(
          options.gamma(), brightnessPreference, fractionOf(active.brightness()));
      brightnessPreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.RENDER_DISTANCE) && renderDistancePreference != null) {
      restoreUnlessChangedElsewhere(
          options.renderDistance(), renderDistancePreference, active.renderDistance());
      renderDistancePreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.SIMULATION_DISTANCE)
        && simulationDistancePreference != null) {
      restoreUnlessChangedElsewhere(
          options.simulationDistance(), simulationDistancePreference, active.simulationDistance());
      simulationDistancePreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.SOUND_VOLUME) && soundVolumePreference != null) {
      restoreUnlessChangedElsewhere(
          options.getSoundSourceOptionInstance(SoundSource.MASTER),
          soundVolumePreference,
          fractionOf(active.soundVolume()));
      soundVolumePreference = null;
      optionsChanged = true;
    }
    if (keys.contains(RenderSettingKey.GUI_SCALE) && active.guiScale() != null) {
      GuiScaleOverride.hold(null);
    }
    OptionsFileSaver.saveWhenNoOverrideHeld(options, optionsChanged);
  }

  private static <T> T override(OptionInstance<T> option, T preference, T value) {
    T keptPreference = preference == null ? option.get() : preference;
    option.set(value);
    return keptPreference;
  }

  private static <T> void restoreUnlessChangedElsewhere(
      OptionInstance<T> option, T preference, T applied) {
    if (option.get().equals(applied)) {
      option.set(preference);
    }
  }

  private static double fractionOf(int percent) {
    return percent / (double) RenderSettings.MAXIMUM_PERCENT;
  }

  private static List<RenderSettingKey> distancesOutOfRange(
      Options options, RenderSettings settings) {
    List<RenderSettingKey> keys = new ArrayList<>();
    if (settings.renderDistance() != null
        && !accepts(options.renderDistance(), settings.renderDistance())) {
      keys.add(RenderSettingKey.RENDER_DISTANCE);
    }
    if (settings.simulationDistance() != null
        && !accepts(options.simulationDistance(), settings.simulationDistance())) {
      keys.add(RenderSettingKey.SIMULATION_DISTANCE);
    }
    return keys;
  }

  private static boolean accepts(OptionInstance<Integer> option, int value) {
    if (option.values() instanceof OptionInstance.IntRange range) {
      return value >= range.minInclusive() && value <= range.maxInclusive();
    }

    return true;
  }

  private static ParticleStatus particleStatusOf(ParticleLevel particles) {
    return switch (particles) {
      case ALL -> ParticleStatus.ALL;
      case DECREASED -> ParticleStatus.DECREASED;
      case MINIMAL -> ParticleStatus.MINIMAL;
    };
  }

  private static CloudStatus cloudStatusOf(CloudMode clouds) {
    return switch (clouds) {
      case OFF -> CloudStatus.OFF;
      case FAST -> CloudStatus.FAST;
      case FANCY -> CloudStatus.FANCY;
    };
  }

  private static String worldRefusalOf(Minecraft minecraft) {
    if (minecraft.level == null) {
      return NO_WORLD_REASON;
    }

    if (isOnRemoteServer(minecraft)) {
      return REMOTE_SERVER_REASON;
    }

    return null;
  }

  private static boolean isOnRemoteServer(Minecraft minecraft) {
    return minecraft.level != null && minecraft.getSingleplayerServer() == null;
  }

  private static void restoreWorld(Set<RenderSettingKey> keys) {
    Set<RenderSettingKey> worldKeys = EnumSet.noneOf(RenderSettingKey.class);
    keys.stream().filter(RenderSettingKey::world).forEach(worldKeys::add);
    IntegratedServer server = pinnedServer;
    if (worldKeys.isEmpty() || server == null) {
      return;
    }

    server.execute(() -> WorldPins.restore(server, worldKeys));
    if (!active.pinsWorld()) {
      pinnedServer = null;
    }
  }

  private static void dropLeftWorld(Minecraft minecraft) {
    if (pinnedServer == null || minecraft.getSingleplayerServer() == pinnedServer) {
      return;
    }

    pinnedServer = null;
    active = active.without(worldPartOf(active).keys());
    log.info("Dropped the day time and the weather settings of the world that was left.");
  }

  private static RenderSettings worldPartOf(RenderSettings settings) {
    return settings.only(settings.keys().stream().filter(RenderSettingKey::world).toList());
  }

  private static RenderSettingsStatus statusOf(
      Minecraft minecraft, List<RenderSettingRefusal> refusals) {
    Long levelDayTime = null;
    if (minecraft.level != null) {
      levelDayTime = minecraft.level.getOverworldClockTime() % DAY_TICKS;
    }

    return new RenderSettingsStatus(
        active, refusals, levelDayTime, RecipeViewerOverlays.states());
  }
}
