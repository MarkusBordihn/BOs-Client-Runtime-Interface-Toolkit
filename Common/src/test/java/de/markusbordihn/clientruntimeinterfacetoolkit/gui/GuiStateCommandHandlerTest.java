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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GuiStateCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private GuiQuery requestedQuery;

  private static ApiErrorCode errorCodeOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private static JsonObject params(String name, boolean value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  private static JsonObject params(String name, int value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  private GuiStateCommandHandler handler(ToolkitConfig config) {
    return new GuiStateCommandHandler(
        new GuiInspectionService(
            config,
            this.clientTaskExecutor,
            this.runtimeStateService,
            query -> {
              this.requestedQuery = query;
              return GuiFixtures.container();
            }));
  }

  private GuiStateCommandHandler handler() {
    return this.handler(ToolkitConfig.DEFAULT);
  }

  private CommandResult awaitResult(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  @Test
  @DisplayName("Answers with the widgets and slots of the open screen")
  void answersWithTheWidgetsAndSlots() throws Exception {
    CommandResult result =
        this.awaitResult(this.handler().handle(CommandFixtures.context(), new JsonObject()));
    JsonObject gui =
        Assertions.assertInstanceOf(CommandResult.Ok.class, result).result().getAsJsonObject();

    Assertions.assertTrue(gui.get("available").getAsBoolean());
    Assertions.assertEquals(GuiFixtures.widgets().size(), gui.getAsJsonArray("widgets").size());
    Assertions.assertEquals(GuiFixtures.slots().size(), gui.getAsJsonArray("slots").size());
  }

  @Test
  @DisplayName("Marks a widget scrolled out of its list as clipped")
  void marksAClippedWidget() throws Exception {
    CommandResult result =
        this.awaitResult(this.handler().handle(CommandFixtures.context(), new JsonObject()));
    JsonArray widgets =
        Assertions.assertInstanceOf(CommandResult.Ok.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonArray("widgets");

    Assertions.assertFalse(widgets.get(0).getAsJsonObject().get("clipped").getAsBoolean());
    Assertions.assertTrue(
        widgets.get(widgets.size() - 1).getAsJsonObject().get("clipped").getAsBoolean());
  }

  @Test
  @DisplayName("Reports the measured label width of every widget")
  void reportsTheMeasuredLabelWidth() throws Exception {
    CommandResult result =
        this.awaitResult(this.handler().handle(CommandFixtures.context(), new JsonObject()));
    JsonObject gui =
        Assertions.assertInstanceOf(CommandResult.Ok.class, result).result().getAsJsonObject();
    JsonArray widgets = gui.getAsJsonArray("widgets");

    Assertions.assertTrue(gui.get("frameObserved").getAsBoolean());
    Assertions.assertEquals(
        GuiFixtures.BUTTON_TEXT_WIDTH,
        widgets.get(0).getAsJsonObject().get("textWidth").getAsInt());
    Assertions.assertTrue(
        widgets.get(widgets.size() - 1).getAsJsonObject().get("textWidth").getAsInt()
            > GuiFixtures.CLIPPED_BUTTON_BOUNDS.width());
  }

  @Test
  @DisplayName("Keeps invisible widgets out of the walk unless they are asked for")
  void keepsInvisibleWidgetsOutByDefault() throws Exception {
    this.awaitResult(this.handler().handle(CommandFixtures.context(), new JsonObject()));
    Assertions.assertFalse(this.requestedQuery.includeInvisible());

    this.awaitResult(
        this.handler().handle(CommandFixtures.context(), params("includeInvisible", true)));
    Assertions.assertTrue(this.requestedQuery.includeInvisible());
  }

  @Test
  @DisplayName("Caps the default depth at the configured maximum")
  void capsTheDefaultDepthAtTheConfiguredMaximum() throws Exception {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.GUI_MAX_DEPTH, "2");

    this.awaitResult(this.handler(config).handle(CommandFixtures.context(), new JsonObject()));
    Assertions.assertEquals(2, this.requestedQuery.maxDepth());
  }

  @Test
  @DisplayName("Takes a requested depth within the configured maximum")
  void takesARequestedDepth() throws Exception {
    this.awaitResult(this.handler().handle(CommandFixtures.context(), params("maxDepth", 3)));
    Assertions.assertEquals(3, this.requestedQuery.maxDepth());
  }

  @Test
  @DisplayName("Refuses a depth beyond the configured maximum")
  void refusesADepthBeyondTheMaximum() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.GUI_MAX_DEPTH, "4");

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handler(config).handle(CommandFixtures.context(), params("maxDepth", 5))));
  }

  @Test
  @DisplayName("Refuses a depth below one")
  void refusesADepthBelowOne() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handler().handle(CommandFixtures.context(), params("maxDepth", 0))));
  }

  @Test
  @DisplayName("Uses the configured widget cap unless a smaller one is asked for")
  void usesTheConfiguredWidgetCap() throws Exception {
    this.awaitResult(this.handler().handle(CommandFixtures.context(), new JsonObject()));
    Assertions.assertEquals(
        ToolkitConfig.DEFAULT.guiMaxWidgets(), this.requestedQuery.maxWidgets());

    this.awaitResult(this.handler().handle(CommandFixtures.context(), params("maxWidgets", 20)));
    Assertions.assertEquals(20, this.requestedQuery.maxWidgets());
  }

  @Test
  @DisplayName("Refuses a widget count beyond the configured maximum")
  void refusesAWidgetCountBeyondTheMaximum() {
    ToolkitConfig config = ToolkitConfig.DEFAULT.with(ConfigKey.GUI_MAX_WIDGETS, "50");

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.handler(config).handle(CommandFixtures.context(), params("maxWidgets", 51))));
  }

  @Test
  @DisplayName("Refuses a widget count below one")
  void refusesAWidgetCountBelowOne() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.handler().handle(CommandFixtures.context(), params("maxWidgets", 0))));
  }

  @Test
  @DisplayName("Refuses a parameter that carries the wrong type")
  void refusesAParameterWithTheWrongType() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.handler().handle(CommandFixtures.context(), params("includeInvisible", 1))));
  }

  @Test
  @DisplayName("Without a screen inspector the GUI state is unavailable")
  void withoutAnInspectorTheGuiStateIsUnavailable() {
    GuiStateCommandHandler handler =
        new GuiStateCommandHandler(
            new GuiInspectionService(
                ToolkitConfig.DEFAULT, this.clientTaskExecutor, this.runtimeStateService, null));

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(handler.handle(CommandFixtures.context(), new JsonObject())));
  }
}
