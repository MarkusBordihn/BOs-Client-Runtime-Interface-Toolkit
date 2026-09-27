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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;

public final class InputFixtures {

  public static final int GUI_WIDTH = 400;
  public static final int GUI_HEIGHT = 300;
  public static final double SENSITIVITY = 0.5d;
  public static final long GAME_TICK = 4711L;
  public static final PositionSnapshot EYE_POSITION = new PositionSnapshot(0.5d, 64.5d, 0.5d);

  private InputFixtures() {}

  public static InputEnvironment menu() {
    return new InputEnvironment(
        ConnectionMode.MENU,
        true,
        false,
        false,
        GUI_WIDTH,
        GUI_HEIGHT,
        SENSITIVITY,
        0.0d,
        0.0d,
        PositionSnapshot.ZERO,
        CursorSnapshot.ORIGIN,
        null);
  }

  public static InputEnvironment world() {
    return world(ConnectionMode.SINGLEPLAYER, 0.0d, 0.0d);
  }

  public static InputEnvironment world(
      ConnectionMode connectionMode, double yawDegrees, double pitchDegrees) {
    return new InputEnvironment(
        connectionMode,
        false,
        false,
        true,
        GUI_WIDTH,
        GUI_HEIGHT,
        SENSITIVITY,
        yawDegrees,
        pitchDegrees,
        EYE_POSITION,
        CursorSnapshot.ORIGIN,
        GAME_TICK);
  }

  public static InputEnvironment worldWithoutPlayer() {
    return new InputEnvironment(
        ConnectionMode.SINGLEPLAYER,
        false,
        false,
        false,
        GUI_WIDTH,
        GUI_HEIGHT,
        SENSITIVITY,
        0.0d,
        0.0d,
        PositionSnapshot.ZERO,
        CursorSnapshot.ORIGIN,
        GAME_TICK);
  }

  public static InputEnvironment screen() {
    return screen(ConnectionMode.SINGLEPLAYER, false, 10.0d, 20.0d);
  }

  public static InputEnvironment chatScreen(ConnectionMode connectionMode) {
    return screen(connectionMode, true, 10.0d, 20.0d);
  }

  public static InputEnvironment screen(
      ConnectionMode connectionMode, boolean publicTextScreenOpen, double cursorX, double cursorY) {
    return new InputEnvironment(
        connectionMode,
        true,
        publicTextScreenOpen,
        true,
        GUI_WIDTH,
        GUI_HEIGHT,
        SENSITIVITY,
        0.0d,
        0.0d,
        EYE_POSITION,
        new CursorSnapshot(cursorX, cursorY, CoordinateSpace.GUI),
        GAME_TICK);
  }
}
