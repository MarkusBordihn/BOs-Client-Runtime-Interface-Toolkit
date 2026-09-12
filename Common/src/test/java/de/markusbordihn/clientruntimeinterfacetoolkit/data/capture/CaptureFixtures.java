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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.capture;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import java.util.Arrays;
import java.util.Random;

public final class CaptureFixtures {

  private static final long TEXTURE_SEED = 11L;

  private CaptureFixtures() {}

  public static CapturedFrame frame() {
    return frame(SnapshotFixtures.window(), ScreenSnapshot.CLOSED);
  }

  public static CapturedFrame frame(int width, int height) {
    return frame(width, height, gradient(width, height));
  }

  public static CapturedFrame frame(int width, int height, int[] argb) {
    return new CapturedFrame(
        width,
        height,
        argb,
        new WindowSnapshot(width, height, 1, width, height, true, false, false),
        ScreenSnapshot.CLOSED);
  }

  public static CapturedFrame frame(WindowSnapshot window, ScreenSnapshot screen) {
    return new CapturedFrame(
        window.width(), window.height(), gradient(window.width(), window.height()), window, screen);
  }

  public static int[] gradient(int width, int height) {
    int[] argb = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        argb[y * width + x] = 0xFF000000 | (x % 256) << 16 | (y % 256) << 8 | (x + y) % 256;
      }
    }

    return argb;
  }

  public static int[] menuScreen(int width, int height) {
    int[] argb = new int[width * height];
    Arrays.fill(argb, 0xFF2B2B2B);
    int panelLeft = width / 6;
    int panelTop = height / 6;
    int panelRight = width - panelLeft;
    int panelBottom = height - panelTop;
    for (int y = panelTop; y < panelBottom; y++) {
      for (int x = panelLeft; x < panelRight; x++) {
        boolean border =
            x < panelLeft + 2 || x >= panelRight - 2 || y < panelTop + 2 || y >= panelBottom - 2;
        argb[y * width + x] = border ? 0xFFC6C6C6 : 0xFF8B8B8B;
      }
    }

    int slotSize = 18;
    for (int slotTop = panelTop + 20; slotTop + slotSize < panelBottom - 20; slotTop += slotSize) {
      for (int slotLeft = panelLeft + 20;
          slotLeft + slotSize < panelRight - 20;
          slotLeft += slotSize) {
        for (int y = slotTop; y < slotTop + slotSize - 2; y++) {
          for (int x = slotLeft; x < slotLeft + slotSize - 2; x++) {
            argb[y * width + x] = 0xFF373737;
          }
        }
      }
    }

    return argb;
  }

  public static int[] worldScene(int width, int height) {
    int tileSize = 16;
    int[] texture = new int[tileSize * tileSize];
    Random textureNoise = new Random(TEXTURE_SEED);
    for (int i = 0; i < texture.length; i++) {
      int variation = textureNoise.nextInt(24);
      texture[i] = (56 + variation) << 16 | (110 + variation) << 8 | 40 + variation / 2;
    }

    int[] argb = new int[width * height];
    int horizon = height / 3;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        if (y < horizon) {
          argb[y * width + x] =
              0xFF000000 | 120 << 16 | 160 << 8 | Math.min(200 + 30 * y / horizon, 255);
          continue;
        }

        int faceShade = 70 + (x / tileSize * 37 + y / tileSize * 53) % 30;
        int texel = texture[y % tileSize * tileSize + x % tileSize];
        argb[y * width + x] =
            0xFF000000
                | Math.min((texel >>> 16 & 0xFF) * faceShade / 100, 255) << 16
                | Math.min((texel >>> 8 & 0xFF) * faceShade / 100, 255) << 8
                | Math.min((texel & 0xFF) * faceShade / 100, 255);
      }
    }

    return argb;
  }
}
