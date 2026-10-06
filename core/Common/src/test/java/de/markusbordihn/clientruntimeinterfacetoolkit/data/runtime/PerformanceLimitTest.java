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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.RuntimeProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PerformanceLimitTest {

  private static PerformanceLimit pinnedBy(RuntimeProfile profile) {
    ToolkitConfig config = ToolkitConfig.DEFAULT;
    for (Map.Entry<ConfigKey, String> pinnedValue : profile.pinnedValues().entrySet()) {
      config = config.with(pinnedValue.getKey(), pinnedValue.getValue());
    }
    return PerformanceLimit.of(config);
  }

  @Test
  @DisplayName("The default configuration leaves the graphics as the player set them")
  void defaultConfigurationChangesNothing() {
    Assertions.assertTrue(PerformanceLimit.of(ToolkitConfig.DEFAULT).changesNothing());
    Assertions.assertTrue(PerformanceLimit.NONE.changesNothing());
  }

  @Test
  @DisplayName("The test profile limits frame rate, render distance and graphics")
  void testProfileLimitsEverything() {
    PerformanceLimit performanceLimit = pinnedBy(RuntimeProfile.TEST);

    Assertions.assertEquals(new PerformanceLimit(30, 4, 0, true), performanceLimit);
    Assertions.assertTrue(performanceLimit.limitsFrameRate());
    Assertions.assertTrue(performanceLimit.limitsRenderDistance());
  }

  @Test
  @DisplayName("The benchmark profile sets the render distance and nothing else")
  void benchmarkProfileSetsTheRenderDistance() {
    PerformanceLimit performanceLimit = pinnedBy(RuntimeProfile.BENCHMARK);

    Assertions.assertEquals(new PerformanceLimit(0, 0, 12, false), performanceLimit);
    Assertions.assertTrue(performanceLimit.setsRenderDistance());
    Assertions.assertFalse(performanceLimit.limitsRenderDistance());
    Assertions.assertFalse(performanceLimit.changesNothing());
  }

  @Test
  @DisplayName("Every other profile leaves the graphics as the player set them")
  void otherProfilesChangeNothing() {
    for (RuntimeProfile profile : RuntimeProfile.values()) {
      if (profile != RuntimeProfile.TEST && profile != RuntimeProfile.BENCHMARK) {
        Assertions.assertTrue(pinnedBy(profile).changesNothing(), profile.wireName());
      }
    }
  }

  @Test
  @DisplayName("Reduced graphics alone changes the graphics")
  void reducedGraphicsAloneChangesTheGraphics() {
    PerformanceLimit performanceLimit =
        PerformanceLimit.of(ToolkitConfig.DEFAULT.with(ConfigKey.REDUCED_GRAPHICS, true));

    Assertions.assertFalse(performanceLimit.changesNothing());
    Assertions.assertFalse(performanceLimit.limitsFrameRate());
    Assertions.assertFalse(performanceLimit.limitsRenderDistance());
  }
}
