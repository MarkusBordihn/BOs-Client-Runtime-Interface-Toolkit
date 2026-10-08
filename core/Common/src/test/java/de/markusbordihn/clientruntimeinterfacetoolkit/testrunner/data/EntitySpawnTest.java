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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EntitySpawnTest {

  @Test
  @DisplayName("A plain spawn faces south without NBT and keeps its AI")
  void plainSpawnHasNoExtras() {
    Assertions.assertEquals(
        new EntitySpawn(
            "minecraft:sheep",
            new Position(1.5d, 64.0d, -2.5d),
            0.0f,
            0.0f,
            Optional.empty(),
            false),
        EntitySpawn.of("minecraft:sheep", 1.5d, 64.0d, -2.5d));
  }

  @Test
  @DisplayName("Copy methods change only their own field")
  void copyMethodsChangeOnlyTheirField() {
    EntitySpawn spawn =
        EntitySpawn.of("minecraft:sheep", new Position(1.5d, 64.0d, -2.5d))
            .withRotation(90.0f, -15.0f)
            .withNbt("{Color:14b}")
            .withNoAi(true);

    Assertions.assertEquals(
        new EntitySpawn(
            "minecraft:sheep",
            new Position(1.5d, 64.0d, -2.5d),
            90.0f,
            -15.0f,
            Optional.of("{Color:14b}"),
            true),
        spawn);
  }

  @Test
  @DisplayName("A blank type, a pitch beyond 90 degrees and blank NBT are refused")
  void invalidSpawnsAreRefused() {
    EntitySpawn spawn = EntitySpawn.of("minecraft:sheep", 0.5d, 64.0d, 0.5d);

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> EntitySpawn.of(" ", 0.5d, 64.0d, 0.5d));
    Assertions.assertThrows(IllegalArgumentException.class, () -> spawn.withRotation(0.0f, 90.5f));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> spawn.withRotation(Float.NaN, 0.0f));
    Assertions.assertThrows(IllegalArgumentException.class, () -> spawn.withNbt(" "));
  }
}
