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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.PerformanceLimit;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class PerformanceLimitGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  // Options.simulationDistance rejects values below 5.
  private static final int MINIMUM_SIMULATION_DISTANCE = 5;

  private static boolean limiting;
  private static Integer frameRatePreference;
  private static Integer renderDistancePreference;
  private static Integer simulationDistancePreference;
  private static GraphicsPreset graphicsPresetPreference;
  private static Boolean improvedTransparencyPreference;
  private static Boolean cutoutLeavesPreference;
  private static CloudStatus cloudStatusPreference;
  private static Boolean entityShadowsPreference;

  private PerformanceLimitGuard() {}

  public static void apply(PerformanceLimit performanceLimit, boolean engaged) {
    if (engaged && !performanceLimit.changesNothing()) {
      limit(performanceLimit);
      return;
    }

    restore();
  }

  public static void restore() {
    if (!limiting) {
      return;
    }

    limiting = false;
    if (!remembersAnyPreference()) {
      return;
    }

    Options options = Minecraft.getInstance().options;
    restorePreference(options.framerateLimit(), frameRatePreference);
    restorePreference(options.renderDistance(), renderDistancePreference);
    restorePreference(options.simulationDistance(), simulationDistancePreference);
    restorePreference(options.improvedTransparency(), improvedTransparencyPreference);
    restorePreference(options.cutoutLeaves(), cutoutLeavesPreference);
    restorePreference(options.cloudStatus(), cloudStatusPreference);
    restorePreference(options.entityShadows(), entityShadowsPreference);
    // Changing any option a preset covers switches the preset to CUSTOM since 1.21.11.
    if (graphicsPresetPreference != GraphicsPreset.CUSTOM) {
      restorePreference(options.graphicsPreset(), graphicsPresetPreference);
    }
    log.info(
        "Restored frame rate {}, render distance {}, simulation distance {} and graphics {}.",
        options.framerateLimit().get(),
        options.renderDistance().get(),
        options.simulationDistance().get(),
        options.graphicsPreset().get());
    frameRatePreference = null;
    renderDistancePreference = null;
    simulationDistancePreference = null;
    graphicsPresetPreference = null;
    improvedTransparencyPreference = null;
    cutoutLeavesPreference = null;
    cloudStatusPreference = null;
    entityShadowsPreference = null;
    OptionsFileSaver.saveWhenNoOverrideHeld(options, true);
  }

  static boolean holdsOptions() {
    return limiting && remembersAnyPreference();
  }

  private static void limit(PerformanceLimit performanceLimit) {
    if (limiting) {
      return;
    }

    limiting = true;
    Options options = Minecraft.getInstance().options;
    graphicsPresetPreference = options.graphicsPreset().get();
    if (performanceLimit.limitsFrameRate()) {
      frameRatePreference = lower(options.framerateLimit(), performanceLimit.frameRateLimit());
    }
    if (performanceLimit.setsRenderDistance()) {
      int renderDistance = performanceLimit.renderDistance();
      renderDistancePreference = replace(options.renderDistance(), renderDistance);
      simulationDistancePreference =
          replace(
              options.simulationDistance(), Math.max(MINIMUM_SIMULATION_DISTANCE, renderDistance));
    } else if (performanceLimit.limitsRenderDistance()) {
      int renderDistanceLimit = performanceLimit.renderDistanceLimit();
      renderDistancePreference = lower(options.renderDistance(), renderDistanceLimit);
      simulationDistancePreference =
          lower(
              options.simulationDistance(),
              Math.max(MINIMUM_SIMULATION_DISTANCE, renderDistanceLimit));
    }
    if (performanceLimit.reducedGraphics()) {
      improvedTransparencyPreference = replace(options.improvedTransparency(), false);
      cutoutLeavesPreference = replace(options.cutoutLeaves(), false);
      cloudStatusPreference = replace(options.cloudStatus(), CloudStatus.OFF);
      entityShadowsPreference = replace(options.entityShadows(), false);
    }
    if (remembersAnyPreference()) {
      log.info(
          "Set frame rate to {}, render distance to {}, simulation distance to {} and graphics"
              + " to {}, while the toolkit drives this client.",
          options.framerateLimit().get(),
          options.renderDistance().get(),
          options.simulationDistance().get(),
          options.graphicsPreset().get());
    }
  }

  private static Integer lower(OptionInstance<Integer> option, int limit) {
    if (option.get() <= limit) {
      return null;
    }

    return replace(option, limit);
  }

  private static <T> T replace(OptionInstance<T> option, T value) {
    T preference = option.get();
    if (preference.equals(value)) {
      return null;
    }

    option.set(value);
    return preference;
  }

  private static <T> void restorePreference(OptionInstance<T> option, T preference) {
    if (preference != null) {
      option.set(preference);
    }
  }

  private static boolean remembersAnyPreference() {
    return frameRatePreference != null
        || renderDistancePreference != null
        || simulationDistancePreference != null
        || improvedTransparencyPreference != null
        || cutoutLeavesPreference != null
        || cloudStatusPreference != null
        || entityShadowsPreference != null;
  }
}
