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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiClickResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiCloseResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiDragResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiHoverResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiTypeResult;

public final class GuiApi {

  public static final String COMMAND_CLICK = "gui.click";
  public static final String COMMAND_CLOSE = "gui.close";
  public static final String COMMAND_DRAG = "gui.drag";
  public static final String COMMAND_HOVER = "gui.hover";
  public static final String COMMAND_TYPE = "gui.type";

  private final GameClient client;

  GuiApi(GameClient client) {
    this.client = client;
  }

  public GuiClickResult click(Parameters parameters) {
    return GuiClickResult.from(this.client.run(COMMAND_CLICK, parameters));
  }

  public GuiClickResult click() {
    return this.click(Parameters.of());
  }

  public GuiCloseResult close(Parameters parameters) {
    return GuiCloseResult.from(this.client.run(COMMAND_CLOSE, parameters));
  }

  public GuiCloseResult close() {
    return this.close(Parameters.of());
  }

  public GuiDragResult drag(Parameters parameters) {
    return GuiDragResult.from(this.client.run(COMMAND_DRAG, parameters));
  }

  public GuiHoverResult hover(Parameters parameters) {
    return GuiHoverResult.from(this.client.run(COMMAND_HOVER, parameters));
  }

  public GuiHoverResult hover() {
    return this.hover(Parameters.of());
  }

  public GuiTypeResult type(Parameters parameters) {
    return GuiTypeResult.from(this.client.run(COMMAND_TYPE, parameters));
  }
}
