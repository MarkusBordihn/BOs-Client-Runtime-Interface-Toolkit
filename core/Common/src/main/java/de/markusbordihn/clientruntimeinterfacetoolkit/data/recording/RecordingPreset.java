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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.recording;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;

public enum RecordingPreset implements WireNamed {
  UNCHANGED("unchanged", 0, 0, 0, 0),
  TEST("test", 1280, 720, 30, 30),
  FULL_HD("1080p", 1920, 1080, 60, 120),
  QUAD_HD("1440p", 2560, 1440, 60, 120),
  ULTRA_HD("2160p", 3840, 2160, 60, 120);

  private final String wireName;
  private final int width;
  private final int height;
  private final int recordedFrameRate;
  private final int gameFrameRateLimit;

  RecordingPreset(
      String wireName, int width, int height, int recordedFrameRate, int gameFrameRateLimit) {
    this.wireName = wireName;
    this.width = width;
    this.height = height;
    this.recordedFrameRate = recordedFrameRate;
    this.gameFrameRateLimit = gameFrameRateLimit;
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  public int width() {
    return this.width;
  }

  public int height() {
    return this.height;
  }

  public int recordedFrameRate() {
    return this.recordedFrameRate;
  }

  public int gameFrameRateLimit() {
    return this.gameFrameRateLimit;
  }

  public boolean changesDisplay() {
    return this != UNCHANGED;
  }
}
