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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.SoundLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class SoundLevelGuard {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static boolean limiting;
  private static Double masterPreference;
  private static Double musicPreference;

  private SoundLevelGuard() {}

  public static void apply(SoundLimit soundLimit, boolean engaged) {
    if (engaged && !soundLimit.changesNothing()) {
      limit(soundLimit);
      return;
    }

    restore();
  }

  public static void restore() {
    if (!limiting) {
      return;
    }

    limiting = false;
    if (masterPreference == null && musicPreference == null) {
      return;
    }

    Options options = Minecraft.getInstance().options;
    if (masterPreference != null) {
      options.getSoundSourceOptionInstance(SoundSource.MASTER).set(masterPreference);
    }
    if (musicPreference != null) {
      options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(musicPreference);
    }
    log.info("Restored master volume {} and music volume {}.", masterPreference, musicPreference);
    masterPreference = null;
    musicPreference = null;
    OptionsFileSaver.saveWhenNoOverrideHeld(options, true);
  }

  static boolean holdsOptions() {
    return limiting && (masterPreference != null || musicPreference != null);
  }

  private static void limit(SoundLimit soundLimit) {
    if (limiting) {
      return;
    }

    limiting = true;
    Options options = Minecraft.getInstance().options;
    OptionInstance<Double> master = options.getSoundSourceOptionInstance(SoundSource.MASTER);
    if (master.get() > soundLimit.masterVolumeLimit()) {
      masterPreference = master.get();
      master.set(soundLimit.masterVolumeLimit());
    }
    OptionInstance<Double> music = options.getSoundSourceOptionInstance(SoundSource.MUSIC);
    if (soundLimit.muteMusic() && music.get() > 0.0) {
      musicPreference = music.get();
      music.set(0.0);
    }
    if (masterPreference != null || musicPreference != null) {
      log.info(
          "Lowered master volume to {} % and muted music: {}, while the toolkit drives this"
              + " client.",
          soundLimit.masterVolumeLimitPercent(), musicPreference != null);
    }
  }
}
