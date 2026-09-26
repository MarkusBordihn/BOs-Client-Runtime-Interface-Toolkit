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
    return new RenderProfile(
        this.preset,
        dayTime,
        this.weather,
        this.hud,
        this.perspective,
        this.particlesMinimal,
        this.cloudsOff,
        this.toastsOff,
        this.fogOff);
  }

  public RenderProfile withWeather(WeatherKind weather) {
    return new RenderProfile(
        this.preset,
        this.dayTime,
        weather,
        this.hud,
        this.perspective,
        this.particlesMinimal,
        this.cloudsOff,
        this.toastsOff,
        this.fogOff);
  }

  public RenderProfile withHud(HudVisibility hud) {
    return new RenderProfile(
        this.preset,
        this.dayTime,
        this.weather,
        hud,
        this.perspective,
        this.particlesMinimal,
        this.cloudsOff,
        this.toastsOff,
        this.fogOff);
  }

  public RenderProfile withPerspective(CameraPerspective perspective) {
    return new RenderProfile(
        this.preset,
        this.dayTime,
        this.weather,
        this.hud,
        perspective,
        this.particlesMinimal,
        this.cloudsOff,
        this.toastsOff,
        this.fogOff);
  }

  public boolean deterministic() {
    return this.preset == RenderProfilePreset.DETERMINISTIC;
  }
}
