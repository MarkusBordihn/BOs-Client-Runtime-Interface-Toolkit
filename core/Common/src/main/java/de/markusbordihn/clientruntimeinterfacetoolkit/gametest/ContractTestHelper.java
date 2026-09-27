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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ContractTestHelper {

  private ContractTestHelper() {}

  public static void contractResourceIsReadableFromTheModJar(GameTestHelper helper) {
    try (InputStream resource = ContractResource.open()) {
      if (resource == null) {
        helper.fail("The contract resource is not readable from the mod jar!");
        return;
      }

      JsonObject contract =
          JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8))
              .getAsJsonObject();

      GameTestHelpers.assertEquals(
          helper,
          "The shipped contract is written for another api version!",
          ApiVersion.CURRENT,
          contract.get("apiVersion").getAsString());
      GameTestHelpers.assertFalse(
          helper,
          "The shipped contract describes no command at all!",
          contract.getAsJsonArray("commands").isEmpty());

      Set<String> known =
          ToolkitCapability.ALL.stream().map(Capability::id).collect(Collectors.toSet());
      for (JsonElement command : contract.getAsJsonArray("commands")) {
        JsonObject described = command.getAsJsonObject();
        GameTestHelpers.assertTrue(
            helper,
            "The shipped contract names an unknown capability for "
                + described.get("command").getAsString()
                + "!",
            known.contains(described.get("capability").getAsString()));
      }
    } catch (IOException e) {
      helper.fail("The contract resource is unreadable: " + e.getMessage());
      return;
    }

    helper.succeed();
  }
}
