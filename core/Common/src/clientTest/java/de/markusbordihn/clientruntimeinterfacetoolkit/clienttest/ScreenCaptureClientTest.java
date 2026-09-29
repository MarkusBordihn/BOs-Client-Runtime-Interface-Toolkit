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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CaptureApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Screenshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureComparison;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureCrop;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureWindow;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.BinaryFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.MessageRouter;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.RuntimeProbe;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ScreenCaptureClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_SPACE = "space";
  private static final String PARAMETER_TRANSFER = "transfer";
  private static final String PARAMETER_FORMAT = "format";
  private static final String PARAMETER_MAX_WIDTH = "maxWidth";
  private static final String PARAMETER_KEY = "key";
  private static final String PARAMETER_BASELINE = "baseline";
  private static final String PARAMETER_TOLERANCE = "tolerance";
  private static final String PARAMETER_AWAIT_STABLE = "awaitStable";
  private static final String PARAMETER_FRAMES = "frames";
  private static final String PARAMETER_RETAIN = "retain";
  private static final String PARAMETER_REGION = "region";
  private static final String PARAMETER_X = "x";
  private static final String PARAMETER_Y = "y";
  private static final String PARAMETER_WIDTH = "width";
  private static final String PARAMETER_HEIGHT = "height";

  private static final int BURST_REQUEST_COUNT = 10;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;
  private static final Duration RATE_LIMIT_BACKOFF = Duration.ofMillis(600);
  private static final String SCREENSHOT_DIRECTORY_PROPERTY = "clientruntime.screenshotDirectory";
  private static final String DEFAULT_SCREENSHOT_DIRECTORY = "build/client-screenshots";
  private static final String MENU_EVIDENCE_PREFIX = "menu";
  private static final int DISTINCT_COLOR_MINIMUM = 256;
  private static final int BRIGHTNESS_MINIMUM = 8;
  private static final int BRIGHTNESS_MAXIMUM = 247;
  private static final int TEXT_FRAME_SAFE_WIDTH = 800;
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String INVENTORY_KEY = "e";
  private static final String WINDOW_BINARY_REQUEST_ID = "window-binary";
  private static final int PIXEL_CHANGE_THRESHOLD = 24;
  private static final double CHANGED_PIXEL_RATIO_MINIMUM = 0.5d;
  private static final double HELD_STILL_RATIO_MAXIMUM = 0.05d;
  private static final int STABLE_FRAME_COUNT = 3;

  // Vanilla InventoryScreen panel size. The slot grid starts below the player model, whose arms bob
  // with the game tick; the recipe book, if open, only moves the panel sideways.
  private static final int INVENTORY_PANEL_WIDTH = 176;
  private static final int INVENTORY_PANEL_HEIGHT = 166;
  private static final int INVENTORY_SLOT_GRID_TOP = 84;
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static Parameters params(CoordinateSpace space, ImageTransfer transfer) {
    return Parameters.of()
        .with(PARAMETER_SPACE, space.wireName())
        .with(PARAMETER_TRANSFER, transfer.wireName());
  }

  private static Parameters params(
      CoordinateSpace space, ImageTransfer transfer, ImageFormat format) {
    return params(space, transfer).with(PARAMETER_FORMAT, format.wireName());
  }

  private static Parameters params(
      CoordinateSpace space, ImageTransfer transfer, ImageFormat format, int maxWidth) {
    return params(space, transfer, format).with(PARAMETER_MAX_WIDTH, maxWidth);
  }

  private static byte[] fileSignatureOf(ImageFormat format) {
    return switch (format) {
      case PNG -> new byte[] {(byte) 0x89, 'P', 'N', 'G'};
      case JPEG -> new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
      default -> Assertions.fail(format.wireName() + " has no file signature of its own.");
    };
  }

  private static int base64Length(byte[] imageBytes) {
    return Base64.getEncoder().encodeToString(imageBytes).length();
  }

  private static Path evidenceFile(String name, String extension) {
    String prefix =
        ClientScenarios.isRequested() ? ClientScenarios.requested().id() : MENU_EVIDENCE_PREFIX;

    return Path.of(System.getProperty(SCREENSHOT_DIRECTORY_PROPERTY, DEFAULT_SCREENSHOT_DIRECTORY))
        .resolve(prefix + "-" + name + "." + extension);
  }

  private static Path save(Screenshot screenshot, String name) {
    return screenshot.writeTo(evidenceFile(name, screenshot.format()));
  }

  private static Path save(byte[] imageBytes, String name, String extension) throws IOException {
    Path file = evidenceFile(name, extension);
    Files.createDirectories(file.getParent());
    Files.write(file, imageBytes);

    return file;
  }

  private static int distinctColorCount(BufferedImage image, int limit) {
    Set<Integer> colors = new HashSet<>();
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        colors.add(image.getRGB(x, y));
        if (colors.size() >= limit) {
          return colors.size();
        }
      }
    }

    return colors.size();
  }

  private static double meanBrightness(BufferedImage image) {
    long channelTotal = 0L;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        int pixel = image.getRGB(x, y);
        channelTotal += (pixel >> 16 & 0xFF) + (pixel >> 8 & 0xFF) + (pixel & 0xFF);
      }
    }

    return channelTotal / (3.0 * image.getWidth() * image.getHeight());
  }

  private static int transparentPixelCount(BufferedImage image) {
    int transparentCount = 0;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        if ((image.getRGB(x, y) >>> 24) != 0xFF) {
          transparentCount++;
        }
      }
    }

    return transparentCount;
  }

  private static double changedPixelRatio(BufferedImage before, BufferedImage after) {
    Assertions.assertEquals(before.getWidth(), after.getWidth(), "Compared widths");
    Assertions.assertEquals(before.getHeight(), after.getHeight(), "Compared heights");

    int changedCount = 0;
    for (int y = 0; y < before.getHeight(); y++) {
      for (int x = 0; x < before.getWidth(); x++) {
        if (channelDistance(before.getRGB(x, y), after.getRGB(x, y)) > PIXEL_CHANGE_THRESHOLD) {
          changedCount++;
        }
      }
    }

    return changedCount / (double) (before.getWidth() * before.getHeight());
  }

  private static int channelDistance(int before, int after) {
    return Math.max(
        Math.abs((before >> 16 & 0xFF) - (after >> 16 & 0xFF)),
        Math.max(
            Math.abs((before >> 8 & 0xFF) - (after >> 8 & 0xFF)),
            Math.abs((before & 0xFF) - (after & 0xFF))));
  }

  private static BufferedImage decode(byte[] imageBytes) throws IOException {
    BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
    Assertions.assertNotNull(image, "The reported image bytes did not decode.");

    return image;
  }

  private static void assertOutgrowsATextFrame(
      byte[] imageBytes, BufferedImage decoded, Path evidence) {
    int base64Length = base64Length(imageBytes);
    Assertions.assertTrue(
        base64Length > ToolkitConfig.MAX_TEXT_FRAME_BYTES,
        "A full window capture of "
            + decoded.getWidth()
            + "x"
            + decoded.getHeight()
            + " is only "
            + base64Length
            + " base64 characters and would still fit into a text frame, so nothing here needs the"
            + " binary transfer any more, see "
            + evidence);
  }

  private static boolean isRateLimited(JsonValue message) {
    return MessageRouter.TYPE_ERROR.equals(message.optionalString("type").orElse(""))
        && ApiErrorCode.RATE_LIMITED.name().equals(message.get("error").string("code"));
  }

  private static RuntimeProbe authenticatedProbe() {
    RuntimeProbe probe = RuntimeProbe.authenticated(CLIENT.session());
    Assertions.assertEquals(MessageRouter.TYPE_AUTH_OK, probe.receive().string("type"));

    return probe;
  }

  private static JsonValue screenshotOnTheWire(
      RuntimeProbe probe, String requestId, Parameters parameters) throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      probe.sendRequest(requestId, CaptureApi.COMMAND_SCREENSHOT, parameters);

      JsonValue message = probe.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF.toMillis());
        continue;
      }

      Assertions.assertEquals(
          MessageRouter.TYPE_RESPONSE, message.string("type"), message.toString());

      return message.get("result");
    }

    return Assertions.fail("The screenshot stayed rate limited for every attempt.");
  }

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static CaptureImage retainedGuiFrame() {
    return CLIENT.capture().screenshot(params(CoordinateSpace.GUI, ImageTransfer.RETAIN)).image();
  }

  private static Parameters inventorySlotGrid(CaptureImage image) {
    long panelTop = (image.height() - INVENTORY_PANEL_HEIGHT) / 2;
    return Parameters.of()
        .with(PARAMETER_X, (image.width() - INVENTORY_PANEL_WIDTH) / 2)
        .with(PARAMETER_Y, panelTop + INVENTORY_SLOT_GRID_TOP)
        .with(PARAMETER_WIDTH, INVENTORY_PANEL_WIDTH)
        .with(PARAMETER_HEIGHT, INVENTORY_PANEL_HEIGHT - INVENTORY_SLOT_GRID_TOP);
  }

  private static Screen screen() {
    return CLIENT.state().screenGet().screen();
  }

  private static void closeOpenScreen() {
    if (!screen().open()) {
      return;
    }

    CLIENT.closeScreen();
    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static void openInventory() {
    CLIENT.input().key(Parameters.of(PARAMETER_KEY, INVENTORY_KEY));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(INVENTORY_SCREEN_ID));
  }

  @AfterEach
  void leaveTheInventoryClosed() {
    if (!ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      return;
    }

    if (Optional.of(INVENTORY_SCREEN_ID).equals(screen().id())) {
      closeOpenScreen();
    }
  }

  @Test
  @DisplayName("TC-012 A GUI space screenshot decodes and matches the reported GUI size")
  void guiScreenshotMatchesTheGuiSize() throws IOException {
    Screenshot screenshot = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64));
    CaptureImage image = screenshot.image();
    CaptureWindow window = screenshot.window();

    Assertions.assertEquals(ImageFormat.PNG.wireName(), image.format());
    Assertions.assertEquals(CoordinateSpace.GUI.wireName(), image.space());
    Assertions.assertEquals(window.guiWidth(), image.width());
    Assertions.assertEquals(window.guiHeight(), image.height());

    BufferedImage decoded = decode(screenshot.imageBytes());
    Assertions.assertEquals(window.guiWidth(), decoded.getWidth());
    Assertions.assertEquals(window.guiHeight(), decoded.getHeight());
  }

  @Test
  @DisplayName("TC-012 The captured screen matches the one state.screen.get reports")
  void capturedScreenMatchesTheScreenState() {
    CaptureScreen captured =
        CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64)).screen();
    Screen reported = screen();

    Assertions.assertEquals(reported.open(), captured.open());
    if (reported.open()) {
      Assertions.assertEquals(reported.id(), captured.id());
    }
  }

  @Test
  @DisplayName("TC-012 A window space capture arrives as a binary frame of the full window")
  void windowScreenshotArrivesAsABinaryFrame() throws IOException, InterruptedException {
    try (RuntimeProbe probe = authenticatedProbe()) {
      JsonValue result =
          screenshotOnTheWire(
              probe,
              WINDOW_BINARY_REQUEST_ID,
              params(CoordinateSpace.WINDOW, ImageTransfer.BINARY));
      JsonValue image = result.get("image");
      JsonValue window = result.get("window");

      Assertions.assertFalse(image.has("base64"), "A text frame carried image bytes.");
      Assertions.assertEquals(window.integer("width"), image.integer("width"));
      Assertions.assertEquals(window.integer("height"), image.integer("height"));

      BinaryFrame frame = BinaryFrame.parse(probe.receiveBinary());
      Assertions.assertEquals(image.string("frameId"), frame.frameId());
      Assertions.assertEquals(WINDOW_BINARY_REQUEST_ID, frame.requestId());
      Assertions.assertEquals(image.string("format"), frame.format());
      Assertions.assertEquals(image.integer("byteCount"), frame.imageBytes().length);
      Assertions.assertEquals(frame.byteCount(), frame.imageBytes().length);

      BufferedImage decoded = decode(frame.imageBytes());
      Assertions.assertEquals(window.integer("width"), decoded.getWidth());
      Assertions.assertEquals(window.integer("height"), decoded.getHeight());

      Path evidence = save(frame.imageBytes(), "window", frame.format());
      if (!ClientScenarios.isRequested()) {
        assertOutgrowsATextFrame(frame.imageBytes(), decoded, evidence);
      }
    }
  }

  @Test
  @DisplayName("TC-012 The binary and the base64 transfer carry the same image")
  void bothTransfersCarryTheSameImage() throws IOException {
    Screenshot binary = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BINARY));
    Screenshot base64 = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64));

    Assertions.assertEquals(Optional.empty(), binary.image().base64(), binary.toString());
    Assertions.assertEquals(Optional.empty(), base64.image().frameId(), base64.toString());

    BufferedImage fromBinaryFrame = decode(binary.imageBytes());
    BufferedImage fromTextFrame = decode(base64.imageBytes());

    Assertions.assertEquals(fromBinaryFrame.getWidth(), fromTextFrame.getWidth());
    Assertions.assertEquals(fromBinaryFrame.getHeight(), fromTextFrame.getHeight());
    Assertions.assertEquals(binary.image().scale(), base64.image().scale());
  }

  @Test
  @DisplayName("TC-012 A capture carries rendered content and is kept as evidence")
  void captureCarriesRenderedContent() throws IOException {
    Screenshot screenshot = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64));
    BufferedImage decoded = decode(screenshot.imageBytes());
    Path evidence = save(screenshot, "gui");

    Assertions.assertEquals(
        0, transparentPixelCount(decoded), "The capture is not fully opaque, see " + evidence);

    int distinctColors = distinctColorCount(decoded, DISTINCT_COLOR_MINIMUM);
    Assertions.assertTrue(
        distinctColors >= DISTINCT_COLOR_MINIMUM,
        "The capture shows only "
            + distinctColors
            + " distinct colors and is not a rendered frame, see "
            + evidence);

    double brightness = meanBrightness(decoded);
    Assertions.assertTrue(
        brightness > BRIGHTNESS_MINIMUM && brightness < BRIGHTNESS_MAXIMUM,
        "The capture has a mean brightness of " + brightness + ", see " + evidence);
  }

  @Test
  @DisplayName("TC-012 A capture with an open screen shows the screen, not the frame below it")
  void captureWithAnOpenScreenShowsTheScreen() throws IOException {
    assumeInputScenario();
    closeOpenScreen();

    Screenshot withoutScreen = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64));
    Path withoutScreenEvidence = save(withoutScreen, "gui-without-screen");

    openInventory();

    Screenshot withScreen = CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64));
    Assertions.assertEquals(
        Optional.of(INVENTORY_SCREEN_ID), withScreen.screen().id(), withScreen.toString());

    Path withScreenEvidence = save(withScreen, "gui-with-screen");

    double changedRatio =
        changedPixelRatio(decode(withoutScreen.imageBytes()), decode(withScreen.imageBytes()));
    Assertions.assertTrue(
        changedRatio >= CHANGED_PIXEL_RATIO_MINIMUM,
        "Only "
            + Math.round(changedRatio * 100.0)
            + "% of the pixels changed when the inventory opened, so the capture shows the frame"
            + " rendered before the screen, compare "
            + withoutScreenEvidence
            + " and "
            + withScreenEvidence);
  }

  @Test
  @DisplayName("TC-012 An auto capture answers with the format the encoder settled on")
  void autoCaptureAnswersWithTheResolvedFormat() throws IOException {
    Screenshot screenshot =
        CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64, ImageFormat.AUTO));
    String format = screenshot.format();

    Assertions.assertNotEquals(ImageFormat.AUTO.wireName(), format);
    Assertions.assertTrue(
        List.of(ImageFormat.PNG.wireName(), ImageFormat.JPEG.wireName()).contains(format), format);

    BufferedImage decoded = decode(screenshot.imageBytes());
    Path evidence = save(screenshot, "auto");

    Assertions.assertEquals(screenshot.image().width(), decoded.getWidth(), evidence + "");
    Assertions.assertEquals(screenshot.image().height(), decoded.getHeight(), evidence + "");
    Assertions.assertEquals(
        screenshot.image().byteCount().orElseThrow(), screenshot.imageBytes().length);
  }

  @ParameterizedTest
  @EnumSource(names = {"PNG", "JPEG"})
  @DisplayName("TC-012 A capture arrives in the requested format")
  void captureArrivesInTheRequestedFormat(ImageFormat format) throws IOException {
    Screenshot screenshot =
        CLIENT.screenshot(params(CoordinateSpace.GUI, ImageTransfer.BASE64, format));

    Assertions.assertEquals(format.wireName(), screenshot.format());

    Path evidence = save(screenshot, "gui-" + format.wireName());
    byte[] signature = fileSignatureOf(format);
    Assertions.assertArrayEquals(
        signature,
        Arrays.copyOf(screenshot.imageBytes(), signature.length),
        "The bytes do not carry the " + format.wireName() + " signature, see " + evidence);

    BufferedImage decoded = decode(screenshot.imageBytes());
    Assertions.assertEquals(screenshot.image().width(), decoded.getWidth(), evidence + "");
    Assertions.assertEquals(screenshot.image().height(), decoded.getHeight(), evidence + "");
    Assertions.assertEquals(
        screenshot.image().byteCount().orElseThrow(), screenshot.imageBytes().length);
  }

  @Test
  @DisplayName("TC-012 An 800 pixel wide auto capture of the window fits a text frame")
  void smallAutoCaptureFitsATextFrame() throws IOException {
    Screenshot screenshot =
        CLIENT.screenshot(
            params(
                CoordinateSpace.WINDOW,
                ImageTransfer.BASE64,
                ImageFormat.AUTO,
                TEXT_FRAME_SAFE_WIDTH));

    Assertions.assertTrue(
        screenshot.image().width() <= TEXT_FRAME_SAFE_WIDTH,
        "The capture came back " + screenshot.image().width() + " pixels wide.");

    Path evidence = save(screenshot, "window-auto-800");
    int base64Length = base64Length(screenshot.imageBytes());
    Assertions.assertTrue(
        base64Length <= ToolkitConfig.MAX_TEXT_FRAME_BYTES,
        "The capture is " + base64Length + " base64 characters, see " + evidence);

    BufferedImage decoded = decode(screenshot.imageBytes());
    Assertions.assertEquals(screenshot.image().width(), decoded.getWidth(), evidence + "");
    Assertions.assertEquals(screenshot.image().height(), decoded.getHeight(), evidence + "");
  }

  @Test
  @DisplayName("TC-012 A full window PNG too large for a text frame is refused, not truncated")
  void oversizedPngIsRefused() throws IOException {
    Screenshot screenshot;
    try {
      screenshot =
          CLIENT.screenshot(params(CoordinateSpace.WINDOW, ImageTransfer.BASE64, ImageFormat.PNG));
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.PAYLOAD_TOO_LARGE), e.errorCode(), e.getMessage());
      return;
    }

    Assertions.assertEquals(ImageFormat.PNG.wireName(), screenshot.format());

    int base64Length = base64Length(screenshot.imageBytes());
    Assertions.assertTrue(
        base64Length <= ToolkitConfig.MAX_TEXT_FRAME_BYTES,
        "A capture of " + base64Length + " base64 characters was answered anyway.");
    decode(screenshot.imageBytes());
  }

  @Test
  @DisplayName("TC-012 A burst of screenshot requests is rate limited")
  void screenshotBurstIsRateLimited() {
    try (RuntimeProbe probe = authenticatedProbe()) {
      Parameters parameters = params(CoordinateSpace.GUI, ImageTransfer.BASE64);
      for (int request = 0; request < BURST_REQUEST_COUNT; request++) {
        probe.sendRequest("burst-" + request, CaptureApi.COMMAND_SCREENSHOT, parameters);
      }

      int rateLimitedCount = 0;
      int acceptedCount = 0;
      for (int request = 0; request < BURST_REQUEST_COUNT; request++) {
        if (isRateLimited(probe.receive())) {
          rateLimitedCount++;
          continue;
        }

        acceptedCount++;
      }

      Assertions.assertTrue(rateLimitedCount > 0, "The burst was never rate limited.");
      Assertions.assertTrue(
          acceptedCount < BURST_REQUEST_COUNT,
          "The burst was answered " + acceptedCount + " times without a refusal.");
    }
  }

  @Test
  @DisplayName("TC-012 A comparison with a retained frame reports where the inventory opened")
  void comparisonReportsWhereTheInventoryOpened() {
    assumeInputScenario();
    closeOpenScreen();

    CaptureImage baseline = retainedGuiFrame();
    Assertions.assertTrue(baseline.byteCount().isEmpty(), baseline.toString());

    openInventory();

    CaptureComparison opened =
        CLIENT
            .capture()
            .compare(
                Parameters.of(PARAMETER_BASELINE, baseline.frameId().orElseThrow())
                    .with(PARAMETER_RETAIN, true))
            .comparison();
    CaptureCrop changedBounds = opened.changedBounds().orElseThrow();
    Assertions.assertTrue(opened.changedRatio() >= CHANGED_PIXEL_RATIO_MINIMUM, opened.toString());
    Assertions.assertTrue(
        changedBounds.x() + changedBounds.width() <= baseline.width(), opened.toString());
    Assertions.assertTrue(
        changedBounds.y() + changedBounds.height() <= baseline.height(), opened.toString());

    CaptureComparison heldStill =
        CLIENT
            .capture()
            .compare(
                Parameters.of(PARAMETER_BASELINE, opened.frameId().orElseThrow())
                    .with(PARAMETER_TOLERANCE, PIXEL_CHANGE_THRESHOLD)
                    .with(PARAMETER_REGION, inventorySlotGrid(baseline))
                    .with(
                        PARAMETER_AWAIT_STABLE,
                        Parameters.of().with(PARAMETER_FRAMES, STABLE_FRAME_COUNT)))
            .comparison();
    Assertions.assertTrue(
        heldStill.capturedFrames().orElseThrow() >= STABLE_FRAME_COUNT, heldStill.toString());
    Assertions.assertTrue(
        heldStill.changedRatio() <= HELD_STILL_RATIO_MAXIMUM, heldStill.toString());
  }
}
