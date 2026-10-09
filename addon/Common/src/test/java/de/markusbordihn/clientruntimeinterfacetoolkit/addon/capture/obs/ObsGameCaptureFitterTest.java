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

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsGameCaptureFitterTest {

  private final FakeObsRequestSender sender = new FakeObsRequestSender();

  @Test
  @DisplayName("Only game and window captures are fitted, overlays keep their transform")
  void onlyGameAndWindowCapturesAreFitted() {
    JsonObject sceneItemList =
        FakeObsRequestSender.sceneItemList(
            "image_source", "game_capture", "text_gdiplus_v3", "xcomposite_input");

    Assertions.assertEquals(
        List.of(2, 4), ObsGameCaptureFitter.gameWindowSceneItemIds(sceneItemList));
  }

  @Test
  @DisplayName("A response without scene items fits nothing")
  void responseWithoutSceneItemsFitsNothing() {
    Assertions.assertEquals(
        List.of(), ObsGameCaptureFitter.gameWindowSceneItemIds(new JsonObject()));
  }

  @Test
  @DisplayName("The filling transform scales into the canvas from its top-left corner")
  void fillingTransformScalesIntoTheCanvas() {
    JsonObject transform = ObsGameCaptureFitter.fillingTransform(2560, 1440);

    Assertions.assertEquals(0, transform.get("positionX").getAsInt());
    Assertions.assertEquals(0, transform.get("positionY").getAsInt());
    Assertions.assertEquals(5, transform.get("alignment").getAsInt());
    Assertions.assertEquals("OBS_BOUNDS_SCALE_INNER", transform.get("boundsType").getAsString());
    Assertions.assertEquals(2560, transform.get("boundsWidth").getAsInt());
    Assertions.assertEquals(1440, transform.get("boundsHeight").getAsInt());
  }

  @Test
  @DisplayName("A scene without game or window capture is left untouched")
  void sceneWithoutGameCaptureIsLeftUntouched() {
    this.sender.respond("GetSceneItemList", FakeObsRequestSender.sceneItemList("image_source"));

    new ObsGameCaptureFitter(this.sender).fitToCanvas("Minecraft Toolkit", 1920, 1080).join();

    Assertions.assertEquals(List.of("GetSceneItemList"), this.sender.requestTypes());
    Assertions.assertEquals(
        "Minecraft Toolkit", this.sender.request(0).get("sceneName").getAsString());
  }

  @Test
  @DisplayName("A refused scene item request completes without failing")
  void refusedSceneItemRequestCompletesWithoutFailing() {
    this.sender.fail("GetSceneItemList", "OBS refused the request: not ready");

    Assertions.assertDoesNotThrow(
        () ->
            new ObsGameCaptureFitter(this.sender)
                .fitToCanvas("Minecraft Toolkit", 1920, 1080)
                .join());
  }
}
