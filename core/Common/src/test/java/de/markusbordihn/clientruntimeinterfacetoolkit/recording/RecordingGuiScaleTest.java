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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecordingGuiScaleTest {

  @Test
  @DisplayName("Auto picks the largest scale that keeps 320x240 scaled pixels")
  void autoPicksTheLargestFittingScale() {
    Assertions.assertEquals(4, RecordingGuiScale.scaleAt(1920, 1080, 0, false));
    Assertions.assertEquals(6, RecordingGuiScale.scaleAt(2560, 1440, 0, false));
    Assertions.assertEquals(9, RecordingGuiScale.scaleAt(3840, 2160, 0, false));
  }

  @Test
  @DisplayName("A fixed scale above the maximum is capped")
  void fixedScaleAboveTheMaximumIsCapped() {
    Assertions.assertEquals(3, RecordingGuiScale.scaleAt(1280, 720, 6, false));
  }

  @Test
  @DisplayName("Forced unicode rounds odd scales up")
  void forcedUnicodeRoundsOddScalesUp() {
    Assertions.assertEquals(4, RecordingGuiScale.scaleAt(1920, 1080, 3, true));
  }

  @Test
  @DisplayName("Larger presets keep the GUI at its 1080p share of the frame")
  void largerPresetsKeepTheGuiShare() {
    Assertions.assertEquals(4, RecordingGuiScale.scaleFor(RecordingPreset.FULL_HD, 0, false));
    Assertions.assertEquals(5, RecordingGuiScale.scaleFor(RecordingPreset.QUAD_HD, 0, false));
    Assertions.assertEquals(8, RecordingGuiScale.scaleFor(RecordingPreset.ULTRA_HD, 0, false));
    Assertions.assertEquals(6, RecordingGuiScale.scaleFor(RecordingPreset.ULTRA_HD, 3, false));
  }

  @Test
  @DisplayName("The test preset never scales below one")
  void testPresetNeverScalesBelowOne() {
    Assertions.assertEquals(1, RecordingGuiScale.scaleFor(RecordingPreset.TEST, 1, false));
    Assertions.assertEquals(3, RecordingGuiScale.scaleFor(RecordingPreset.TEST, 0, false));
  }
}
