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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProfileTextureDecoderTest {

  private static final String NAME = "Steve";
  private static final UUID UUID_VALUE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
  private static final String SKIN_URL = "https://textures.minecraft.net/texture/abc";
  private static final String CAPE_URL = "https://textures.minecraft.net/texture/def";

  private static ProfileSource source(String textures) {
    return new ProfileSource(NAME, UUID_VALUE, textures);
  }

  private static String encode(String json) {
    return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("A canonical textures property yields skin, model and cape")
  void decodesCanonicalProperty() {
    ProfileSnapshot profile =
        ProfileTextureDecoder.decode(
            source(
                encode(
                    "{\"textures\":{\"SKIN\":{\"url\":\""
                        + SKIN_URL
                        + "\",\"metadata\":{\"model\":\"slim\"}},\"CAPE\":{\"url\":\""
                        + CAPE_URL
                        + "\"}}}")));

    Assertions.assertEquals(NAME, profile.name());
    Assertions.assertEquals(UUID_VALUE, profile.uuid());
    Assertions.assertEquals(SKIN_URL, profile.skin().url());
    Assertions.assertEquals(SkinModel.SLIM, profile.skin().model());
    Assertions.assertEquals(CAPE_URL, profile.cape().url());
    Assertions.assertFalse(profile.texturesPending());
  }

  @Test
  @DisplayName("A missing cape and missing metadata fall back to no cape and the classic model")
  void toleratesMissingCapeAndMetadata() {
    ProfileSnapshot profile =
        ProfileTextureDecoder.decode(
            source(encode("{\"textures\":{\"SKIN\":{\"url\":\"" + SKIN_URL + "\"}}}")));

    Assertions.assertEquals(SKIN_URL, profile.skin().url());
    Assertions.assertEquals(SkinModel.CLASSIC, profile.skin().model());
    Assertions.assertNull(profile.cape().url());
  }

  @Test
  @DisplayName("A texture-less profile reports no skin URL and the classic model")
  void textureLessProfileReportsNoSkin() {
    ProfileSnapshot profile = ProfileTextureDecoder.decode(source(null));

    Assertions.assertNull(profile.skin().url());
    Assertions.assertEquals(SkinModel.CLASSIC, profile.skin().model());
    Assertions.assertNull(profile.cape().url());
    Assertions.assertFalse(profile.texturesPending());
  }

  @Test
  @DisplayName("Malformed base64 and malformed JSON never reach the caller as an exception")
  void malformedPropertiesDoNotThrow() {
    for (String textures :
        new String[] {"not base64 at all", encode("{"), encode("[]"), encode("{\"textures\":7}")}) {
      ProfileSnapshot profile = ProfileTextureDecoder.decode(source(textures));

      Assertions.assertEquals(NAME, profile.name());
      Assertions.assertNull(profile.skin().url());
      Assertions.assertEquals(SkinModel.CLASSIC, profile.skin().model());
    }
  }
}
