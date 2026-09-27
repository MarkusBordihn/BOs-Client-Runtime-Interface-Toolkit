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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputKeyResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputMouseButtonResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputMouseMoveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputMouseScrollResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.InputTextResult;

public final class InputApi {

  public static final String COMMAND_KEY = "input.key";
  public static final String COMMAND_MOUSE_BUTTON = "input.mouse.button";
  public static final String COMMAND_MOUSE_MOVE = "input.mouse.move";
  public static final String COMMAND_MOUSE_SCROLL = "input.mouse.scroll";
  public static final String COMMAND_TEXT = "input.text";

  private final GameClient client;

  InputApi(GameClient client) {
    this.client = client;
  }

  public InputKeyResult key(Parameters parameters) {
    return InputKeyResult.from(this.client.run(COMMAND_KEY, parameters));
  }

  public InputKeyResult key() {
    return this.key(Parameters.of());
  }

  public InputMouseButtonResult mouseButton(Parameters parameters) {
    return InputMouseButtonResult.from(this.client.run(COMMAND_MOUSE_BUTTON, parameters));
  }

  public InputMouseButtonResult mouseButton() {
    return this.mouseButton(Parameters.of());
  }

  public InputMouseMoveResult mouseMove(Parameters parameters) {
    return InputMouseMoveResult.from(this.client.run(COMMAND_MOUSE_MOVE, parameters));
  }

  public InputMouseMoveResult mouseMove() {
    return this.mouseMove(Parameters.of());
  }

  public InputMouseScrollResult mouseScroll(Parameters parameters) {
    return InputMouseScrollResult.from(this.client.run(COMMAND_MOUSE_SCROLL, parameters));
  }

  public InputTextResult text(Parameters parameters) {
    return InputTextResult.from(this.client.run(COMMAND_TEXT, parameters));
  }
}
