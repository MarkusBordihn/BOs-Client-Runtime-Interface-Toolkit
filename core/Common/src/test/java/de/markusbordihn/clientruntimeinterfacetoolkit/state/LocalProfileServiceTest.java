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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LocalProfileServiceTest {

  private static final String NAME = "Steve";
  private static final UUID UUID_VALUE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
  private static final String SKIN_URL = "https://textures.minecraft.net/texture/abc";

  private final LocalProfileService localProfileService = new LocalProfileService();

  private static ProfileSource withTextures() {
    String textures =
        "{\"textures\":{\"SKIN\":{\"url\":\""
            + SKIN_URL
            + "\",\"metadata\":{\"model\":\"slim\"}}}}";
    return new ProfileSource(
        NAME,
        UUID_VALUE,
        Base64.getEncoder().encodeToString(textures.getBytes(StandardCharsets.UTF_8)));
  }

  @AfterEach
  void stopService() {
    this.localProfileService.stop();
  }

  @Test
  @DisplayName("Without an update the latest profile is absent")
  void latestStartsAbsent() {
    Assertions.assertNull(this.localProfileService.latest());
  }

  @Test
  @DisplayName("A source without textures resolves immediately without a pending state")
  void sourceWithoutTexturesResolvesImmediately() {
    this.localProfileService.update(new ProfileSource(NAME, UUID_VALUE, null));

    ProfileSnapshot profile = this.localProfileService.latest();
    Assertions.assertEquals(NAME, profile.name());
    Assertions.assertEquals(UUID_VALUE, profile.uuid());
    Assertions.assertFalse(profile.texturesPending());
    Assertions.assertNull(profile.skin().url());
  }

  @Test
  @DisplayName("A source with textures is pending first and carries the decoded skin afterwards")
  void sourceWithTexturesIsDecodedInTheBackground() {
    this.localProfileService.update(withTextures());

    ProfileSnapshot pending = this.localProfileService.latest();
    Assertions.assertEquals(NAME, pending.name());

    ProfileSnapshot decoded = this.awaitProfile(profile -> !profile.texturesPending());
    Assertions.assertEquals(SKIN_URL, decoded.skin().url());
    Assertions.assertEquals(SkinModel.SLIM, decoded.skin().model());
  }

  @Test
  @DisplayName("An unchanged source is not decoded again")
  void unchangedSourceKeepsTheDecodedProfile() {
    this.localProfileService.update(withTextures());
    ProfileSnapshot decoded = this.awaitProfile(profile -> !profile.texturesPending());

    this.localProfileService.update(withTextures());

    Assertions.assertSame(decoded, this.localProfileService.latest());
  }

  @Test
  @DisplayName("Leaving the world clears the profile")
  void missingSourceClearsTheProfile() {
    this.localProfileService.update(new ProfileSource(NAME, UUID_VALUE, null));
    this.localProfileService.update(null);

    Assertions.assertNull(this.localProfileService.latest());
  }

  private ProfileSnapshot awaitProfile(Predicate<ProfileSnapshot> condition) {
    long deadline = System.nanoTime() + 5_000_000_000L;
    while (System.nanoTime() < deadline) {
      ProfileSnapshot profile = this.localProfileService.latest();
      if (profile != null && condition.test(profile)) {
        return profile;
      }

      Thread.onSpinWait();
    }

    return Assertions.fail("The profile did not reach the expected state in time.");
  }
}
