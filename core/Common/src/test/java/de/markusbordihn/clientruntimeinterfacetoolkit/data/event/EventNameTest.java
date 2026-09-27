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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.event;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventNameTest {

  @Test
  @DisplayName("Every name starts with the wire name of its family")
  void everyNameStartsWithItsFamily() {
    for (EventName name : EventName.values()) {
      Assertions.assertTrue(
          name.wireName().startsWith(name.family().wireName() + "."),
          name.wireName() + " does not start with " + name.family().wireName() + ".");
    }
  }

  @Test
  @DisplayName("Every family carries at least one name")
  void everyFamilyCarriesAtLeastOneName() {
    for (EventFamily family : EventFamily.values()) {
      Assertions.assertFalse(EventName.of(family).isEmpty(), family.wireName());
    }
  }

  @Test
  @DisplayName("A family resolves to its own names only")
  void familyResolvesToItsOwnNamesOnly() {
    Assertions.assertEquals(
        Set.of(EventName.WORLD_CHANGED, EventName.WORLD_TIME_CHANGED),
        EventName.of(EventFamily.WORLD));
  }

  @Test
  @DisplayName("A name is resolved without regard to case or surrounding space")
  void nameIsResolvedWithoutRegardToCase() {
    Assertions.assertEquals(
        EventName.WORLD_TIME_CHANGED,
        WireNamed.fromWireName(EventName.class, "WORLD.TIME.CHANGED"));
    Assertions.assertEquals(
        EventName.WORLD_TIME_CHANGED,
        WireNamed.fromWireName(EventName.class, " world.time.changed "));
    Assertions.assertNull(WireNamed.fromWireName(EventName.class, "world.moon.changed"));
  }
}
