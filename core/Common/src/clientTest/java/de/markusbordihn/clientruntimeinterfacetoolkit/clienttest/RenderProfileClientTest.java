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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.HudVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Presentation;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateWorldGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RenderProfileClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_PRESET = "preset";
  private static final String PARAMETER_DAY_TIME = "dayTime";
  private static final String PARAMETER_WEATHER = "weather";
  private static final String PARAMETER_SPACE = "space";
  private static final String PARAMETER_TRANSFER = "transfer";
  private static final String PARAMETER_FORMAT = "format";
  private static final String PARAMETER_MODE = "mode";
  private static final String PARAMETER_YAW = "yaw";
  private static final String PARAMETER_PITCH = "pitch";
  private static final String PARAMETER_HUD = "hud";
  private static final String PARAMETER_PERSPECTIVE = "perspective";
  private static final String PARAMETER_CROSSHAIR = "crosshair";
  private static final String PARAMETER_CHAT = "chat";
  private static final String PARAMETER_CLOUDS = "clouds";
  private static final String PARAMETER_FOV = "fov";
  private static final String PARAMETER_KEYS = "keys";
  private static final String PARAMETER_GUI_SCALE = "guiScale";
  private static final long FIELD_OF_VIEW_DEGREES = 70L;
  private static final double SKY_YAW_DEGREES = 0.0d;
  private static final double SKY_PITCH_DEGREES = -90.0d;
  private static final long NOON = 6000L;
  private static final long MIDNIGHT = 18000L;
  private static final long DAY_TIME_BEYOND_A_DAY = 24000L;
  private static final long BETWEEN_CAPTURE_TICKS = 40L;
  private static final long RESTORE_SETTLE_TICKS = 20L;
  private static final long RUNNING_CLOCK_TICKS = 40L;
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration TRANSIENT_OVERLAY_TIMEOUT = Duration.ofSeconds(90);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(30);

  private static Parameters preset(RenderProfilePreset renderProfilePreset) {
    return Parameters.of(PARAMETER_PRESET, renderProfilePreset.wireName());
  }

  private static Parameters frozenScene(long dayTime) {
    return preset(RenderProfilePreset.DETERMINISTIC)
        .with(PARAMETER_DAY_TIME, dayTime)
        .with(PARAMETER_WEATHER, WeatherKind.CLEAR.wireName());
  }

  private static RenderProfile applyProfile(Parameters parameters) {
    return CLIENT.render().profile(parameters).profile();
  }

  private static CommandFailedException refusedProfile(Parameters parameters) {
    return Assertions.assertThrows(
        CommandFailedException.class, () -> CLIENT.render().profile(parameters));
  }

  private static void lookAtTheSkyWhereNoMobWalksThroughTheFrame() {
    CLIENT
        .camera()
        .look(
            Parameters.of(PARAMETER_MODE, MoveMode.ABSOLUTE.wireName())
                .with(PARAMETER_YAW, SKY_YAW_DEGREES)
                .with(PARAMETER_PITCH, SKY_PITCH_DEGREES));
  }

  private static RenderSettings applySettings(Parameters parameters) {
    return CLIENT.render().settingsSet(parameters).settings();
  }

  private static CommandFailedException refusedSettings(Parameters parameters) {
    return Assertions.assertThrows(
        CommandFailedException.class, () -> CLIENT.render().settingsSet(parameters));
  }

  private static Screenshot settledCapture() {
    lastDifferingCaptures()
        .ifPresent(
            differing ->
                Assertions.fail(
                    "The frozen scene never settled, compare "
                        + save(differing.previous(), "unsettled-first")
                        + " and "
                        + save(differing.current(), "unsettled-second")));

    return capture();
  }

  private static Optional<CapturePair> lastDifferingCaptures() {
    long deadlineNanos = System.nanoTime() + TRANSIENT_OVERLAY_TIMEOUT.toNanos();
    Screenshot previous = capture();
    CapturePair differing;
    do {
      waitTicks(BETWEEN_CAPTURE_TICKS);
      Screenshot current = capture();
      if (Arrays.equals(previous.imageBytes(), current.imageBytes())) {
        return Optional.empty();
      }

      differing = new CapturePair(previous, current);
      previous = current;
    } while (System.nanoTime() < deadlineNanos);

    return Optional.of(differing);
  }

  private static Screenshot capture() {
    return CLIENT.screenshot(
        Parameters.of(PARAMETER_SPACE, CoordinateSpace.GUI.wireName())
            .with(PARAMETER_TRANSFER, ImageTransfer.BINARY.wireName())
            .with(PARAMETER_FORMAT, ImageFormat.PNG.wireName()));
  }

  private static Path save(Screenshot screenshot, String name) {
    return screenshot.writeTo(
        CLIENT.screenshotDirectory().resolve("render-profile-" + name + "." + screenshot.format()));
  }

  private static World world() {
    StateWorldGetResult state = CLIENT.state().worldGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.world().orElseThrow();
  }

  private static long guiScale() {
    return CLIENT.state().screenGet().window().guiScale();
  }

  private static Presentation presentation() {
    return CLIENT.state().screenGet().presentation();
  }

  private static void waitTicks(long ticks) {
    CLIENT.await(OBSERVATION_TIMEOUT, Until.ticksElapsed(ticks));
  }

  private static void awaitScenarioWorld() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  @AfterEach
  void leaveTheClientOnTheVanillaProfile() {
    applyProfile(preset(RenderProfilePreset.VANILLA));
    Parameters sessionRenderSettings = CLIENT.sessionSetup().renderSettings();
    if (!sessionRenderSettings.isEmpty()) {
      applySettings(sessionRenderSettings);
    }
  }

  @Test
  @DisplayName("The end of a session puts back the GUI scale it set")
  void endOfASessionPutsBackItsGuiScale() {
    long originalGuiScale = guiScale();
    long otherGuiScale = originalGuiScale == 1L ? 2L : 1L;

    try (GameClient setter = CLIENT.openSession()) {
      setter.render().settingsSet(Parameters.of().with(PARAMETER_GUI_SCALE, otherGuiScale));
      CLIENT.awaitValue(
          "GUI scale " + otherGuiScale,
          RenderProfileClientTest::guiScale,
          scale -> scale == otherGuiScale,
          OBSERVATION_TIMEOUT);
    }

    CLIENT.awaitValue(
        "GUI scale back at " + originalGuiScale,
        RenderProfileClientTest::guiScale,
        scale -> scale == originalGuiScale,
        OBSERVATION_TIMEOUT);
  }

  @Test
  @DisplayName("The deterministic profile pins the particles, the clouds, the toasts and the fog")
  void deterministicProfilePinsParticlesCloudsToastsAndFog() {
    RenderProfile profile = applyProfile(preset(RenderProfilePreset.DETERMINISTIC));

    Assertions.assertEquals(RenderProfilePreset.DETERMINISTIC.wireName(), profile.preset());
    Assertions.assertTrue(profile.particlesMinimal(), profile.toString());
    Assertions.assertTrue(profile.cloudsOff(), profile.toString());
    Assertions.assertTrue(profile.toastsOff(), profile.toString());
    Assertions.assertTrue(profile.fogOff(), profile.toString());
    Assertions.assertEquals(
        Optional.of(WeatherKind.CLEAR.wireName()), profile.weather(), profile.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Two captures of a frozen scene carry the same bytes")
  void twoCapturesOfAFrozenSceneCarryTheSameBytes() {
    awaitScenarioWorld();

    RenderProfile profile = applyProfile(frozenScene(NOON));
    Assertions.assertTrue(profile.worldApplied(), profile.toString());

    lookAtTheSkyWhereNoMobWalksThroughTheFrame();

    lastDifferingCaptures()
        .ifPresent(
            differing ->
                Assertions.fail(
                    "The frozen scene never repeated byte for byte within "
                        + TRANSIENT_OVERLAY_TIMEOUT.toSeconds()
                        + " seconds, two captures "
                        + BETWEEN_CAPTURE_TICKS
                        + " ticks apart carry "
                        + differing.previous().imageBytes().length
                        + " against "
                        + differing.current().imageBytes().length
                        + " bytes, compare "
                        + save(differing.previous(), "first")
                        + " and "
                        + save(differing.current(), "second")));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The requested day time and weather reach the world")
  void requestedDayTimeAndWeatherReachTheWorld() {
    awaitScenarioWorld();

    RenderProfile profile = applyProfile(frozenScene(MIDNIGHT));
    Assertions.assertEquals(Optional.of(MIDNIGHT), profile.dayTime(), profile.toString());

    CLIENT.await(OBSERVATION_TIMEOUT, Until.dayTimeWithin(MIDNIGHT, MIDNIGHT));

    World world = world();
    Assertions.assertEquals(MIDNIGHT, world.dayTime(), world.toString());
    Assertions.assertFalse(world.raining(), world.toString());
    Assertions.assertFalse(world.thundering(), world.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The vanilla preset lets the clock run again")
  void vanillaPresetLetsTheClockRunAgain() {
    awaitScenarioWorld();
    applyProfile(frozenScene(NOON));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.dayTimeWithin(NOON, NOON));

    RenderProfile profile = applyProfile(preset(RenderProfilePreset.VANILLA));
    Assertions.assertEquals(RenderProfilePreset.VANILLA.wireName(), profile.preset());
    Assertions.assertFalse(profile.particlesMinimal(), profile.toString());

    waitTicks(RESTORE_SETTLE_TICKS);

    long thawedDayTime = world().dayTime();
    waitTicks(RUNNING_CLOCK_TICKS);

    long runningDayTime = world().dayTime();
    Assertions.assertTrue(
        runningDayTime > thawedDayTime,
        "The day time stayed at " + runningDayTime + " although the vanilla preset was applied.");
  }

  @Test
  @DisplayName("A hidden HUD and a back perspective are reported and undone by the vanilla preset")
  void hiddenHudAndBackPerspectiveAreReportedAndUndone() {
    Presentation before = presentation();

    RenderProfile profile =
        applyProfile(
            preset(RenderProfilePreset.DETERMINISTIC)
                .with(PARAMETER_HUD, HudVisibility.HIDDEN.wireName())
                .with(PARAMETER_PERSPECTIVE, CameraPerspective.BACK.wireName()));
    Assertions.assertEquals(
        Optional.of(HudVisibility.HIDDEN.wireName()), profile.hud(), profile.toString());
    Assertions.assertEquals(
        Optional.of(CameraPerspective.BACK.wireName()), profile.perspective(), profile.toString());
    Assertions.assertEquals(
        new Presentation(HudVisibility.HIDDEN.wireName(), CameraPerspective.BACK.wireName()),
        presentation());

    applyProfile(preset(RenderProfilePreset.VANILLA));
    Assertions.assertEquals(before, presentation());
  }

  @Test
  @DisplayName("A day time beyond a day and a day time with the vanilla preset are refused")
  void unusableDayTimesAreRefused() {
    Parameters beyondADayParameters =
        preset(RenderProfilePreset.DETERMINISTIC).with(PARAMETER_DAY_TIME, DAY_TIME_BEYOND_A_DAY);
    CommandFailedException beyondADay = refusedProfile(beyondADayParameters);
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), beyondADay.errorCode(), beyondADay.getMessage());

    CommandFailedException withVanilla =
        refusedProfile(preset(RenderProfilePreset.VANILLA).with(PARAMETER_DAY_TIME, NOON));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS),
        withVanilla.errorCode(),
        withVanilla.getMessage());
  }

  @Test
  @DisplayName("Render settings change only the named values and the vanilla preset resets them")
  void renderSettingsChangeOnlyNamedValues() {
    applyProfile(preset(RenderProfilePreset.DETERMINISTIC));

    RenderSettings settings =
        applySettings(
            Parameters.of()
                .with(PARAMETER_CHAT, false)
                .with(PARAMETER_CLOUDS, CloudMode.FAST.wireName()));
    Assertions.assertEquals(Optional.of(false), settings.chat(), settings.toString());
    Assertions.assertEquals(
        Optional.of(CloudMode.FAST.wireName()), settings.clouds(), settings.toString());
    Assertions.assertEquals(
        Optional.of(ParticleLevel.MINIMAL.wireName()), settings.particles(), settings.toString());
    Assertions.assertEquals(Optional.empty(), settings.gui(), settings.toString());
    Assertions.assertEquals(settings, CLIENT.render().settingsGet().settings());

    applyProfile(preset(RenderProfilePreset.VANILLA));
    RenderSettings reset = CLIENT.render().settingsGet().settings();
    Assertions.assertEquals(Optional.empty(), reset.chat(), reset.toString());
    Assertions.assertEquals(Optional.empty(), reset.particles(), reset.toString());
  }

  @Test
  @DisplayName("Render settings refuse a field of view and a day time beyond a day")
  void renderSettingsRefuseFieldOfViewAndDayTimeBeyondADay() {
    CommandFailedException fieldOfView =
        refusedSettings(Parameters.of().with(PARAMETER_FOV, FIELD_OF_VIEW_DEGREES));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS),
        fieldOfView.errorCode(),
        fieldOfView.getMessage());

    CommandFailedException beyondADay =
        refusedSettings(Parameters.of().with(PARAMETER_DAY_TIME, DAY_TIME_BEYOND_A_DAY));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), beyondADay.errorCode(), beyondADay.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Hiding the HUD and the crosshair changes the frame and the reset brings it back")
  void hidingHudAndCrosshairChangesTheFrameAndResetBringsItBack() {
    awaitScenarioWorld();
    applyProfile(frozenScene(NOON));
    lookAtTheSkyWhereNoMobWalksThroughTheFrame();
    Presentation before = presentation();
    Screenshot shown = settledCapture();

    RenderSettings hidden =
        applySettings(Parameters.of().with(PARAMETER_HUD, false).with(PARAMETER_CROSSHAIR, false));
    Assertions.assertEquals(Optional.empty(), hidden.gui(), hidden.toString());
    Assertions.assertEquals(before, presentation());
    Screenshot withoutHud = settledCapture();
    Assertions.assertFalse(
        Arrays.equals(shown.imageBytes(), withoutHud.imageBytes()),
        "The frame did not change after hiding the HUD, see " + save(withoutHud, "without-hud"));

    CLIENT
        .render()
        .settingsReset(Parameters.of().withStrings(PARAMETER_KEYS, List.of("hud", "crosshair")));
    Screenshot restored = settledCapture();
    Assertions.assertArrayEquals(
        shown.imageBytes(),
        restored.imageBytes(),
        "The reset did not bring the HUD back, compare "
            + save(shown, "with-hud")
            + " and "
            + save(restored, "restored-hud"));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Hiding only the crosshair changes the frame while the HUD stays shown")
  void hidingOnlyTheCrosshairChangesTheFrame() {
    awaitScenarioWorld();
    applyProfile(frozenScene(NOON));
    lookAtTheSkyWhereNoMobWalksThroughTheFrame();
    Screenshot shown = settledCapture();

    RenderSettings hidden = applySettings(Parameters.of().with(PARAMETER_CROSSHAIR, false));
    Assertions.assertEquals(Optional.of(false), hidden.crosshair(), hidden.toString());
    Assertions.assertEquals(Optional.empty(), hidden.hud(), hidden.toString());
    Screenshot withoutCrosshair = settledCapture();
    Assertions.assertFalse(
        Arrays.equals(shown.imageBytes(), withoutCrosshair.imageBytes()),
        "The frame did not change after hiding the crosshair, see "
            + save(withoutCrosshair, "without-crosshair"));

    CLIENT
        .render()
        .settingsReset(Parameters.of().withStrings(PARAMETER_KEYS, List.of("crosshair")));
    Screenshot restored = settledCapture();
    Assertions.assertArrayEquals(
        shown.imageBytes(),
        restored.imageBytes(),
        "The reset did not bring the crosshair back, compare "
            + save(shown, "with-crosshair")
            + " and "
            + save(restored, "restored-crosshair"));
  }

  private record CapturePair(Screenshot previous, Screenshot current) {}
}
