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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SkinModel;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProfileStateCommandHandlerTest {

  private static final String NAME = "Steve";
  private static final UUID UUID_VALUE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");

  private final LocalProfileService localProfileService = new LocalProfileService();
  private final ProfileStateCommandHandler handler =
      new ProfileStateCommandHandler(this.localProfileService);

  @AfterEach
  void stopService() {
    this.localProfileService.stop();
  }

  @Test
  @DisplayName("The handler requires the self profile capability")
  void handlerRequiresProfileCapability() {
    Assertions.assertEquals("state.profile.get", ProfileStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_PROFILE_SELF.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Before the first capture the result is unavailable but well formed")
  void resultIsUnavailableWithoutProfile() {
    JsonObject result = CommandFixtures.result(this.handler);

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.get("profile").isJsonNull());
  }

  @Test
  @DisplayName("A profile without textures carries the name, the UUID and the classic model")
  void profileWithoutTexturesCarriesNameAndUuid() {
    this.localProfileService.update(new ProfileSource(NAME, UUID_VALUE, null));

    JsonObject result = CommandFixtures.result(this.handler);
    JsonObject profile = result.getAsJsonObject("profile");

    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.has("pending"));
    Assertions.assertEquals(NAME, profile.get("name").getAsString());
    Assertions.assertEquals(UUID_VALUE.toString(), profile.get("uuid").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("skin").get("url").isJsonNull());
    Assertions.assertEquals(
        SkinModel.CLASSIC.wireName(), profile.getAsJsonObject("skin").get("model").getAsString());
    Assertions.assertTrue(profile.getAsJsonObject("cape").get("url").isJsonNull());
  }
}
