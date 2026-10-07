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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;

public record PerformanceLimit(
    int frameRateLimit, int renderDistanceLimit, int renderDistance, boolean reducedGraphics) {

  public static final PerformanceLimit NONE =
      new PerformanceLimit(
          ToolkitConfig.LIMIT_UNCHANGED,
          ToolkitConfig.LIMIT_UNCHANGED,
          ToolkitConfig.LIMIT_UNCHANGED,
          false);

  public static PerformanceLimit of(ToolkitConfig config) {
    return new PerformanceLimit(
        config.frameRateLimit(),
        config.renderDistanceLimit(),
        config.renderDistance(),
        config.reducedGraphics());
  }

  public boolean limitsFrameRate() {
    return this.frameRateLimit != ToolkitConfig.LIMIT_UNCHANGED;
  }

  public boolean limitsRenderDistance() {
    return this.renderDistanceLimit != ToolkitConfig.LIMIT_UNCHANGED;
  }

  public boolean setsRenderDistance() {
    return this.renderDistance != ToolkitConfig.LIMIT_UNCHANGED;
  }

  public boolean changesNothing() {
    return !this.limitsFrameRate()
        && !this.limitsRenderDistance()
        && !this.setsRenderDistance()
        && !this.reducedGraphics;
  }
}
