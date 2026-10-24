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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsProfileParameter;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsProfileSwitcherTest {

  @Test
  @DisplayName("Profile names carry the preset and its resolution")
  void profileNamesCarryTheResolution() {
    Assertions.assertEquals(
        "Minecraft Toolkit Test Runner (1280x720)",
        ObsProfileSwitcher.profileName(RecordingPreset.TEST));
    Assertions.assertEquals(
        "Minecraft Toolkit 1440p (2560x1440)",
        ObsProfileSwitcher.profileName(RecordingPreset.QUAD_HD));
  }

  @Test
  @DisplayName("Hybrid MP4 is chosen from OBS 30.2 on")
  void hybridMp4StartsWithObs302() {
    Assertions.assertTrue(ObsProfileSwitcher.supportsHybridMp4("30.2.0"));
    Assertions.assertTrue(ObsProfileSwitcher.supportsHybridMp4("31.0.0-beta1"));
    Assertions.assertFalse(ObsProfileSwitcher.supportsHybridMp4("30.1.2"));
    Assertions.assertFalse(ObsProfileSwitcher.supportsHybridMp4("29.1.3"));
    Assertions.assertFalse(ObsProfileSwitcher.supportsHybridMp4("unknown"));
    Assertions.assertFalse(ObsProfileSwitcher.supportsHybridMp4(null));
  }

  @Test
  @DisplayName("An unmarked profile is optimized, set to stereo and marked")
  void unmarkedProfileIsOptimized() {
    Map<ObsProfileParameter, String> profileValues =
        Map.of(
            ObsProfileSwitcher.OUTPUT_MODE, "Simple",
            ObsProfileSwitcher.RECORDING_QUALITY, "Small",
            ObsProfileSwitcher.NVENC_PRESET, "p5",
            ObsProfileSwitcher.RECORDING_FORMAT, "hybrid_mp4",
            ObsProfileSwitcher.RECORDING_ENCODER, "nvenc",
            ObsProfileSwitcher.AUDIO_SAMPLE_RATE, "44100",
            ObsProfileSwitcher.AUDIO_CHANNEL_SETUP, "Mono",
            ObsProfileSwitcher.TOOLKIT_PROFILE_VERSION, "1");

    Assertions.assertEquals(
        Map.of(
            ObsProfileSwitcher.RECORDING_QUALITY, "HQ",
            ObsProfileSwitcher.NVENC_PRESET, "p6",
            ObsProfileSwitcher.RECORDING_ENCODER, "nvenc_hevc",
            ObsProfileSwitcher.AUDIO_SAMPLE_RATE, "48000",
            ObsProfileSwitcher.AUDIO_CHANNEL_SETUP, "Stereo",
            ObsProfileSwitcher.TOOLKIT_PROFILE_VERSION, "2"),
        ObsProfileSwitcher.changedParameters(
            RecordingPreset.ULTRA_HD, Map.of(), profileValues, "32.0.1"));
  }

  @Test
  @DisplayName("A marked profile keeps its own settings, mono audio included")
  void markedProfileKeepsItsOwnSettings() {
    Map<ObsProfileParameter, String> profileValues =
        Map.of(
            ObsProfileSwitcher.OUTPUT_MODE, "Advanced",
            ObsProfileSwitcher.RECORDING_QUALITY, "Small",
            ObsProfileSwitcher.RECORDING_ENCODER, "nvenc",
            ObsProfileSwitcher.AUDIO_CHANNEL_SETUP, "Mono",
            ObsProfileSwitcher.TOOLKIT_PROFILE_VERSION, "2");

    Assertions.assertEquals(
        Map.of(),
        ObsProfileSwitcher.changedParameters(
            RecordingPreset.FULL_HD, Map.of(), profileValues, "30.2.0"));
  }

  @Test
  @DisplayName("A new test profile takes over path and encoder and records small files")
  void newTestProfileTakesOverPathAndEncoder() {
    Map<ObsProfileParameter, String> previousValues =
        Map.of(
            ObsProfileSwitcher.RECORDING_PATH, "D:/Videos",
            ObsProfileSwitcher.RECORDING_ENCODER, "x264");

    Assertions.assertEquals(
        Map.of(
            ObsProfileSwitcher.RECORDING_PATH, "D:/Videos",
            ObsProfileSwitcher.RECORDING_ENCODER, "x264",
            ObsProfileSwitcher.OUTPUT_MODE, "Simple",
            ObsProfileSwitcher.RECORDING_QUALITY, "Small",
            ObsProfileSwitcher.NVENC_PRESET, "p5",
            ObsProfileSwitcher.RECORDING_FORMAT, "mkv",
            ObsProfileSwitcher.AUDIO_SAMPLE_RATE, "48000",
            ObsProfileSwitcher.AUDIO_CHANNEL_SETUP, "Stereo",
            ObsProfileSwitcher.TOOLKIT_PROFILE_VERSION, "2"),
        ObsProfileSwitcher.changedParameters(
            RecordingPreset.TEST, previousValues, Map.of(), "29.1.3"));
  }
}
