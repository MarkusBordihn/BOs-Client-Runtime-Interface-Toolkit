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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

// OptionInstance.set clamps to the current window, Window.calculateScale on every resize instead.
final class GuiScaleOverride {

  private static UnclampedOptionWriter unclampedOptionWriter;
  private static Integer preference;
  private static int appliedScale;

  private GuiScaleOverride() {}

  static void install(UnclampedOptionWriter writer) {
    unclampedOptionWriter = writer;
  }

  static boolean holdsOptions() {
    return preference != null;
  }

  static void hold(Integer scale) {
    Minecraft minecraft = Minecraft.getInstance();
    OptionInstance<Integer> guiScale = minecraft.options.guiScale();
    if (preference != null && guiScale.get() != appliedScale) {
      preference = null;
    }
    if (scale != null) {
      if (preference == null) {
        preference = guiScale.get();
      }
      appliedScale = scale;
      unclampedOptionWriter.write(guiScale, scale);
      minecraft.resizeDisplay();
      return;
    }

    boolean restoring = preference != null;
    if (restoring) {
      unclampedOptionWriter.write(guiScale, preference);
      preference = null;
      minecraft.resizeDisplay();
    }
    OptionsFileSaver.saveWhenNoOverrideHeld(minecraft.options, restoring);
  }
}
