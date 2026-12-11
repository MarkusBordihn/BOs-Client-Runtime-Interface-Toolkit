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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record SessionSetup(
    Optional<WorldSetup> world,
    Optional<Parameters> renderProfile,
    Parameters renderSettings,
    Optional<WindowState> window,
    boolean resetsBetweenTests,
    boolean recordsRunEvidence,
    int commandSettleTicks,
    Optional<List<String>> screenshotLayoutChecks,
    ScreenshotOptions screenshotOptions) {

  public static final int DEFAULT_COMMAND_SETTLE_TICKS = 5;
  private static final String RENDER_SETTING_DAY_TIME = "dayTime";
  private static final String RENDER_SETTING_DAYLIGHT_CYCLE = "daylightCycle";
  private static final String RENDER_SETTING_WEATHER = "weather";
  private static final String RENDER_SETTING_WEATHER_CYCLE = "weatherCycle";
  private static final List<String> WORLD_RENDER_SETTINGS =
      List.of(
          RENDER_SETTING_DAY_TIME,
          RENDER_SETTING_DAYLIGHT_CYCLE,
          RENDER_SETTING_WEATHER,
          RENDER_SETTING_WEATHER_CYCLE);
  private static final long NOON_DAY_TIME = 6000L;
  private static final String CLEAR_WEATHER = "clear";
  public static final Parameters DEFAULT_RENDER_SETTINGS =
      Parameters.of()
          .with("chat", false)
          .with("toasts", false)
          .with(RENDER_SETTING_DAY_TIME, NOON_DAY_TIME)
          .with(RENDER_SETTING_DAYLIGHT_CYCLE, false)
          .with(RENDER_SETTING_WEATHER, CLEAR_WEATHER)
          .with(RENDER_SETTING_WEATHER_CYCLE, false)
          .with("recipeViewer", false);
  public static final SessionSetup DEFAULT =
      new SessionSetup(
          Optional.empty(),
          Optional.empty(),
          DEFAULT_RENDER_SETTINGS,
          Optional.empty(),
          true,
          true,
          DEFAULT_COMMAND_SETTLE_TICKS,
          Optional.empty(),
          ScreenshotOptions.DEFAULT);
  private static final List<String> RENDER_PROFILE_WORLD_SETTINGS =
      List.of(RENDER_SETTING_DAY_TIME, RENDER_SETTING_WEATHER);

  public SessionSetup {
    Objects.requireNonNull(world, "world");
    Objects.requireNonNull(renderProfile, "renderProfile");
    Objects.requireNonNull(renderSettings, "renderSettings");
    Objects.requireNonNull(window, "window");
    Objects.requireNonNull(screenshotOptions, "screenshotOptions");
    screenshotLayoutChecks = screenshotLayoutChecks.map(List::copyOf);
    if (commandSettleTicks < 0) {
      throw new IllegalArgumentException("A command settles after zero or more ticks.");
    }
  }

  public SessionSetup withWorld(WorldSetup world) {
    return new SessionSetup(
        Optional.of(world),
        this.renderProfile,
        this.renderSettings,
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withRenderProfile(Parameters renderProfile) {
    return new SessionSetup(
        this.world,
        Optional.of(renderProfile),
        this.renderSettings.withAll(renderProfile.only(RENDER_PROFILE_WORLD_SETTINGS)),
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public Parameters worldRenderSettings() {
    return this.renderSettings.only(WORLD_RENDER_SETTINGS);
  }

  public SessionSetup withRenderSettings(Parameters renderSettings) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        renderSettings,
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withWindow(WindowState window) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        Optional.of(window),
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withResetsBetweenTests(boolean resetsBetweenTests) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        this.window,
        resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withRecordsRunEvidence(boolean recordsRunEvidence) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        this.window,
        this.resetsBetweenTests,
        recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withCommandSettleTicks(int commandSettleTicks) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        commandSettleTicks,
        this.screenshotLayoutChecks,
        this.screenshotOptions);
  }

  public SessionSetup withScreenshotLayoutChecks(List<String> screenshotLayoutChecks) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        Optional.of(screenshotLayoutChecks),
        this.screenshotOptions);
  }

  public SessionSetup withScreenshotOptions(ScreenshotOptions screenshotOptions) {
    return new SessionSetup(
        this.world,
        this.renderProfile,
        this.renderSettings,
        this.window,
        this.resetsBetweenTests,
        this.recordsRunEvidence,
        this.commandSettleTicks,
        this.screenshotLayoutChecks,
        screenshotOptions);
  }
}
