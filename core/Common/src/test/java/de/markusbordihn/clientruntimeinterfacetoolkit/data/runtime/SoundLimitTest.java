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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SoundLimitTest {

  @Test
  @DisplayName("The default configuration leaves the sound as the player set it")
  void defaultConfigurationChangesNothing() {
    Assertions.assertTrue(SoundLimit.of(ToolkitConfig.DEFAULT).changesNothing());
    Assertions.assertTrue(SoundLimit.NONE.changesNothing());
  }

  @Test
  @DisplayName("A volume limit is handed to the client as a fraction")
  void volumeLimitIsAFraction() {
    SoundLimit soundLimit =
        SoundLimit.of(ToolkitConfig.DEFAULT.with(ConfigKey.MASTER_VOLUME_LIMIT_PERCENT, "10"));

    Assertions.assertFalse(soundLimit.changesNothing());
    Assertions.assertEquals(0.1, soundLimit.masterVolumeLimit(), 1.0e-9);
  }

  @Test
  @DisplayName("Muting the music alone changes the sound")
  void mutingMusicAloneChangesTheSound() {
    SoundLimit soundLimit = SoundLimit.of(ToolkitConfig.DEFAULT.with(ConfigKey.MUTE_MUSIC, "true"));

    Assertions.assertFalse(soundLimit.changesNothing());
  }
}
