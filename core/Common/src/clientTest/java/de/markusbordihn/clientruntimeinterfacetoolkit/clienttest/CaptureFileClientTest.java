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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCropField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.HttpEndpointHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CaptureFileClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_SPACE = "space";
  private static final String PARAMETER_TRANSFER = "transfer";
  private static final String PARAMETER_FORMAT = "format";
  private static final String PARAMETER_CROP = "crop";

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String CONTENT_TYPE_HEADER = "Content-Type";
  private static final String PNG_CONTENT_TYPE = "image/png";
  private static final String CAPTURES_DIRECTORY_SEGMENT = "captures/";

  private static final int CROP_ORIGIN = 8;
  private static final int CROP_SIZE = 64;
  private static final int CROP_BEYOND_THE_FRAME = 100_000;
  private static final int HTTP_OK = 200;

  private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(30);

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private static Parameters fileCapture() {
    return Parameters.of(PARAMETER_SPACE, CoordinateSpace.GUI.wireName())
        .with(PARAMETER_TRANSFER, ImageTransfer.FILE.wireName())
        .with(PARAMETER_FORMAT, ImageFormat.PNG.wireName());
  }

  private static Parameters crop(int x, int y, int width, int height) {
    return Parameters.of()
        .with(CaptureCropField.X.wireName(), x)
        .with(CaptureCropField.Y.wireName(), y)
        .with(CaptureCropField.WIDTH.wireName(), width)
        .with(CaptureCropField.HEIGHT.wireName(), height);
  }

  private static CaptureImage captureToFile(Parameters parameters) {
    CaptureScreenshotResult result = CLIENT.capture().screenshot(parameters);

    Assertions.assertEquals(ImageTransfer.FILE.wireName(), result.image().transfer());

    return result.image();
  }

  private static String evidencePathOf(CaptureImage image) {
    String url = image.url().orElseThrow();

    Assertions.assertTrue(
        url.startsWith(HttpEndpointHandler.EVIDENCE_PATH_PREFIX),
        "The url " + url + " does not point at the evidence endpoint.");

    return url.substring(HttpEndpointHandler.EVIDENCE_PATH_PREFIX.length());
  }

  private static byte[] readOnDisk(CaptureImage image) {
    Path file = CLIENT.evidence(image.path().orElseThrow());
    try {
      return Files.readAllBytes(file);
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read " + file + ".", e);
    }
  }

  private HttpResponse<byte[]> readOverHttp(String evidencePath) {
    URI uri = CLIENT.session().evidenceUri(evidencePath);
    HttpRequest request =
        HttpRequest.newBuilder(uri)
            .header(AUTHORIZATION_HEADER, CLIENT.session().authorizationHeader())
            .timeout(HTTP_TIMEOUT)
            .GET()
            .build();
    try {
      return this.httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read " + uri + ".", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while reading " + uri + ".", e);
    }
  }

  @Test
  @DisplayName("A file transfer writes the capture into the evidence tree and reports path and url")
  void fileTransferWritesIntoTheEvidenceTree() {
    CaptureImage image = captureToFile(fileCapture());

    Assertions.assertTrue(image.base64().isEmpty(), image.toString());
    Assertions.assertTrue(image.byteCount().orElseThrow() > 0L, image.toString());
    Assertions.assertTrue(
        image.path().orElseThrow().contains(CAPTURES_DIRECTORY_SEGMENT), image.toString());
    Assertions.assertTrue(
        evidencePathOf(image).startsWith(CAPTURES_DIRECTORY_SEGMENT), image.toString());
  }

  @Test
  @DisplayName("The evidence endpoint serves the written capture as a PNG with the same bytes")
  void evidenceEndpointServesTheSameBytes() {
    CaptureImage image = captureToFile(fileCapture());
    HttpResponse<byte[]> response = this.readOverHttp(evidencePathOf(image));

    Assertions.assertEquals(HTTP_OK, response.statusCode());
    Assertions.assertEquals(
        Optional.of(PNG_CONTENT_TYPE), response.headers().firstValue(CONTENT_TYPE_HEADER));
    Assertions.assertEquals(image.byteCount().orElseThrow(), response.body().length);
    Assertions.assertArrayEquals(readOnDisk(image), response.body());
  }

  @Test
  @DisplayName("A crop delivers exactly the requested rectangle in gui space")
  void cropDeliversTheRequestedRectangle() {
    CaptureImage image =
        captureToFile(
            fileCapture()
                .with(PARAMETER_CROP, crop(CROP_ORIGIN, CROP_ORIGIN, CROP_SIZE, CROP_SIZE)));

    Assertions.assertEquals(CoordinateSpace.GUI.wireName(), image.space());
    Assertions.assertEquals(CROP_SIZE, image.width());
    Assertions.assertEquals(CROP_SIZE, image.height());
  }

  @Test
  @DisplayName("A crop outside the frame is refused")
  void cropOutsideTheFrameIsRefused() {
    Parameters parameters =
        fileCapture()
            .with(
                PARAMETER_CROP,
                crop(CROP_BEYOND_THE_FRAME, CROP_BEYOND_THE_FRAME, CROP_SIZE, CROP_SIZE));
    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.capture().screenshot(parameters));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
  }
}
