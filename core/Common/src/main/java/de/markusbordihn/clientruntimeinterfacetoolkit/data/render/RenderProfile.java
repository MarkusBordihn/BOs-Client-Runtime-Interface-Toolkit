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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.render;

import java.util.Objects;

public record RenderProfile(
    RenderProfilePreset preset,
    Long dayTime,
    WeatherKind weather,
    HudVisibility hud,
    CameraPerspective perspective,
    boolean particlesMinimal,
    boolean cloudsOff,
    boolean toastsOff,
    boolean fogOff) {

  public static final long MINIMUM_DAY_TIME = 0L;
  public static final long MAXIMUM_DAY_TIME = 23999L;

  public static final RenderProfile VANILLA =
      new RenderProfile(
          RenderProfilePreset.VANILLA, null, null, null, null, false, false, false, false);
  public static final RenderProfile DETERMINISTIC =
      new RenderProfile(
          RenderProfilePreset.DETERMINISTIC,
          null,
          WeatherKind.CLEAR,
          null,
          null,
          true,
          true,
          true,
          true);

  public RenderProfile {
    Objects.requireNonNull(preset, "preset");
    requireDayTimeInRange(dayTime);
  }

  static void requireDayTimeInRange(Long dayTime) {
    if (dayTime != null && (dayTime < MINIMUM_DAY_TIME || dayTime > MAXIMUM_DAY_TIME)) {
      throw new IllegalArgumentException(
          "The day time must be between "
              + MINIMUM_DAY_TIME
              + " and "
              + MAXIMUM_DAY_TIME
              + " but was "
              + dayTime
              + ".");
    }
  }

  public static RenderProfile of(RenderProfilePreset preset) {
    if (preset == RenderProfilePreset.VANILLA) {
      return VANILLA;
    }

    return DETERMINISTIC;
  }

  public RenderProfile withDayTime(Long dayTime) {
    return this.withOverrides(dayTime, this.weather, this.hud, this.perspective);
  }

  public RenderProfile withWeather(WeatherKind weather) {
    return this.withOverrides(this.dayTime, weather, this.hud, this.perspective);
  }

  public RenderProfile withHud(HudVisibility hud) {
    return this.withOverrides(this.dayTime, this.weather, hud, this.perspective);
  }

  public RenderProfile withPerspective(CameraPerspective perspective) {
    return this.withOverrides(this.dayTime, this.weather, this.hud, perspective);
  }

  private RenderProfile withOverrides(
      Long dayTime, WeatherKind weather, HudVisibility hud, CameraPerspective perspective) {
    return new RenderProfile(
        this.preset,
        dayTime,
        weather,
        hud,
        perspective,
        this.particlesMinimal,
        this.cloudsOff,
        this.toastsOff,
        this.fogOff);
  }

  public boolean deterministic() {
    return this.preset == RenderProfilePreset.DETERMINISTIC;
  }

  public RenderSettings settings() {
    if (!this.deterministic()) {
      return RenderSettings.EMPTY;
    }

    RenderSettings settings =
        RenderSettings.EMPTY
            .withDayTime(this.dayTime)
            .withDaylightCycle(false)
            .withWeather(this.weather)
            .withWeatherCycle(false)
            .withPerspective(this.perspective);
    if (this.hud != null) {
      settings = settings.withGui(!this.hud.hidden());
    }
    if (this.particlesMinimal) {
      settings = settings.withParticles(ParticleLevel.MINIMAL);
    }
    if (this.cloudsOff) {
      settings = settings.withClouds(CloudMode.OFF);
    }
    if (this.toastsOff) {
      settings = settings.withToasts(false);
    }
    if (this.fogOff) {
      settings = settings.withFog(false);
    }

    return settings;
  }
}
