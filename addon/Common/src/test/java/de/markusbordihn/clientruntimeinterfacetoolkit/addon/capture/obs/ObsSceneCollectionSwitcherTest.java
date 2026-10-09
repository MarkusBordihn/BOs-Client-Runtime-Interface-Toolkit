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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsSceneCollectionSwitcherTest {

  private static final String TOOLKIT = "Minecraft Toolkit";

  private final FakeObsRequestSender sender = new FakeObsRequestSender();
  private final ObsSceneCollectionSwitcher switcher = new ObsSceneCollectionSwitcher(this.sender);

  private static JsonObject sceneCollectionList(String current, String... sceneCollectionNames) {
    JsonArray sceneCollections = new JsonArray();
    for (String sceneCollectionName : sceneCollectionNames) {
      sceneCollections.add(sceneCollectionName);
    }
    JsonObject responseData = new JsonObject();
    responseData.addProperty("currentSceneCollectionName", current);
    responseData.add("sceneCollections", sceneCollections);
    JsonObject response = new JsonObject();
    response.add("responseData", responseData);

    return response;
  }

  @Test
  @DisplayName("A missing toolkit scene collection is created and the open one restored later")
  void missingSceneCollectionIsCreated() {
    this.sender.respond("GetSceneCollectionList", sceneCollectionList("Ghost", "Ghost"));

    this.switcher.switchTo(TOOLKIT).join();
    this.switcher.restore().join();

    Assertions.assertEquals(
        List.of("GetSceneCollectionList", "CreateSceneCollection", "SetCurrentSceneCollection"),
        this.sender.requestTypes());
    Assertions.assertEquals(
        TOOLKIT, this.sender.request(1).get("sceneCollectionName").getAsString());
    Assertions.assertEquals(
        "Ghost", this.sender.request(2).get("sceneCollectionName").getAsString());
    Assertions.assertFalse(this.switcher.hasSceneCollectionToRestore());
  }

  @Test
  @DisplayName("An existing toolkit scene collection is opened, never created again")
  void existingSceneCollectionIsOpened() {
    this.sender.respond("GetSceneCollectionList", sceneCollectionList("Ghost", "Ghost", TOOLKIT));

    this.switcher.switchTo(TOOLKIT).join();

    Assertions.assertEquals(
        List.of("GetSceneCollectionList", "SetCurrentSceneCollection"), this.sender.requestTypes());
    Assertions.assertTrue(this.switcher.hasSceneCollectionToRestore());
  }

  @Test
  @DisplayName("An already open toolkit scene collection leaves nothing to restore")
  void openSceneCollectionLeavesNothingToRestore() {
    this.sender.respond("GetSceneCollectionList", sceneCollectionList(TOOLKIT, TOOLKIT));

    this.switcher.switchTo(TOOLKIT).join();
    this.switcher.restore().join();

    Assertions.assertEquals(List.of("GetSceneCollectionList"), this.sender.requestTypes());
  }

  @Test
  @DisplayName("A refused restore is logged and does not fail")
  void refusedRestoreDoesNotFail() {
    this.sender.respond("GetSceneCollectionList", sceneCollectionList("Ghost", "Ghost", TOOLKIT));
    this.switcher.switchTo(TOOLKIT).join();
    this.sender.fail("SetCurrentSceneCollection", "OBS refused the request: busy");

    Assertions.assertDoesNotThrow(() -> this.switcher.restore().join());
  }
}
