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

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("bind_address=127.0.0.1"));
    Assertions.assertTrue(written.contains("# rate_limit_burst"));
  }

  @Test
  @DisplayName("Values are read from an existing configuration")
  void valuesAreReadFromExistingConfiguration() throws IOException {
    this.writeConfiguration(
        """
        enabled=false
        bind_address=::1
        port=25700
        rate_limit_per_second=5
        rate_limit_burst=9
        allowed_origins=http://localhost:3000, http://127.0.0.1:3000
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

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
    this.writeConfiguration("bind_address=LocalHost\n");

    Assertions.assertEquals(
        ToolkitConfig.LOOPBACK_ADDRESS, ToolkitConfigLoader.INSTANCE.load().bindAddress());
  }

  @Test
  @DisplayName("Malformed values fall back to the defaults")
  void malformedValuesFallBackToDefaults() throws IOException {
    this.writeConfiguration(
        """
        enabled=yes
        port=70000
        rate_limit_per_second=-1
        rate_limit_burst=many
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.DEFAULT.enabled(), config.enabled());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.port(), config.port());
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.rateLimitPerSecond(), config.rateLimitPerSecond());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.rateLimitBurst(), config.rateLimitBurst());
  }

  @Test
  @DisplayName("Remote connections and disabled authentication are refused")
  void remoteAccessIsRefused() throws IOException {
    this.writeConfiguration(
        """
        bind_address=0.0.0.0
        remote_connections=true
        authentication=false
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.LOOPBACK_ADDRESS, config.bindAddress());
    Assertions.assertFalse(config.remoteConnections());
    Assertions.assertTrue(config.authentication());
  }

  @Test
  @DisplayName("Multiplayer control is kept as the user set it")
  void multiplayerControlIsKept() throws IOException {
    this.writeConfiguration(
        """
        allow_multiplayer_control=true
        """);

    Assertions.assertTrue(ToolkitConfigLoader.INSTANCE.load().allowMultiplayerControl());
  }

  @Test
  @DisplayName("The mouse grab policy is read case insensitively")
  void mouseGrabPolicyIsReadCaseInsensitively() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        mouse_grab_policy=NEVER
        """);

    Assertions.assertEquals(
        MouseGrabPolicy.NEVER, ToolkitConfigLoader.INSTANCE.load().mouseGrabPolicy());
  }

  @Test
  @DisplayName("An unknown mouse grab policy falls back to the default")
  void unknownMouseGrabPolicyFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        mouse_grab_policy=sometimes
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(MouseGrabPolicy.ATTENDED, config.mouseGrabPolicy());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.mouseGrabPolicy(), config.mouseGrabPolicy());
  }

  @Test
  @DisplayName("A profile replaces the options it owns and writes its values back")
  void profileReplacesTheOptionsItOwns() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=test
        mouse_grab_policy=vanilla
        disable_pause_on_lost_focus=false
        port=25700
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(RuntimeProfile.TEST, config.runtimeProfile());
    Assertions.assertEquals(MouseGrabPolicy.NEVER, config.mouseGrabPolicy());
    Assertions.assertTrue(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.INTRO, config.controlOverlay());
    Assertions.assertEquals(25700, config.port());

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("mouse_grab_policy=never"));
    Assertions.assertTrue(written.contains("disable_pause_on_lost_focus=true"));
  }

  @Test
  @DisplayName("The test profile lowers the volume and mutes the music")
  void testProfileLowersTheSound() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=test
        master_volume_limit_percent=100
        mute_music=false
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(10, config.masterVolumeLimitPercent());
    Assertions.assertTrue(config.muteMusic());
  }

  @Test
  @DisplayName("Only the test and benchmark profiles skip the first launch hints")
  void onlyTheTestAndBenchmarkProfilesSkipTheFirstLaunchHints() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          Boolean.toString(
              profile == RuntimeProfile.TEST || profile == RuntimeProfile.BENCHMARK),
          profile.pinnedValues().get(ConfigKey.SKIP_FIRST_LAUNCH_HINTS),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Only the test and benchmark profiles confirm the experimental world warning")
  void onlyTheTestAndBenchmarkProfilesConfirmTheExperimentalWorldWarning() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          Boolean.toString(
              profile == RuntimeProfile.TEST || profile == RuntimeProfile.BENCHMARK),
          profile.pinnedValues().get(ConfigKey.CONFIRM_EXPERIMENTAL_WORLD_WARNING),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Only the test profile moves the window to another virtual desktop")
  void onlyTheTestProfileMovesTheWindowToAnotherDesktop() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          Boolean.toString(profile == RuntimeProfile.TEST),
          profile.pinnedValues().get(ConfigKey.MOVE_WINDOW_TO_OTHER_DESKTOP),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Only the movie profile shows the pointer")
  void onlyTheMovieProfileShowsThePointer() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          Boolean.toString(profile == RuntimeProfile.MOVIE),
          profile.pinnedValues().get(ConfigKey.SHOW_POINTER),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Only the test and movie profiles hide the autosave indicator")
  void onlyTheTestAndMovieProfilesHideTheAutosaveIndicator() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      Assertions.assertEquals(
          Boolean.toString(profile != RuntimeProfile.TEST && profile != RuntimeProfile.MOVIE),
          profile.pinnedValues().get(ConfigKey.SHOW_AUTOSAVE_INDICATOR),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Only the movie profile glides the cursor on a natural path by default")
  void onlyTheMovieProfileGlidesTheCursorByDefault() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile == RuntimeProfile.CUSTOM) {
        continue;
      }

      boolean movie = profile == RuntimeProfile.MOVIE;
      Assertions.assertEquals(
          movie ? "8" : "0",
          profile.pinnedValues().get(ConfigKey.CURSOR_GLIDE_TICKS),
          profile.wireName());
      Assertions.assertEquals(
          (movie ? CursorPath.NATURAL : CursorPath.STRAIGHT).wireName(),
          profile.pinnedValues().get(ConfigKey.CURSOR_PATH),
          profile.wireName());
    }
  }

  @Test
  @DisplayName("Ignores out of range cursor glide ticks and an unknown cursor path")
  void ignoresInvalidCursorDefaults() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        cursor_glide_ticks=999
        cursor_path=wobbly
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(CursorDefaults.NONE, config.cursorDefaults());
  }

  @Test
  @DisplayName("The test profile lowers frame rate, render distance and graphics")
  void testProfileLowersThePerformanceOptions() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=test
        frame_rate_limit=0
        render_distance_limit=0
        reduced_graphics=false
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(30, config.frameRateLimit());
    Assertions.assertEquals(4, config.renderDistanceLimit());
    Assertions.assertTrue(config.reducedGraphics());
  }

  @Test
  @DisplayName("The benchmark profile sets render distance 12 and keeps frame rate and graphics")
  void benchmarkProfileSetsTheRenderDistanceOnly() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=benchmark
        frame_rate_limit=30
        render_distance_limit=4
        render_distance=0
        reduced_graphics=true
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.renderDistanceLimit());
    Assertions.assertEquals(12, config.renderDistance());
    Assertions.assertFalse(config.reducedGraphics());
  }

  @Test
  @DisplayName("A performance limit of 0 stays unchanged and one outside its range falls back")
  void performanceLimitKeepsZeroAndRefusesValuesOutsideItsRange() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        frame_rate_limit=5
        render_distance_limit=0
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.renderDistanceLimit());

    this.writeConfiguration(
        """
        runtime_profile=custom
        frame_rate_limit=500
        render_distance_limit=12
        """);

    config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.LIMIT_UNCHANGED, config.frameRateLimit());
    Assertions.assertEquals(12, config.renderDistanceLimit());
  }

  @Test
  @DisplayName("The movie profile keeps the volume and mutes the music")
  void movieProfileOnlyMutesTheMusic() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=movie
        master_volume_limit_percent=10
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(
        ToolkitConfig.MAXIMUM_VOLUME_PERCENT, config.masterVolumeLimitPercent());
    Assertions.assertTrue(config.muteMusic());
  }

  @Test
  @DisplayName("A volume limit outside 0 to 100 falls back to the default")
  void volumeLimitOutOfRangeFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        master_volume_limit_percent=150
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.masterVolumeLimitPercent(), config.masterVolumeLimitPercent());
  }

  @Test
  @DisplayName("The custom profile leaves every option to the configuration")
  void customProfileKeepsEveryConfiguredOption() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        mouse_grab_policy=vanilla
        disable_pause_on_lost_focus=false
        control_overlay=off
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertFalse(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());
  }

  @Test
  @DisplayName("The observer profile leaves the client to the player")
  void observerProfileLeavesTheClientToThePlayer() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=observer
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertFalse(config.disablePauseOnLostFocus());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());
  }

  @Test
  @DisplayName("An unknown control overlay mode falls back to the default")
  void unknownControlOverlayModeFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=custom
        control_overlay=blinking
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ControlOverlayMode.HINT, config.controlOverlay());
    Assertions.assertEquals(ToolkitConfig.DEFAULT.controlOverlay(), config.controlOverlay());
  }

  @Test
  @DisplayName("A read only client keeps the mouse and the overlay to itself")
  void readOnlyAccessNarrowsTheMouseAndTheOverlay() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=attended
        control_access=none
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ControlAccess.NONE, config.controlAccess());
    Assertions.assertEquals(MouseGrabPolicy.VANILLA, config.mouseGrabPolicy());
    Assertions.assertEquals(ControlOverlayMode.OFF, config.controlOverlay());

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("control_access=none"));
    Assertions.assertTrue(written.contains("mouse_grab_policy=vanilla"));
    Assertions.assertTrue(written.contains("control_overlay=off"));
  }

  @Test
  @DisplayName("A read only client still keeps an unfocused window alive")
  void readOnlyAccessKeepsTheUnfocusedWindowAlive() throws IOException {
    this.writeConfiguration(
        """
        runtime_profile=test
        control_access=none
        """);

    Assertions.assertTrue(ToolkitConfigLoader.INSTANCE.load().disablePauseOnLostFocus());
  }

  @Test
  @DisplayName("Port zero asks the operating system for a free port")
  void portZeroIsKept() throws IOException {
    this.writeConfiguration(
        """
        port=0
        """);

    Assertions.assertEquals(0, ToolkitConfigLoader.INSTANCE.load().port());
  }

  @Test
  @DisplayName("A window size without its second edge is dropped")
  void halfConfiguredWindowSizeIsDropped() throws IOException {
    this.writeConfiguration(
        """
        window_width=1600
        gui_scale=2
        reset_profile_on_start=true
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(ToolkitConfig.WINDOW_SIZE_UNCHANGED, config.windowWidth());
    Assertions.assertEquals(ToolkitConfig.WINDOW_SIZE_UNCHANGED, config.windowHeight());
    Assertions.assertEquals(2, config.guiScale());
    Assertions.assertTrue(config.resetProfileOnStart());
  }

  @Test
  @DisplayName("A gui scale outside the supported range falls back to the default")
  void unsupportedGuiScaleFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        window_width=1600
        window_height=900
        gui_scale=99
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(1600, config.windowWidth());
    Assertions.assertEquals(900, config.windowHeight());
    Assertions.assertEquals(ToolkitConfig.GUI_SCALE_UNCHANGED, config.guiScale());
  }

  @Test
  @DisplayName("An unknown control access falls back to the default")
  void unknownControlAccessFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        control_access=readonly
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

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
    this.writeConfiguration(
        """
        runtime_profile=cinematic
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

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
    this.writeConfiguration(
        """
        port=25700
        remote_connections=true
        """);

    ToolkitConfigLoader.INSTANCE.load();

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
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
    this.writeConfiguration(
        """
        command_allowlist=/Gamemode, time , gamemode
        command_blocklist=/STOP
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals(List.of("gamemode", "time"), config.commandAllowlist());
    Assertions.assertEquals(List.of("stop"), config.commandBlocklist());
  }

  @Test
  @DisplayName("A list entry that carries arguments is ignored")
  void listEntryWithArgumentsIsIgnored() throws IOException {
    this.writeConfiguration(
        """
        command_allowlist=gamemode creative, time
        command_blocklist=ban somebody, stop
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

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
    this.writeConfiguration(
        """
        command_blocklist=
        """);

    Assertions.assertTrue(ToolkitConfigLoader.INSTANCE.load().commandBlocklist().isEmpty());
  }

  @Test
  @DisplayName("The default blocklist is written back with the configuration")
  void defaultBlocklistIsWrittenBack() throws IOException {
    ToolkitConfigLoader.INSTANCE.load();

    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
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
    this.writeConfiguration(
        """
        companion_feed_max_rate_per_second=12
        """);

    Assertions.assertEquals(
        12, ToolkitConfigLoader.INSTANCE.load().companionFeedMaxRatePerSecond());
  }

  @Test
  @DisplayName("A setting the toolkit does not know survives the rewrite for an add-on")
  void unknownSettingSurvivesRewrite() throws IOException {
    this.writeConfiguration(
        """
        obs_websocket_url=ws://127.0.0.1:4455
        """);

    ToolkitConfig config = ToolkitConfigLoader.INSTANCE.load();

    Assertions.assertEquals("ws://127.0.0.1:4455", config.property("obs_websocket_url"));
    String written =
        Files.readString(
            this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME), StandardCharsets.UTF_8);
    Assertions.assertTrue(written.contains("obs_websocket_url="), written);
    Assertions.assertEquals(
        "ws://127.0.0.1:4455", ToolkitConfigLoader.INSTANCE.load().property("obs_websocket_url"));
  }

  @Test
  @DisplayName("A companion rate above the cap falls back to the default")
  void companionRateAboveCapFallsBackToDefault() throws IOException {
    this.writeConfiguration(
        """
        companion_feed_max_rate_per_second=200
        """);

    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.companionFeedMaxRatePerSecond(),
        ToolkitConfigLoader.INSTANCE.load().companionFeedMaxRatePerSecond());
  }

  private void writeConfiguration(String content) throws IOException {
    Files.writeString(
        this.toolkitDirectory.resolve(ToolkitConfigLoader.FILE_NAME),
        content,
        StandardCharsets.UTF_8);
  }
}
