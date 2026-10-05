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

package de.markusbordihn.clientruntimeinterfacetoolkit.data;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionShutdownReason;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import java.util.Locale;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WireNamedTest {

  private static <E extends Enum<E> & WireNamed> void assertRoundTrip(Class<E> type) {
    for (E constant : type.getEnumConstants()) {
      Assertions.assertSame(
          constant, WireNamed.fromWireName(type, constant.wireName()), constant.name());
      Assertions.assertSame(
          constant,
          WireNamed.fromWireName(type, " " + constant.wireName().toUpperCase(Locale.ROOT) + " "),
          constant.name());
    }
  }

  @Test
  @DisplayName("The default wire name is the lower case constant name")
  void defaultWireNameIsTheLowerCaseConstantName() {
    Assertions.assertEquals("png", ImageFormat.PNG.wireName());
    Assertions.assertEquals("retain", ImageTransfer.RETAIN.wireName());
    Assertions.assertEquals("none", ControlAccess.NONE.wireName());
  }

  @Test
  @DisplayName("A camel case wire name joins the words of the constant name")
  void camelCaseJoinsTheWordsOfTheConstantName() {
    Assertions.assertEquals("playerDisconnect", WireNamed.camelCaseOf("PLAYER_DISCONNECT"));
    Assertions.assertEquals("x", WireNamed.camelCaseOf("X"));
    Assertions.assertEquals("clientQuit", SessionShutdownReason.CLIENT_QUIT.wireName());
  }

  @Test
  @DisplayName("Resolving a wire name ignores case and surrounding spaces")
  void resolvingIgnoresCaseAndSurroundingSpaces() {
    Assertions.assertSame(WeatherKind.RAIN, WireNamed.fromWireName(WeatherKind.class, "  RaIn "));
    Assertions.assertSame(
        SessionShutdownReason.GAME_STOP,
        WireNamed.fromWireName(SessionShutdownReason.class, "GAMESTOP"));
  }

  @Test
  @DisplayName("Resolving an unknown, empty or missing wire name gives null")
  void resolvingAnUnknownWireNameGivesNull() {
    Assertions.assertNull(WireNamed.fromWireName(ImageFormat.class, "gif"));
    Assertions.assertNull(WireNamed.fromWireName(ImageFormat.class, " "));
    Assertions.assertNull(WireNamed.fromWireName(ImageFormat.class, null));
    Assertions.assertNull(
        WireNamed.fromWireName(SessionShutdownReason.class, "client_quit"),
        "The constant name of a camel case enum is not its wire name");
  }

  @Test
  @DisplayName("Every parameter enum resolves its own wire name in any case")
  void everyParameterEnumResolvesItsOwnWireName() {
    assertRoundTrip(ImageFormat.class);
    assertRoundTrip(ImageTransfer.class);
    assertRoundTrip(RenderProfilePreset.class);
    assertRoundTrip(CoordinateSpace.class);
    assertRoundTrip(WeatherKind.class);
    assertRoundTrip(ControlAccess.class);
    assertRoundTrip(SessionShutdownReason.class);
    assertRoundTrip(RunStatus.class);
  }

  @Test
  @DisplayName("The list of wire names follows the declaration order")
  void wireNamesFollowTheDeclarationOrder() {
    Assertions.assertEquals("clear, rain, thunder", WireNamed.wireNames(WeatherKind.class));
  }
}
