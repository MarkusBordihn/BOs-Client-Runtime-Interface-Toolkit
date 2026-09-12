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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenSnapshotTest {

  @Test
  @DisplayName("A vanilla screen becomes a snake case identifier in the minecraft namespace")
  void vanillaScreenBecomesNamespacedIdentifier() {
    Assertions.assertEquals(
        "minecraft:title",
        ScreenSnapshot.identifierFor("net.minecraft.client.gui.screens.TitleScreen"));
    Assertions.assertEquals(
        "minecraft:inventory",
        ScreenSnapshot.identifierFor("net.minecraft.client.gui.screens.inventory.InventoryScreen"));
    Assertions.assertEquals(
        "minecraft:options_sub",
        ScreenSnapshot.identifierFor("net.minecraft.client.gui.screens.OptionsSubScreen"));
  }

  @Test
  @DisplayName("The bare Screen base class keeps its name")
  void bareScreenKeepsItsName() {
    Assertions.assertEquals(
        "minecraft:screen",
        ScreenSnapshot.identifierFor("net.minecraft.client.gui.screens.Screen"));
  }

  @Test
  @DisplayName("A modded screen keeps its fully qualified class name")
  void moddedScreenKeepsItsClassName() {
    Assertions.assertEquals(
        "de.markusbordihn.example.gui.examplescreen",
        ScreenSnapshot.identifierFor("de.markusbordihn.example.gui.ExampleScreen"));
  }

  @Test
  @DisplayName("The closed snapshot carries no screen details")
  void closedSnapshotCarriesNoDetails() {
    Assertions.assertFalse(ScreenSnapshot.CLOSED.open());
    Assertions.assertNull(ScreenSnapshot.CLOSED.className());
    Assertions.assertNull(ScreenSnapshot.CLOSED.id());
    Assertions.assertNull(ScreenSnapshot.CLOSED.title());
    Assertions.assertNull(ScreenSnapshot.CLOSED.titleKey());
    Assertions.assertFalse(ScreenSnapshot.CLOSED.pauseScreen());
    Assertions.assertFalse(ScreenSnapshot.CLOSED.containerScreen());
  }
}
