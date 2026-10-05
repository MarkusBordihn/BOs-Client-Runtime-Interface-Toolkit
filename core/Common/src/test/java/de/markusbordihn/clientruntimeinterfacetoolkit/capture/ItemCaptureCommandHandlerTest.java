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

package de.markusbordihn.clientruntimeinterfacetoolkit.capture;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ItemCaptureCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final String DIAMOND = "minecraft:diamond";

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final ScreenshotService screenshotService =
      new ScreenshotService(
          ToolkitConfig.DEFAULT,
          this.clientTaskExecutor,
          this.runtimeStateService,
          () -> CaptureFixtures.frame(32, 18),
          (extension, image) -> new CaptureFile("captures/capture." + extension, "/url"));
  private final List<Integer> renderedSizes = new ArrayList<>();
  private final ItemFrameSource itemFrameSource =
      new ItemFrameSource() {
        @Override
        public boolean isRegisteredItem(String item) {
          return DIAMOND.equals(item);
        }

        @Override
        public CapturedFrame renderItem(String item, int size) {
          ItemCaptureCommandHandlerTest.this.renderedSizes.add(size);
          return CaptureFixtures.frame(size, size);
        }
      };
  private final ItemCaptureCommandHandler handler =
      new ItemCaptureCommandHandler(
          this.screenshotService, this.runtimeStateService, this.itemFrameSource);

  private static ApiErrorCode refusalCodeOf(ItemCaptureCommandHandler handler, JsonObject params) {
    return Assertions.assertInstanceOf(
            CommandResult.Failed.class, CommandFixtures.handled(handler, params))
        .error()
        .code();
  }

  private static JsonObject itemParams(String item, int size) {
    JsonObject params = params("item", item);
    params.addProperty("size", size);
    return params;
  }

  @BeforeEach
  void enterWorld() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
  }

  @AfterEach
  void stopService() {
    this.clientTaskExecutor.cancelAll();
    this.screenshotService.stop();
  }

  @Test
  @DisplayName("An item render shares the screenshot capability")
  void handlerSharesTheScreenshotCapability() {
    Assertions.assertEquals("capture.item", ItemCaptureCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.CAPTURE_SCREENSHOT.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("A registered item is rendered on the render frame in the default size")
  void registeredItemIsRenderedOnTheRenderFrame() throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(this.handler, params("item", DIAMOND)));

    Assertions.assertFalse(deferred.future().isDone(), "The render did not wait for a frame.");

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);

    Assertions.assertInstanceOf(
        CommandResult.OkWithBinaryFrame.class,
        deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    Assertions.assertEquals(List.of(64), this.renderedSizes);
  }

  @Test
  @DisplayName("A size outside 16 to 256 pixels is refused")
  void sizeOutsideTheLimitsIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(this.handler, itemParams(DIAMOND, 15)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(this.handler, itemParams(DIAMOND, 257)));
    Assertions.assertTrue(this.renderedSizes.isEmpty());
  }

  @Test
  @DisplayName("An unregistered or missing item is refused")
  void unregisteredItemIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(this.handler, params("item", "minecraft:nope")));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(this.handler, new JsonObject()));
  }

  @Test
  @DisplayName("An item render is never retained")
  void retainTransferIsRefused() {
    JsonObject params = params("item", DIAMOND);
    params.addProperty("transfer", "retain");

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, refusalCodeOf(this.handler, params));
  }

  @Test
  @DisplayName("Without a loaded world the command is unavailable")
  void withoutWorldTheCommandIsUnavailable() {
    this.runtimeStateService.publish(SnapshotFixtures.atMenu());

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, refusalCodeOf(this.handler, params("item", DIAMOND)));
    Assertions.assertTrue(this.renderedSizes.isEmpty());
  }

  @Test
  @DisplayName("Without an item renderer the command is unavailable")
  void missingRendererIsUnavailable() {
    ItemCaptureCommandHandler unbound =
        new ItemCaptureCommandHandler(this.screenshotService, this.runtimeStateService, null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, refusalCodeOf(unbound, params("item", DIAMOND)));
  }
}
