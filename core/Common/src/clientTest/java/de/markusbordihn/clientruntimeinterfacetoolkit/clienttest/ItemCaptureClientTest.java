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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemModel;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemModelResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateItemModelGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.function.Executable;

class ItemCaptureClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final String PARAMETER_ITEM = "item";
  private static final String PARAMETER_SIZE = "size";
  private static final String PARAMETER_TRANSFER = "transfer";

  private static final String DIAMOND = "minecraft:diamond";
  private static final String DIAMOND_SPRITE = "minecraft:item/diamond";
  private static final String VANILLA_PACK = "vanilla";

  private static final int CAPTURE_SIZE = 32;
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);

  private static Parameters itemCapture(String item, int size) {
    return Parameters.of(PARAMETER_ITEM, item)
        .with(PARAMETER_SIZE, size)
        .with(PARAMETER_TRANSFER, ImageTransfer.BASE64.wireName());
  }

  private static BufferedImage decode(CaptureImage image) throws IOException {
    byte[] imageBytes = Base64.getDecoder().decode(image.base64().orElseThrow());
    BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(imageBytes));
    Assertions.assertNotNull(decoded, "The reported image bytes did not decode.");
    return decoded;
  }

  private static int alphaAt(BufferedImage image, int x, int y) {
    return image.getRGB(x, y) >>> 24;
  }

  private static void assumeWorldLoaded() {
    if (!ClientScenarios.isRequested()) {
      Assumptions.assumeTrue(
          StatusGetResult.from(CLIENT.status()).worldLoaded(),
          "The running client has no world loaded, both item commands need one.");
      return;
    }

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true));
  }

  private static void assumeNoWorld() {
    Assumptions.assumeFalse(
        ClientScenarios.isRequested(),
        "A client test scenario drives the client into a world it hosts itself.");
  }

  private static void assertRefusedForMissingWorld(Executable command) {
    CommandFailedException refused = Assertions.assertThrows(CommandFailedException.class, command);

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.CAPABILITY_UNAVAILABLE),
        refused.errorCode(),
        refused.getMessage());
    Assertions.assertTrue(
        refused.getMessage().contains("needs a loaded world"), refused.getMessage());
  }

  @Test
  @DisplayName("Without a loaded world both item commands are refused")
  void withoutWorldBothItemCommandsAreRefused() {
    assumeNoWorld();

    assertRefusedForMissingWorld(() -> CLIENT.capture().item(itemCapture(DIAMOND, CAPTURE_SIZE)));
    assertRefusedForMissingWorld(
        () -> CLIENT.state().itemModelGet(Parameters.of(PARAMETER_ITEM, DIAMOND)));
  }

  @Test
  @DisplayName("An item capture is a PNG of the requested size on a clear background")
  void itemCaptureIsAPngOfTheRequestedSize() throws IOException {
    assumeWorldLoaded();

    CaptureImage image = CLIENT.capture().item(itemCapture(DIAMOND, CAPTURE_SIZE)).image();

    Assertions.assertEquals(ImageFormat.PNG.wireName(), image.format(), image.toString());
    Assertions.assertEquals(CAPTURE_SIZE, image.width(), image.toString());
    Assertions.assertEquals(CAPTURE_SIZE, image.height(), image.toString());

    BufferedImage decoded = decode(image);
    Assertions.assertEquals(CAPTURE_SIZE, decoded.getWidth());
    Assertions.assertEquals(CAPTURE_SIZE, decoded.getHeight());
    Assertions.assertEquals(0, alphaAt(decoded, 0, 0), "The corner of the item is not clear.");
    Assertions.assertTrue(
        alphaAt(decoded, CAPTURE_SIZE / 2, CAPTURE_SIZE / 2) > 0, "The item was not drawn.");
  }

  @Test
  @DisplayName("The item model names the sprite and the pack it comes from")
  void itemModelNamesTheSpriteAndItsPack() {
    assumeWorldLoaded();

    StateItemModelGetResult result =
        CLIENT.state().itemModelGet(Parameters.of(PARAMETER_ITEM, DIAMOND));
    Assertions.assertTrue(result.available(), result.toString());

    ItemModel itemModel = result.itemModel();
    Assertions.assertEquals(DIAMOND, itemModel.item());
    Assertions.assertFalse(itemModel.missingModel(), itemModel.toString());

    ItemModelResource sprite =
        itemModel.sprites().stream()
            .filter(resource -> DIAMOND_SPRITE.equals(resource.location()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("No diamond sprite in " + itemModel));
    Assertions.assertTrue(sprite.packs().contains(VANILLA_PACK), sprite.toString());
  }
}
