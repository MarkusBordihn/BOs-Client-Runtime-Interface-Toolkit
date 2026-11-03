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

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SceneResetTest {

  @Test
  @DisplayName("The default reset clears everything around 64 blocks and keeps the experience")
  void defaultResetClearsEverythingButTheExperience() {
    Assertions.assertEquals(
        Parameters.of()
            .with(SceneReset.PARAM_RADIUS, 64L)
            .with(SceneReset.PARAM_ENTITIES, true)
            .withStrings(SceneReset.PARAM_ENTITY_TYPES, List.of())
            .withStrings(SceneReset.PARAM_KEEP_TAGS, List.of())
            .with(SceneReset.PARAM_ITEMS, true)
            .with(SceneReset.PARAM_INVENTORY, true)
            .with(SceneReset.PARAM_EFFECTS, true)
            .with(SceneReset.PARAM_FIRE, true)
            .with(SceneReset.PARAM_HEALTH, true)
            .with(SceneReset.PARAM_FOOD, true)
            .with(SceneReset.PARAM_EXPERIENCE, false),
        SceneReset.DEFAULT.toWorldReset());
  }

  @Test
  @DisplayName("Every option reaches the world reset")
  void everyOptionReachesTheWorldReset() {
    SceneReset reset =
        SceneReset.DEFAULT
            .withRadius(8)
            .withEntities(false)
            .withEntityTypes("minecraft:arrow", "minecraft:zombie")
            .withKeepTags("scene_fixture")
            .withItems(false)
            .withInventory(false)
            .withEffects(false)
            .withFire(false)
            .withHealth(false)
            .withFood(false)
            .withExperience(true);

    Assertions.assertEquals(
        Parameters.of()
            .with(SceneReset.PARAM_RADIUS, 8L)
            .with(SceneReset.PARAM_ENTITIES, false)
            .withStrings(
                SceneReset.PARAM_ENTITY_TYPES, List.of("minecraft:arrow", "minecraft:zombie"))
            .withStrings(SceneReset.PARAM_KEEP_TAGS, List.of("scene_fixture"))
            .with(SceneReset.PARAM_ITEMS, false)
            .with(SceneReset.PARAM_INVENTORY, false)
            .with(SceneReset.PARAM_EFFECTS, false)
            .with(SceneReset.PARAM_FIRE, false)
            .with(SceneReset.PARAM_HEALTH, false)
            .with(SceneReset.PARAM_FOOD, false)
            .with(SceneReset.PARAM_EXPERIENCE, true),
        reset.toWorldReset());
  }
}
