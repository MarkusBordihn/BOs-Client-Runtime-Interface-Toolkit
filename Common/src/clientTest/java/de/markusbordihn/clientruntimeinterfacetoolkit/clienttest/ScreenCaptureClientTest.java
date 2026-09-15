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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.BinaryFrameWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ScreenCaptureClientTest {

  private static final int BURST_REQUEST_COUNT = 10;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 600L;
  private static final String SCREENSHOT_DIRECTORY_PROPERTY = "clientruntime.screenshotDirectory";
  private static final String SCENARIO_PROPERTY = "clientruntime.testScenario";
  private static final String DEFAULT_SCREENSHOT_DIRECTORY = "build/client-screenshots";
  private static final int DISTINCT_COLOR_MINIMUM = 256;
  private static final int BRIGHTNESS_MINIMUM = 8;
  private static final int BRIGHTNESS_MAXIMUM = 247;
  private static final int TEXT_FRAME_SAFE_WIDTH = 800;
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String INVENTORY_KEY = "e";
  private static final int PIXEL_CHANGE_THRESHOLD = 24;
  private static final double CHANGED_PIXEL_RATIO_MINIMUM = 0.5d;
  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static JsonObject params(CoordinateSpace space, ImageTransfer transfer) {
    JsonObject params = new JsonObject();
    params.addProperty("space", space.wireName());
    params.addProperty("transfer", transfer.wireName());
    return params;
  }

  private static JsonObject params(
      CoordinateSpace space, ImageTransfer transfer, ImageFormat format) {
    JsonObject params = params(space, transfer);
    params.addProperty("format", format.wireName());
    return params;
  }

  private static JsonObject params(
      CoordinateSpace space, ImageTransfer transfer, ImageFormat format, int maxWidth) {
    JsonObject params = params(space, transfer, format);
    params.addProperty("maxWidth", maxWidth);
    return params;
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

  private static String scenario() {
    return System.getProperty(SCENARIO_PROPERTY, "").trim();
  }

  private static Path saveScreenshot(String name, String extension, byte[] imageBytes)
      throws IOException {
    String scenario = scenario();
    Path directory =
        Path.of(System.getProperty(SCREENSHOT_DIRECTORY_PROPERTY, DEFAULT_SCREENSHOT_DIRECTORY));
    Files.createDirectories(directory);

    Path file =
        directory.resolve((scenario.isEmpty() ? "menu" : scenario) + "-" + name + "." + extension);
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

  private static JsonObject keyParams(String keyName) {
    JsonObject params = new JsonObject();
    params.addProperty("key", keyName);
    return params;
  }

  private static String screenId(JsonObject screen) {
    if (!screen.has("id")) {
      return "";
    }

    return screen.get("id").getAsString();
  }

  private static BufferedImage decode(byte[] imageBytes) throws IOException {
    BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
    Assertions.assertNotNull(image, "The reported image bytes did not decode.");

    return image;
  }

  private static byte[] imageBytesOf(JsonObject image) {
    return Base64.getDecoder().decode(image.get("base64").getAsString());
  }

  private static JsonObject binaryFrameHeader(byte[] frame) {
    Assertions.assertArrayEquals(
        BinaryFrameWriter.MAGIC, Arrays.copyOf(frame, BinaryFrameWriter.MAGIC.length));
    ByteBuffer buffer = ByteBuffer.wrap(frame);
    Assertions.assertEquals(
        BinaryFrameWriter.LAYOUT_VERSION, buffer.get(BinaryFrameWriter.MAGIC.length));

    int headerLength = buffer.getShort(BinaryFrameWriter.MAGIC.length + 1) & 0xFFFF;
    String header =
        new String(
            frame, BinaryFrameWriter.HEADER_PREFIX_BYTES, headerLength, StandardCharsets.UTF_8);

    return JsonParser.parseString(header).getAsJsonObject();
  }

  private static byte[] binaryFrameImageBytes(byte[] frame) {
    int headerLength = ByteBuffer.wrap(frame).getShort(BinaryFrameWriter.MAGIC.length + 1) & 0xFFFF;

    return Arrays.copyOfRange(
        frame, BinaryFrameWriter.HEADER_PREFIX_BYTES + headerLength, frame.length);
  }

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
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

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-012 A GUI space screenshot decodes and matches the reported GUI size")
  void guiScreenshotMatchesTheGuiSize() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64));
      JsonObject image = result.getAsJsonObject("image");
      JsonObject window = result.getAsJsonObject("window");

      Assertions.assertEquals(ImageFormat.PNG.wireName(), image.get("format").getAsString());
      Assertions.assertEquals(CoordinateSpace.GUI.wireName(), image.get("space").getAsString());
      Assertions.assertEquals(window.get("guiWidth").getAsInt(), image.get("width").getAsInt());
      Assertions.assertEquals(window.get("guiHeight").getAsInt(), image.get("height").getAsInt());

      BufferedImage decoded = decode(imageBytesOf(image));
      Assertions.assertEquals(window.get("guiWidth").getAsInt(), decoded.getWidth());
      Assertions.assertEquals(window.get("guiHeight").getAsInt(), decoded.getHeight());
    }
  }

  @Test
  @DisplayName("TC-012 The captured screen matches the one state.screen.get reports")
  void capturedScreenMatchesTheScreenState() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject captured =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64))
              .getAsJsonObject("screen");

      webSocket.sendRequest("screen-state", ScreenStateCommandHandler.COMMAND);
      JsonObject message = webSocket.receive();
      Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
      JsonObject reported = message.getAsJsonObject("result").getAsJsonObject("screen");

      Assertions.assertEquals(
          reported.get("open").getAsBoolean(), captured.get("open").getAsBoolean());
      if (reported.get("open").getAsBoolean()) {
        Assertions.assertEquals(reported.get("id").getAsString(), captured.get("id").getAsString());
      }
    }
  }

  @Test
  @DisplayName("TC-012 A window space capture arrives as a binary frame of the full window")
  void windowScreenshotArrivesAsABinaryFrame() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result =
          this.requestScreenshot(webSocket, params(CoordinateSpace.WINDOW, ImageTransfer.BINARY));
      JsonObject image = result.getAsJsonObject("image");
      JsonObject window = result.getAsJsonObject("window");

      Assertions.assertFalse(image.has("base64"), "A text frame carried image bytes.");
      Assertions.assertEquals(window.get("width").getAsInt(), image.get("width").getAsInt());
      Assertions.assertEquals(window.get("height").getAsInt(), image.get("height").getAsInt());

      byte[] frame = webSocket.receiveBinaryFrame();
      JsonObject header = binaryFrameHeader(frame);
      Assertions.assertEquals(
          image.get("frameId").getAsString(), header.get("frameId").getAsString());
      Assertions.assertEquals("window-binary", header.get("id").getAsString());
      Assertions.assertEquals(
          image.get("format").getAsString(), header.get("format").getAsString());

      byte[] imageBytes = binaryFrameImageBytes(frame);
      Assertions.assertEquals(image.get("byteCount").getAsInt(), imageBytes.length);
      Assertions.assertEquals(header.get("byteCount").getAsInt(), imageBytes.length);

      BufferedImage decoded = decode(imageBytes);
      Assertions.assertEquals(window.get("width").getAsInt(), decoded.getWidth());
      Assertions.assertEquals(window.get("height").getAsInt(), decoded.getHeight());

      Path evidence = saveScreenshot("window", image.get("format").getAsString(), imageBytes);

      boolean showsTheTitleScreenPanorama = scenario().isEmpty();
      if (showsTheTitleScreenPanorama) {
        assertOutgrowsATextFrame(imageBytes, decoded, evidence);
      }
    }
  }

  @Test
  @DisplayName("TC-012 The binary and the base64 transfer carry the same image")
  void bothTransfersCarryTheSameImage() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject binaryResult =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BINARY));
      BufferedImage fromBinaryFrame = decode(binaryFrameImageBytes(webSocket.receiveBinaryFrame()));

      JsonObject base64Result =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64));
      BufferedImage fromTextFrame = decode(imageBytesOf(base64Result.getAsJsonObject("image")));

      Assertions.assertEquals(fromBinaryFrame.getWidth(), fromTextFrame.getWidth());
      Assertions.assertEquals(fromBinaryFrame.getHeight(), fromTextFrame.getHeight());
      Assertions.assertEquals(
          binaryResult.getAsJsonObject("image").get("scale").getAsDouble(),
          base64Result.getAsJsonObject("image").get("scale").getAsDouble());
    }
  }

  @Test
  @DisplayName("TC-012 A capture carries rendered content and is kept as evidence")
  void captureCarriesRenderedContent() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject image =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64))
              .getAsJsonObject("image");
      byte[] imageBytes = imageBytesOf(image);
      BufferedImage decoded = decode(imageBytes);
      Path evidence = saveScreenshot("gui", image.get("format").getAsString(), imageBytes);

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
  }

  @Test
  @DisplayName("TC-012 A capture with an open screen shows the screen, not the frame below it")
  void captureWithAnOpenScreenShowsTheScreen() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      byte[] withoutScreenBytes =
          imageBytesOf(
              this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64))
                  .getAsJsonObject("image"));
      Path withoutScreenEvidence =
          saveScreenshot("gui-without-screen", ImageFormat.PNG.wireName(), withoutScreenBytes);

      this.openInventory(webSocket);

      JsonObject result =
          this.requestScreenshot(webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64));
      Assertions.assertEquals(
          INVENTORY_SCREEN_ID, screenId(result.getAsJsonObject("screen")), result.toString());

      byte[] withScreenBytes = imageBytesOf(result.getAsJsonObject("image"));
      Path withScreenEvidence =
          saveScreenshot("gui-with-screen", ImageFormat.PNG.wireName(), withScreenBytes);

      double changedRatio = changedPixelRatio(decode(withoutScreenBytes), decode(withScreenBytes));
      Assertions.assertTrue(
          changedRatio >= CHANGED_PIXEL_RATIO_MINIMUM,
          "Only "
              + Math.round(changedRatio * 100.0)
              + "% of the pixels changed when the inventory opened, so the capture shows the frame"
              + " rendered before the screen, compare "
              + withoutScreenEvidence
              + " and "
              + withScreenEvidence);

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("TC-012 An auto capture answers with the format the encoder settled on")
  void autoCaptureAnswersWithTheResolvedFormat() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject image =
          this.requestScreenshot(
                  webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64, ImageFormat.AUTO))
              .getAsJsonObject("image");
      String format = image.get("format").getAsString();

      Assertions.assertNotEquals(ImageFormat.AUTO.wireName(), format);
      Assertions.assertTrue(
          List.of(ImageFormat.PNG.wireName(), ImageFormat.JPEG.wireName()).contains(format),
          format);

      byte[] imageBytes = imageBytesOf(image);
      BufferedImage decoded = decode(imageBytes);
      Path evidence = saveScreenshot("auto", format, imageBytes);

      Assertions.assertEquals(image.get("width").getAsInt(), decoded.getWidth(), evidence + "");
      Assertions.assertEquals(image.get("height").getAsInt(), decoded.getHeight(), evidence + "");
      Assertions.assertEquals(image.get("byteCount").getAsInt(), imageBytes.length);
    }
  }

  @ParameterizedTest
  @EnumSource(names = {"PNG", "JPEG"})
  @DisplayName("TC-012 A capture arrives in the requested format")
  void captureArrivesInTheRequestedFormat(ImageFormat format)
      throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject image =
          this.requestScreenshot(
                  webSocket, params(CoordinateSpace.GUI, ImageTransfer.BASE64, format))
              .getAsJsonObject("image");

      Assertions.assertEquals(format.wireName(), image.get("format").getAsString());

      byte[] imageBytes = imageBytesOf(image);
      Path evidence = saveScreenshot("gui-" + format.wireName(), format.wireName(), imageBytes);
      byte[] signature = fileSignatureOf(format);
      Assertions.assertArrayEquals(
          signature,
          Arrays.copyOf(imageBytes, signature.length),
          "The bytes do not carry the " + format.wireName() + " signature, see " + evidence);

      BufferedImage decoded = decode(imageBytes);
      Assertions.assertEquals(image.get("width").getAsInt(), decoded.getWidth(), evidence + "");
      Assertions.assertEquals(image.get("height").getAsInt(), decoded.getHeight(), evidence + "");
      Assertions.assertEquals(image.get("byteCount").getAsInt(), imageBytes.length);
    }
  }

  @Test
  @DisplayName("TC-012 An 800 pixel wide auto capture of the window fits a text frame")
  void smallAutoCaptureFitsATextFrame() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject image =
          this.requestScreenshot(
                  webSocket,
                  params(
                      CoordinateSpace.WINDOW,
                      ImageTransfer.BASE64,
                      ImageFormat.AUTO,
                      TEXT_FRAME_SAFE_WIDTH))
              .getAsJsonObject("image");

      Assertions.assertTrue(
          image.get("width").getAsInt() <= TEXT_FRAME_SAFE_WIDTH,
          "The capture came back " + image.get("width").getAsInt() + " pixels wide.");

      byte[] imageBytes = imageBytesOf(image);
      Path evidence =
          saveScreenshot("window-auto-800", image.get("format").getAsString(), imageBytes);
      Assertions.assertTrue(
          base64Length(imageBytes) <= ToolkitConfig.MAX_TEXT_FRAME_BYTES,
          "The capture is " + base64Length(imageBytes) + " base64 characters, see " + evidence);

      BufferedImage decoded = decode(imageBytes);
      Assertions.assertEquals(image.get("width").getAsInt(), decoded.getWidth(), evidence + "");
      Assertions.assertEquals(image.get("height").getAsInt(), decoded.getHeight(), evidence + "");
    }
  }

  @Test
  @DisplayName("TC-012 A full window PNG too large for a text frame is refused, not truncated")
  void oversizedPngIsRefused() throws IOException, InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject message =
          this.awaitScreenshotMessage(
              webSocket, params(CoordinateSpace.WINDOW, ImageTransfer.BASE64, ImageFormat.PNG));

      if ("error".equals(message.get("type").getAsString())) {
        Assertions.assertEquals(
            ApiErrorCode.PAYLOAD_TOO_LARGE.name(),
            message.getAsJsonObject("error").get("code").getAsString(),
            message.toString());
        return;
      }

      JsonObject image = message.getAsJsonObject("result").getAsJsonObject("image");
      Assertions.assertEquals(ImageFormat.PNG.wireName(), image.get("format").getAsString());

      byte[] imageBytes = imageBytesOf(image);
      Assertions.assertTrue(
          base64Length(imageBytes) <= ToolkitConfig.MAX_TEXT_FRAME_BYTES,
          "A capture of " + base64Length(imageBytes) + " base64 characters was answered anyway.");
      decode(imageBytes);
    }
  }

  @Test
  @DisplayName("TC-012 A burst of screenshot requests is rate limited")
  void screenshotBurstIsRateLimited() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject params = params(CoordinateSpace.GUI, ImageTransfer.BASE64);
      for (int request = 0; request < BURST_REQUEST_COUNT; request++) {
        webSocket.sendRequest("burst-" + request, ScreenshotCommandHandler.COMMAND, params);
      }

      int rateLimitedCount = 0;
      int acceptedCount = 0;
      for (int request = 0; request < BURST_REQUEST_COUNT; request++) {
        if (isRateLimited(webSocket.receive())) {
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

  private void assumeInputScenario() throws IOException, InterruptedException {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
    while (!this.playerIsInAWorld()) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The input client test scenario did not load its world in time.");
      Thread.sleep(POLL_INTERVAL_MILLIS);
    }
  }

  private boolean playerIsInAWorld() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.statusUri())
                .header("Authorization", this.client.bearerHeader())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    Assertions.assertEquals(200, response.statusCode());

    JsonObject status = JsonParser.parseString(response.body()).getAsJsonObject();

    return status.get("worldLoaded").getAsBoolean() && status.get("playerAvailable").getAsBoolean();
  }

  private void openInventory(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject pressed = this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(INVENTORY_KEY));
    Assertions.assertEquals("response", pressed.get("type").getAsString(), pressed.toString());
    this.awaitScreen(
        webSocket, screen -> INVENTORY_SCREEN_ID.equals(screenId(screen)), "the inventory open");
  }

  private void closeOpenScreen(ClientWebSocket webSocket) throws InterruptedException {
    if (!this.screenState(webSocket).get("open").getAsBoolean()) {
      return;
    }

    this.exchange(webSocket, GuiCloseAction.COMMAND);
    this.awaitScreen(
        webSocket, screen -> !screen.get("open").getAsBoolean(), "every screen closed");
  }

  private void awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    JsonObject screen = this.screenState(webSocket);
    while (!matches.test(screen)) {
      if (System.currentTimeMillis() > deadline) {
        Assertions.fail("The client never reported " + expectation + ", last report " + screen);
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      screen = this.screenState(webSocket);
    }
  }

  private JsonObject screenState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject message = this.exchange(webSocket, ScreenStateCommandHandler.COMMAND);
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result").getAsJsonObject("screen");
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    return this.exchangeWith(webSocket, command, () -> webSocket.sendRequest(command, command));
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    return this.exchangeWith(
        webSocket, command, () -> webSocket.sendRequest(command, command, params));
  }

  private JsonObject exchangeWith(ClientWebSocket webSocket, String command, Runnable sender)
      throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      sender.run();

      JsonObject message = webSocket.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      return message;
    }

    return Assertions.fail("The command " + command + " stayed rate limited for every attempt.");
  }

  private ClientWebSocket openSession() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private JsonObject requestScreenshot(ClientWebSocket webSocket, JsonObject params)
      throws InterruptedException {
    JsonObject message = this.awaitScreenshotMessage(webSocket, params);
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());
    Assertions.assertEquals(ScreenshotCommandHandler.COMMAND, message.get("command").getAsString());

    return message.getAsJsonObject("result");
  }

  private JsonObject awaitScreenshotMessage(ClientWebSocket webSocket, JsonObject params)
      throws InterruptedException {
    String requestId =
        params.get("space").getAsString()
            + "-"
            + params.get("transfer").getAsString()
            + (params.has("format") ? "-" + params.get("format").getAsString() : "")
            + (params.has("maxWidth") ? "-" + params.get("maxWidth").getAsInt() : "");
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      webSocket.sendRequest(requestId, ScreenshotCommandHandler.COMMAND, params);

      JsonObject message = webSocket.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      return message;
    }

    return Assertions.fail("The screenshot stayed rate limited for every attempt.");
  }
}
