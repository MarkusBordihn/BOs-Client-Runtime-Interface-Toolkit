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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameCommandRequestTest {

  @Test
  @DisplayName("A leading slash and surrounding blanks are removed")
  void leadingSlashAndBlanksAreRemoved() {
    Assertions.assertEquals(
        "mstructure list", GameCommandRequest.of("  /mstructure list  ").command());
  }

  @Test
  @DisplayName("The root is the first word in lower case")
  void rootIsTheFirstWordInLowerCase() {
    Assertions.assertEquals("mstructure", GameCommandRequest.of("MStructure List").root());
    Assertions.assertEquals("help", GameCommandRequest.of("help").root());
  }

  @Test
  @DisplayName("A second command behind a slash is refused")
  void secondCommandBehindASlashIsRefused() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> GameCommandRequest.of("//stop"));
  }

  @Test
  @DisplayName("An empty command is refused")
  void emptyCommandIsRefused() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> GameCommandRequest.of("   "));
    Assertions.assertThrows(IllegalArgumentException.class, () -> GameCommandRequest.of("/"));
  }

  @Test
  @DisplayName("A command longer than the limit is refused")
  void tooLongCommandIsRefused() {
    String command = "say " + "a".repeat(GameCommandRequest.MAX_LENGTH);

    Assertions.assertThrows(IllegalArgumentException.class, () -> GameCommandRequest.of(command));
  }

  @Test
  @DisplayName("A control character or a section sign is refused")
  void controlCharacterOrSectionSignIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GameCommandRequest.of("say hello\nstop"));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GameCommandRequest.of("say §cred"));
  }

  @Test
  @DisplayName("A text direction control is refused")
  void textDirectionControlIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GameCommandRequest.of("say hello‮stop"));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GameCommandRequest.of("say ⁦hello⁩"));
  }

  @Test
  @DisplayName("A root is normalized the same way a command is")
  void rootIsNormalizedLikeACommand() {
    Assertions.assertEquals("stop", GameCommandRequest.normalizeRoot(" /STOP "));
  }

  @Test
  @DisplayName("Only a single word is a command root")
  void onlySingleWordIsACommandRoot() {
    Assertions.assertTrue(GameCommandRequest.isRoot("stop"));
    Assertions.assertFalse(GameCommandRequest.isRoot("ban somebody"));
    Assertions.assertFalse(GameCommandRequest.isRoot(""));
  }
}
