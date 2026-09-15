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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameCommandGrantsTest {

  private final GameCommandGrants grants = new GameCommandGrants();

  @Test
  @DisplayName("A released command root names the mod that released it")
  void releasedRootNamesTheMod() {
    this.grants.register("msw", "mstructure");

    Assertions.assertEquals(Optional.of("msw"), this.grants.releasedBy("mstructure"));
  }

  @Test
  @DisplayName("A command root nobody released stays unreleased")
  void unreleasedRootStaysUnreleased() {
    this.grants.register("msw", "mstructure");

    Assertions.assertEquals(Optional.empty(), this.grants.releasedBy("stop"));
  }

  @Test
  @DisplayName("A leading slash and letter case do not change a grant")
  void slashAndLetterCaseDoNotChangeAGrant() {
    this.grants.register("msw", "/MStructure");

    Assertions.assertEquals(Optional.of("msw"), this.grants.releasedBy("mstructure"));
    Assertions.assertEquals(Set.of("mstructure"), this.grants.roots());
  }

  @Test
  @DisplayName("A grant that is not a single command root is skipped")
  void grantThatIsNotASingleRootIsSkipped() {
    this.grants.register("msw", "", "  ", "mstructure list");

    Assertions.assertEquals(Set.of(), this.grants.roots());
  }

  @Test
  @DisplayName("A second mod cannot take over a released command root")
  void secondModCannotTakeOverAReleasedRoot() {
    this.grants.register("msw", "mstructure");
    this.grants.register("other", "mstructure");

    Assertions.assertEquals(Optional.of("msw"), this.grants.releasedBy("mstructure"));
  }

  @Test
  @DisplayName("A grant without a mod id is refused")
  void grantWithoutAModIdIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> this.grants.register("  ", "mstructure"));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> this.grants.register(null, "mstructure"));
  }
}
