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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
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
}
