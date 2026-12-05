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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorDefaults;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseGrabPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ControlOverlayMode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToolkitConfigLoaderTest {

  @TempDir Path configDirectory;

  private Path gameConfigDirectory;
  private Path toolkitDirectory;

  private static void assertPinnedByProfile(
      ConfigKey key, Function<RuntimeProfile, String> expectedValue) {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          expectedValue.apply(profile), profile.pinnedValues().get(key), profile.wireName());
    }
  }

  @BeforeEach
  void redirectConfigDirectory() throws IOException {
    this.gameConfigDirectory = Constants.CONFIG_DIR;
    Constants.CONFIG_DIR = this.configDirectory;
    this.toolkitDirectory = ConfigLoader.configDirectory();
    Files.createDirectories(this.toolkitDirectory);
  }

  @AfterEach
  void restoreConfigDirectory() {
    Constants.CONFIG_DIR = this.gameConfigDirectory;
  }

  @Test
  @DisplayName("First start writes the annotated default configuration")
  void firstStartWritesDefaults() throws IOException {
    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.DEFAULT, config);

    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("bind_address=127.0.0.1"));
    Assertions.assertTrue(written.contains("# rate_limit_burst"));
  }

  @Test
  @DisplayName("Values are read from an existing configuration")
  void valuesAreReadFromExistingConfiguration() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            enabled=false
            bind_address=::1
            port=25700
            rate_limit_per_second=5
            rate_limit_burst=9
            allowed_origins=http://localhost:3000, http://127.0.0.1:3000
            """);

    Assertions.assertFalse(config.enabled());
    Assertions.assertEquals("::1", config.bindAddress());
    Assertions.assertEquals(25700, config.port());
    Assertions.assertEquals(5, config.rateLimitPerSecond());
    Assertions.assertEquals(9, config.rateLimitBurst());
    Assertions.assertEquals(
        List.of("http://localhost:3000", "http://127.0.0.1:3000"), config.allowedOrigins());
  }

  @Test
  @DisplayName("localhost binds to 127.0.0.1 instead of whatever the hosts file resolves")
  void localhostBindsToTheLoopbackAddress() throws IOException {
    Assertions.assertEquals(
        ToolkitConfig.LOOPBACK_ADDRESS, this.load("bind_address=LocalHost\n").bindAddress());
  }

  @Test
  @DisplayName("Malformed values fall back to the defaults")
  void malformedValuesFallBackToDefaults() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            enabled=yes
            port=70000
            rate_limit_per_second=-1
            rate_limit_burst=many
            """);

    Assertions.assertEquals(ToolkitConfig.DEFAULT.enabled(), config.enabled());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.port(), config.port());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.rateLimitPerSecond(), config.rateLimitPerSecond());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.rateLimitBurst(), config.rateLimitBurst());
  }

  @Test
  @DisplayName("Remote connections and disabled authentication are refused")
  void remoteAccessIsRefused() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            bind_address=0.0.0.0
            remote_connections=true
            authentication=false
            """);

    Assertions.assertEquals(ToolkitConfig.LOOPBACK_ADDRESS, config.bindAddress());
    Assertions.assertFalse(config.remoteConnections());
    Assertions.assertTrue(config.authentication());
  }

  @Test
  @DisplayName("Multiplayer control is kept as the user set it")
  void multiplayerControlIsKept() throws IOException {
    Assertions.assertTrue(this.load("allow_multiplayer_control=true\n").allowMultiplayerControl());
  }

  @Test
  @DisplayName("The mouse grab policy is read case insensitively")
  void mouseGrabPolicyIsReadCaseInsensitively() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            mouse_grab_policy=NEVER
            """);

    Assertions.assertEquals(MouseGrabPolicy.NEVER, config.mouseGrabPolicy());
  }

  @Test
  @DisplayName("An unknown mouse grab policy falls back to the default")
  void unknownMouseGrabPolicyFallsBackToDefault() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            mouse_grab_policy=sometimes
            """);

    Assertions.assertEquals(MouseGrabPolicy.ATTENDED, config.mouseGrabPolicy());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.mouseGrabPolicy(), config.mouseGrabPolicy());
  }

  @Test
  @DisplayName("A profile replaces the options it owns and writes its values back")
  void profileReplacesTheOptionsItOwns() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=test
            mouse_grab_policy=vanilla
            disable_pause_on_lost_focus=false
            port=25700
            """);

    Assertions.assertEquals(RuntimeProfile.TEST, config.runtimeProfile());
    Assertions.assertEquals(MouseGrabPolicy.NEVER, config.mouseGrabPolicy());
    Assertions.assertTrue(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.INTRO, config.controlOverlay());
    Assertions.assertEquals(25700, config.port());

    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("mouse_grab_policy=never"));
    Assertions.assertTrue(written.contains("disable_pause_on_lost_focus=true"));
  }

  @Test
  @DisplayName("The test profile lowers the volume and mutes the music")
  void testProfileLowersTheSound() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=test
            master_volume_limit_percent=100
            mute_music=false
            """);

    Assertions.assertEquals(10, config.masterVolumeLimitPercent());
    Assertions.assertTrue(config.muteMusic());
  }

  @Test
  @DisplayName("Only the test and benchmark profiles skip the first launch hints")
  void onlyTheTestAndBenchmarkProfilesSkipTheFirstLaunchHints() {
    assertPinnedByProfile(
        ConfigKey.SKIP_FIRST_LAUNCH_HINTS,
        profile ->
            Boolean.toString(
                profile == RuntimeProfile.TEST || profile == RuntimeProfile.BENCHMARK));
  }

  @Test
  @DisplayName("Only the test and benchmark profiles confirm the experimental world warning")
  void onlyTheTestAndBenchmarkProfilesConfirmTheExperimentalWorldWarning() {
    assertPinnedByProfile(
        ConfigKey.CONFIRM_EXPERIMENTAL_WORLD_WARNING,
        profile ->
            Boolean.toString(
                profile == RuntimeProfile.TEST || profile == RuntimeProfile.BENCHMARK));
  }

  @Test
  @DisplayName("Only the test profile moves the window to another virtual desktop")
  void onlyTheTestProfileMovesTheWindowToAnotherDesktop() {
    assertPinnedByProfile(
        ConfigKey.MOVE_WINDOW_TO_OTHER_DESKTOP,
        profile -> Boolean.toString(profile == RuntimeProfile.TEST));
  }

  @Test
  @DisplayName("Only the movie profile shows the pointer")
  void onlyTheMovieProfileShowsThePointer() {
    assertPinnedByProfile(
        ConfigKey.SHOW_POINTER, profile -> Boolean.toString(profile == RuntimeProfile.MOVIE));
  }

  @Test
  @DisplayName("Only the test and movie profiles hide the autosave indicator")
  void onlyTheTestAndMovieProfilesHideTheAutosaveIndicator() {
    assertPinnedByProfile(
        ConfigKey.SHOW_AUTOSAVE_INDICATOR,
        profile ->
            Boolean.toString(profile != RuntimeProfile.TEST && profile != RuntimeProfile.MOVIE));
  }

  @Test
  @DisplayName("Only the movie profile glides the cursor on a natural path by default")
  void onlyTheMovieProfileGlidesTheCursorByDefault() {
    assertPinnedByProfile(
        ConfigKey.CURSOR_GLIDE_TICKS, profile -> profile == RuntimeProfile.MOVIE ? "8" : "0");
    assertPinnedByProfile(
        ConfigKey.CURSOR_PATH,
        profile ->
            (profile == RuntimeProfile.MOVIE ? CursorPath.NATURAL : CursorPath.STRAIGHT)
                .wireName());
  }

  @Test
  @DisplayName("Ignores out of range cursor glide ticks and an unknown cursor path")
  void ignoresInvalidCursorDefaults() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            cursor_glide_ticks=999
            cursor_path=wobbly
            """);

    Assertions.assertEquals(CursorDefaults.NONE, config.cursorDefaults());
  }

  @Test
  @DisplayName("The test profile lowers frame rate, render distance and graphics")
  void testProfileLowersThePerformanceOptions() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=test
            frame_rate_limit=0
            render_distance_limit=0
            reduced_graphics=false
            """);

    Assertions.assertEquals(30, config.frameRateLimit());
    Assertions.assertEquals(4, config.renderDistanceLimit());
    Assertions.assertTrue(config.reducedGraphics());
  }

  @Test
  @DisplayName("The benchmark profile sets render distance 12 and keeps frame rate and graphics")
  void benchmarkProfileSetsTheRenderDistanceOnly() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=benchmark
            frame_rate_limit=30
            render_distance_limit=4
            render_distance=0
            reduced_graphics=true
            """);

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.renderDistanceLimit());
    Assertions.assertEquals(12, config.renderDistance());
    Assertions.assertFalse(config.reducedGraphics());
  }

  @Test
  @DisplayName("A performance limit of 0 stays unchanged and one outside its range falls back")
  void performanceLimitKeepsZeroAndRefusesValuesOutsideItsRange() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            frame_rate_limit=5
            render_distance_limit=0
            """);

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.renderDistanceLimit());

    config =
        this.load(
            """
            runtime_profile=custom
            frame_rate_limit=500
            render_distance_limit=12
            """);

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(12, config.renderDistanceLimit());
  }

  @Test
  @DisplayName("The movie profile keeps the volume and mutes the music")
  void movieProfileOnlyMutesTheMusic() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=movie
            master_volume_limit_percent=10
            """);

    Assertions.assertEquals(
        ToolkitConfig.MAXIMUM_VOLUME_PERCENT, config.masterVolumeLimitPercent());
    Assertions.assertTrue(config.muteMusic());
  }

  @Test
  @DisplayName("A volume limit outside 0 to 100 falls back to the default")
  void volumeLimitOutOfRangeFallsBackToDefault() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            master_volume_limit_percent=150
            """);

    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.masterVolumeLimitPercent(), config.masterVolumeLimitPercent());
  }

  @Test
  @DisplayName("The custom profile leaves every option to the configuration")
  void customProfileKeepsEveryConfiguredOption() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            mouse_grab_policy=vanilla
            disable_pause_on_lost_focus=false
            control_overlay=off
            """);

    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertFalse(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());
  }

  @Test
  @DisplayName("The observer profile leaves the client to the player")
  void observerProfileLeavesTheClientToThePlayer() throws IOException {
    ToolkitConfig config = this.load("runtime_profile=observer\n");

    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertFalse(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());
  }

  @Test
  @DisplayName("An unknown control overlay mode falls back to the default")
  void unknownControlOverlayModeFallsBackToDefault() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=custom
            control_overlay=blinking
            """);

    Assertions.assertEquals(ControlOverlayMode.HINT, config.controlOverlay());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.controlOverlay(), config.controlOverlay());
  }

  @Test
  @DisplayName("A read only client keeps the mouse and the overlay to itself")
  void readOnlyAccessNarrowsTheMouseAndTheOverlay() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=attended
            control_access=none
            """);

    Assertions.assertEquals(ControlAccess.NONE, config.controlAccess());
    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());

    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("control_access=none"));
    Assertions.assertTrue(written.contains("mouse_grab_policy=vanilla"));
    Assertions.assertTrue(written.contains("control_overlay=off"));
  }

  @Test
  @DisplayName("A read only client still keeps an unfocused window alive")
  void readOnlyAccessKeepsTheUnfocusedWindowAlive() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            runtime_profile=test
            control_access=none
            """);

    Assertions.assertTrue(config.disablePauseOnLostFocus());
  }

  @Test
  @DisplayName("Port zero asks the operating system for a free port")
  void portZeroIsKept() throws IOException {
    Assertions.assertEquals(0, this.load("port=0\n").port());
  }

  @Test
  @DisplayName("A window size without its second edge is dropped")
  void halfConfiguredWindowSizeIsDropped() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            window_width=1600
            gui_scale=2
            reset_profile_on_start=true
            """);

    Assertions.assertEquals(ToolkitConfig.WINDOW_SIZE_UNCHANGED, config.windowWidth());
    Assertions.assertEquals(ToolkitConfig.WINDOW_SIZE_UNCHANGED, config.windowHeight());
    Assertions.assertEquals(2, config.guiScale());
    Assertions.assertTrue(config.resetProfileOnStart());
  }

  @Test
  @DisplayName("A gui scale outside the supported range falls back to the default")
  void unsupportedGuiScaleFallsBackToDefault() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            window_width=1600
            window_height=900
            gui_scale=99
            """);

    Assertions.assertEquals(1600, config.windowWidth());
    Assertions.assertEquals(900, config.windowHeight());
    Assertions.assertEquals(ToolkitConfig.GUI_SCALE_UNCHANGED, config.guiScale());
  }

  @Test
  @DisplayName("An unknown control access falls back to the default")
  void unknownControlAccessFallsBackToDefault() throws IOException {
    ToolkitConfig config = this.load("control_access=readonly\n");

    Assertions.assertEquals(ControlAccess.FULL, config.controlAccess());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.controlAccess(), config.controlAccess());
  }

  @Test
  @DisplayName("No profile hands control back to a session")
  void profilesNeverChangeControlAccess() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      Assertions.assertFalse(
          profile.pinnedValues().containsKey(ConfigKey.CONTROL_ACCESS), profile.wireName());
    }
  }

  @Test
  @DisplayName("No profile decides the window of a client")
  void profilesNeverPinTheWindow() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      Assertions.assertFalse(
          profile.pinnedValues().containsKey(ConfigKey.WINDOW_WIDTH), profile.wireName());
      Assertions.assertFalse(
          profile.pinnedValues().containsKey(ConfigKey.WINDOW_HEIGHT), profile.wireName());
      Assertions.assertFalse(
          profile.pinnedValues().containsKey(ConfigKey.GUI_SCALE), profile.wireName());
    }
  }

  @Test
  @DisplayName("An unknown profile falls back to the default")
  void unknownProfileFallsBackToDefault() throws IOException {
    ToolkitConfig config = this.load("runtime_profile=cinematic\n");

    Assertions.assertEquals(RuntimeProfile.ATTENDED, config.runtimeProfile());
    Assertions.assertEquals(ToolkitConfig.DEFAULT, config);
  }

  @Test
  @DisplayName("No profile changes a transport or security option")
  void profilesNeverChangeTransportOrSecurityOptions() {
    Set<ConfigKey> profileOwnedKeys =
        Set.of(
            ConfigKey.MOUSE_GRAB_POLICY,
            ConfigKey.DISABLE_PAUSE_ON_LOST_FOCUS,
            ConfigKey.CONTROL_OVERLAY,
            ConfigKey.MASTER_VOLUME_LIMIT_PERCENT,
            ConfigKey.MUTE_MUSIC,
            ConfigKey.SKIP_FIRST_LAUNCH_HINTS,
            ConfigKey.CONFIRM_EXPERIMENTAL_WORLD_WARNING,
            ConfigKey.FRAME_RATE_LIMIT,
            ConfigKey.RENDER_DISTANCE_LIMIT,
            ConfigKey.RENDER_DISTANCE,
            ConfigKey.REDUCED_GRAPHICS,
            ConfigKey.MOVE_WINDOW_TO_OTHER_DESKTOP,
            ConfigKey.SHOW_POINTER,
            ConfigKey.SHOW_AUTOSAVE_INDICATOR,
            ConfigKey.CURSOR_GLIDE_TICKS,
            ConfigKey.CURSOR_PATH,
            ConfigKey.RECORDING_PRESET);

    for (RuntimeProfile profile : RuntimeProfile.values()) {
      Assertions.assertTrue(
          profileOwnedKeys.containsAll(profile.pinnedValues().keySet()), profile.wireName());
    }
  }

  @Test
  @DisplayName("Sanitizing keeps a loopback configuration untouched")
  void sanitizingKeepsLoopbackConfiguration() {
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT, ToolkitConfigLoader.INSTANCE.sanitize(ToolkitConfig.DEFAULT));
    Assertions.assertEquals(
        "::1",
        ToolkitConfigLoader.INSTANCE
            .sanitize(ToolkitConfig.DEFAULT.with(ConfigKey.BIND_ADDRESS, "::1"))
            .bindAddress());
  }

  @Test
  @DisplayName("Missing options and refused values are written back")
  void missingOptionsAreWrittenBack() throws IOException {
    this.load(
        """
        port=25700
        remote_connections=true
        """);

    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("port=25700"));
    Assertions.assertTrue(written.contains("remote_connections=false"));
    Assertions.assertTrue(written.contains("rate_limit_burst=40"));
  }

  @Test
  @DisplayName("No mod released a command by default")
  void noCommandIsReleasedByDefault() {
    Assertions.assertTrue(ToolkitConfig.DEFAULT.commandAllowlist().isEmpty());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT_COMMAND_BLOCKLIST, ToolkitConfig.DEFAULT.commandBlocklist());
    Assertions.assertTrue(ToolkitConfig.DEFAULT.commandRunEnabled());
  }

  @Test
  @DisplayName("Command lists are read without their slashes and in lower case")
  void commandListsAreReadWithoutSlashesAndInLowerCase() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            command_allowlist=/Gamemode, time , gamemode
            command_blocklist=/STOP
            """);

    Assertions.assertEquals(List.of("gamemode", "time"), config.commandAllowlist());
    Assertions.assertEquals(List.of("stop"), config.commandBlocklist());
  }

  @Test
  @DisplayName("A list entry that carries arguments is ignored")
  void listEntryWithArgumentsIsIgnored() throws IOException {
    ToolkitConfig config =
        this.load(
            """
            command_allowlist=gamemode creative, time
            command_blocklist=ban somebody, stop
            """);

    Assertions.assertEquals(List.of("time"), config.commandAllowlist());
    Assertions.assertEquals(List.of("stop"), config.commandBlocklist());
  }

  @Test
  @DisplayName("The wrapper commands that run another command are refused by default")
  void wrapperCommandsAreRefusedByDefault() {
    Assertions.assertTrue(
        ToolkitConfig.DEFAULT
            .commandBlocklist()
            .containsAll(List.of("datapack", "execute", "function", "schedule")));
  }

  @Test
  @DisplayName("An emptied blocklist is kept as the user set it")
  void emptiedBlocklistIsKept() throws IOException {
    Assertions.assertTrue(this.load("command_blocklist=\n").commandBlocklist().isEmpty());
  }

  @Test
  @DisplayName("The default blocklist is written back with the configuration")
  void defaultBlocklistIsWrittenBack() throws IOException {
    ToolkitConfigLoader.INSTANCE.load();

    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("command_allowlist="));
    Assertions.assertTrue(written.contains("command_blocklist=ban,ban-ip"));
    Assertions.assertTrue(written.contains("# command_blocklist"));
  }

  @Test
  @DisplayName("Empty origin list blocks every browser origin")
  void emptyOriginListBlocksEveryOrigin() {
    Assertions.assertTrue(ToolkitConfig.DEFAULT.allowedOrigins().isEmpty());
    Assertions.assertFalse(ToolkitConfig.DEFAULT.originAllowed("http://localhost:3000"));
  }

  @Test
  @DisplayName("A companion rate is read as written")
  void companionRateIsRead() throws IOException {
    Assertions.assertEquals(
        12, this.load("companion_feed_max_rate_per_second=12\n").companionFeedMaxRatePerSecond());
  }

  @Test
  @DisplayName("A setting the toolkit does not know survives the rewrite for an add-on")
  void unknownSettingSurvivesRewrite() throws IOException {
    ToolkitConfig config = this.load("obs_websocket_url=ws://127.0.0.1:4455\n");

    Assertions.assertEquals("ws://127.0.0.1:4455", config.property("obs_websocket_url"));
    String written = this.writtenConfiguration();
    Assertions.assertTrue(written.contains("obs_websocket_url="), written);
    Assertions.assertEquals(
        "ws://127.0.0.1:4455", ToolkitConfigLoader.INSTANCE.load().property("obs_websocket_url"));
  }

  @Test
  @DisplayName("A companion rate above the cap falls back to the default")
  void companionRateAboveCapFallsBackToDefault() throws IOException {
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.companionFeedMaxRatePerSecond(),
        this.load("companion_feed_max_rate_per_second=200\n").companionFeedMaxRatePerSecond());
  }

  private ToolkitConfig load(String content) throws IOException {
    Files.writeString(
        this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
        content,
        StandardCharsets.UTF_8);
    return ToolkitConfigLoader.INSTANCE.load();
  }

  private String writtenConfiguration() throws IOException {
    return Files.readString(
        this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
  }
}
