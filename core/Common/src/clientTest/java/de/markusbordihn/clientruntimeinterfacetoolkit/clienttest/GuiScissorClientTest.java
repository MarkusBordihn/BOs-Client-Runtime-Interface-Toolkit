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

import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureWindow;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class GuiScissorClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String ADVANCEMENTS_BINDING = "key.advancements";
  private static final String ADVANCEMENTS_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.advancements.AdvancementsScreen";
  private static final String ROOT_ADVANCEMENT_TRIGGER = "minecraft:crafting_table";
  private static final String WORLD_SETUP_CAPABILITY = "world.setup";

  // Vanilla AdvancementsScreen: 252x140 window, the tab content starts 9/18 pixels inside it.
  private static final int WINDOW_WIDTH = 252;
  private static final int WINDOW_HEIGHT = 140;
  private static final int CONTENT_LEFT = 9;
  private static final int CONTENT_TOP = 18;
  private static final int CONTENT_WIDTH = 234;
  private static final int CONTENT_HEIGHT = 113;
  private static final int TEXTURE_TILE = 16;
  private static final double COLOR_TOLERANCE = 24.0;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final long RENDER_TICKS = 10;

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);
    CLIENT.await(Until.ticksElapsed(RENDER_TICKS));
  }

  private static BufferedImage decode(Screenshot screenshot) {
    try {
      return ImageIO.read(new ByteArrayInputStream(screenshot.imageBytes()));
    } catch (IOException e) {
      throw new IllegalStateException("Unable to decode " + screenshot + ".", e);
    }
  }

  private static double[] meanColor(
      BufferedImage image,
      double pixelScale,
      int guiLeft,
      int guiTop,
      int guiWidth,
      int guiHeight) {
    int left = (int) Math.ceil(guiLeft * pixelScale);
    int top = (int) Math.ceil(guiTop * pixelScale);
    int right = (int) Math.floor((guiLeft + guiWidth) * pixelScale);
    int bottom = (int) Math.floor((guiTop + guiHeight) * pixelScale);
    double[] sum = new double[3];
    for (int y = top; y < bottom; y++) {
      for (int x = left; x < right; x++) {
        int rgb = image.getRGB(x, y);
        sum[0] += (rgb >> 16) & 0xFF;
        sum[1] += (rgb >> 8) & 0xFF;
        sum[2] += rgb & 0xFF;
      }
    }

    double pixels = (double) (right - left) * (bottom - top);
    return new double[] {sum[0] / pixels, sum[1] / pixels, sum[2] / pixels};
  }

  private static double colorDistance(double[] first, double[] second) {
    return Math.max(
        Math.abs(first[0] - second[0]),
        Math.max(Math.abs(first[1] - second[1]), Math.abs(first[2] - second[2])));
  }

  private static String describe(double[] color) {
    return String.format("(%.0f, %.0f, %.0f)", color[0], color[1], color[2]);
  }

  @AfterEach
  void leaveEveryScreenClosed() {
    if (!ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      return;
    }

    CLIENT.closeAllScreens();
  }

  @Test
  @DisplayName("The advancement tab fills its whole window, edge to edge")
  void advancementTabIsNotClippedByAMisplacedScissor() {
    assumeInputScenario();
    CLIENT.giveItem(ROOT_ADVANCEMENT_TRIGGER);
    CLIENT.pressBindingAndAwaitScreen(
        ADVANCEMENTS_BINDING, Until.screenInstanceOf(ADVANCEMENTS_SCREEN_CLASS));
    CLIENT.await(Until.ticksElapsed(RENDER_TICKS));

    Screenshot screenshot = CLIENT.screenshot();
    CLIENT.saveScreenshot("advancement_tab", screenshot);
    CaptureWindow window = screenshot.window();
    BufferedImage image = decode(screenshot);
    double pixelScale = (double) image.getWidth() / window.guiWidth();
    int contentLeft = (int) (window.guiWidth() - WINDOW_WIDTH) / 2 + CONTENT_LEFT;
    int contentTop = (int) (window.guiHeight() - WINDOW_HEIGHT) / 2 + CONTENT_TOP;
    String context =
        "window "
            + window
            + ", image "
            + image.getWidth()
            + "x"
            + image.getHeight()
            + ", saved at "
            + CLIENT.screenshotDirectory();

    double[] leftEdge =
        meanColor(image, pixelScale, contentLeft, contentTop, TEXTURE_TILE, CONTENT_HEIGHT);
    double[] rightEdge =
        meanColor(
            image,
            pixelScale,
            contentLeft + CONTENT_WIDTH - TEXTURE_TILE,
            contentTop,
            TEXTURE_TILE,
            CONTENT_HEIGHT);
    double[] topEdge =
        meanColor(image, pixelScale, contentLeft, contentTop, CONTENT_WIDTH, TEXTURE_TILE);
    double[] bottomEdge =
        meanColor(
            image,
            pixelScale,
            contentLeft,
            contentTop + CONTENT_HEIGHT - TEXTURE_TILE,
            CONTENT_WIDTH,
            TEXTURE_TILE);

    Assertions.assertAll(
        () ->
            Assertions.assertTrue(
                colorDistance(leftEdge, rightEdge) <= COLOR_TOLERANCE,
                "Left edge "
                    + describe(leftEdge)
                    + " differs from right edge "
                    + describe(rightEdge)
                    + ", "
                    + context),
        () ->
            Assertions.assertTrue(
                colorDistance(topEdge, bottomEdge) <= COLOR_TOLERANCE,
                "Top edge "
                    + describe(topEdge)
                    + " differs from bottom edge "
                    + describe(bottomEdge)
                    + ", "
                    + context));
  }
}
