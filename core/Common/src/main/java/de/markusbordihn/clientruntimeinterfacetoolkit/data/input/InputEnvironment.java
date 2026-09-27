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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public record InputEnvironment(
    ConnectionMode connectionMode,
    boolean screenOpen,
    boolean publicTextScreenOpen,
    boolean playerAvailable,
    int guiWidth,
    int guiHeight,
    double mouseSensitivity,
    double playerYawDegrees,
    double playerPitchDegrees,
    PositionSnapshot playerEyePosition,
    CursorSnapshot mouseCursor,
    Long gameTick) {

  public static final InputEnvironment UNAVAILABLE =
      new InputEnvironment(
          ConnectionMode.MENU,
          false,
          false,
          false,
          0,
          0,
          0.5d,
          0.0d,
          0.0d,
          PositionSnapshot.ZERO,
          CursorSnapshot.ORIGIN,
          null);

  public InputEnvironment {
    Objects.requireNonNull(connectionMode, "connectionMode");
    Objects.requireNonNull(playerEyePosition, "playerEyePosition");
    Objects.requireNonNull(mouseCursor, "mouseCursor");
  }
}
