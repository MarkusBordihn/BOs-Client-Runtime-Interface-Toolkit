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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ByTest {

  private static final List<JsonValue> WIDGETS =
      List.of(
          widget("button_0", "Options...", "menu.options", 10, 20, 100, 20),
          widget("button_1", "Done", "gui.done", 10, 60, 100, 20),
          widget("button_2", "Done", "gui.done", 10, 100, 100, 20));

  private static final List<JsonValue> SLOTS =
      List.of(
          JsonValue.parse("{\"index\":0,\"active\":true,\"item\":{\"id\":\"minecraft:stone\"}}"),
          JsonValue.parse("{\"index\":4,\"active\":true,\"item\":{\"id\":\"minecraft:dirt\"}}"));

  private static JsonValue widget(
      String id, String text, String translationKey, int x, int y, int width, int height) {
    return JsonValue.parse(
        "{\"id\":\""
            + id
            + "\",\"text\":\""
            + text
            + "\",\"translationKey\":\""
            + translationKey
            + "\",\"bounds\":{\"x\":"
            + x
            + ",\"y\":"
            + y
            + ",\"width\":"
            + width
            + ",\"height\":"
            + height
            + "}}");
  }

  @Test
  @DisplayName("An id locator matches exactly one widget")
  void idMatchesSingleWidget() {
    Optional<JsonValue> match = By.id("button_1").selectFrom(WIDGETS);

    Assertions.assertEquals("Done", match.orElseThrow().string("text"));
  }

  @Test
  @DisplayName("A text locator without an index takes the first match")
  void textTakesFirstMatch() {
    Optional<JsonValue> match = By.text("Done").selectFrom(WIDGETS);

    Assertions.assertEquals("button_1", match.orElseThrow().string("id"));
  }

  @Test
  @DisplayName("A text locator with an index takes that match")
  void textTakesIndexedMatch() {
    Optional<JsonValue> match = By.text("Done", 1).selectFrom(WIDGETS);

    Assertions.assertEquals("button_2", match.orElseThrow().string("id"));
  }

  @Test
  @DisplayName("Only an index or a position accepts several matches")
  void onlyAnIndexOrAPositionAcceptsSeveralMatches() {
    Assertions.assertFalse(By.text("Done").acceptsSeveralMatches());
    Assertions.assertFalse(By.translationKey("gui.done").acceptsSeveralMatches());
    Assertions.assertFalse(By.fromPackage("net.minecraft").acceptsSeveralMatches());
    Assertions.assertTrue(By.text("Done", 0).acceptsSeveralMatches());
    Assertions.assertTrue(By.position(20, 70).acceptsSeveralMatches());
  }

  @Test
  @DisplayName("An index beyond the matches finds nothing")
  void indexBeyondMatchesFindsNothing() {
    Assertions.assertTrue(By.text("Done", 2).selectFrom(WIDGETS).isEmpty());
  }

  @Test
  @DisplayName("A translation key locator matches independently of the displayed text")
  void translationKeyMatchesWidget() {
    Optional<JsonValue> match = By.translationKey("menu.options").selectFrom(WIDGETS);

    Assertions.assertEquals("button_0", match.orElseThrow().string("id"));
  }

  @Test
  @DisplayName("A slot locator matches the slot index, not a widget")
  void slotMatchesSlotIndex() {
    Assertions.assertTrue(By.slot(4).selectFrom(WIDGETS).isEmpty());
    Assertions.assertEquals(
        "minecraft:dirt", By.slot(4).selectFrom(SLOTS).orElseThrow().get("item").string("id"));
  }

  @Test
  @DisplayName("A position locator matches the widget containing the point")
  void positionMatchesContainingWidget() {
    Assertions.assertEquals(
        "button_1", By.position(15, 65).selectFrom(WIDGETS).orElseThrow().string("id"));
    Assertions.assertTrue(By.position(15, 81).selectFrom(WIDGETS).isEmpty());
  }

  @Test
  @DisplayName("A position on the lower edge belongs to the next widget, not this one")
  void positionIsHalfOpen() {
    Assertions.assertEquals(
        "button_0", By.position(10, 20).selectFrom(WIDGETS).orElseThrow().string("id"));
    Assertions.assertTrue(By.position(110, 20).selectFrom(WIDGETS).isEmpty());
  }

  @Test
  @DisplayName("Every locator names the field the client expects")
  void targetsCarryTheWireFields() {
    Assertions.assertEquals("{\"id\":\"button_1\"}", By.id("button_1").asTarget().toJson());
    Assertions.assertEquals("{\"text\":\"Done\"}", By.text("Done").asTarget().toJson());
    Assertions.assertEquals(
        "{\"text\":\"Done\",\"index\":1}", By.text("Done", 1).asTarget().toJson());
    Assertions.assertEquals(
        "{\"translationKey\":\"gui.done\"}", By.translationKey("gui.done").asTarget().toJson());
    Assertions.assertEquals(
        "{\"role\":\"checkbox\",\"index\":1}", By.role("checkbox", 1).asTarget().toJson());
    Assertions.assertEquals("{\"slot\":4}", By.slot(4).asTarget().toJson());
    Assertions.assertEquals("{\"x\":1.5,\"y\":2.5}", By.position(1.5, 2.5).asTarget().toJson());
  }

  @Test
  @DisplayName("A package locator matches widgets of that package and its subpackages only")
  void packageMatchesClassesBelowThePackage() {
    List<JsonValue> widgets =
        List.of(
            JsonValue.parse("{\"id\":\"a\",\"className\":\"net.minecraft.client.gui.Button\"}"),
            JsonValue.parse("{\"id\":\"b\",\"className\":\"com.example.mod.gui.ModButton\"}"),
            JsonValue.parse("{\"id\":\"c\",\"className\":\"com.example.modextra.Button\"}"));

    Assertions.assertEquals(
        "b", By.fromPackage("com.example.mod").selectFrom(widgets).orElseThrow().string("id"));
    Assertions.assertEquals(
        1, widgets.stream().filter(By.fromPackage("com.example.mod")::matches).count());
  }

  @Test
  @DisplayName("A class name locator matches the exact class only")
  void classNameLocatorMatchesExactClass() {
    List<JsonValue> widgets =
        List.of(
            JsonValue.parse("{\"id\":\"a\",\"className\":\"com.example.mod.gui.ModButton\"}"),
            JsonValue.parse("{\"id\":\"b\",\"className\":\"com.example.mod.gui.ModButtonExtra\"}"),
            JsonValue.parse("{\"id\":\"c\"}"));

    Assertions.assertEquals(
        List.of("a"),
        widgets.stream()
            .filter(By.className("com.example.mod.gui.ModButton")::matches)
            .map(widget -> widget.string("id"))
            .toList());
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> By.className("ModButton").asTarget());
  }

  @Test
  @DisplayName("Combined locators match only where both match")
  void combinedLocatorsNeedBothMatches() {
    List<JsonValue> widgets =
        List.of(
            JsonValue.parse("{\"id\":\"a\",\"text\":\"Done\",\"className\":\"net.minecraft.B\"}"),
            JsonValue.parse("{\"id\":\"b\",\"text\":\"Done\",\"className\":\"com.example.B\"}"));

    Assertions.assertEquals(
        "b",
        By.text("Done")
            .and(By.fromPackage("com.example"))
            .selectFrom(widgets)
            .orElseThrow()
            .string("id"));
  }

  @Test
  @DisplayName("A test-side locator targets the widget center and has no target of its own")
  void testSideLocatorsTargetTheWidgetCenter() {
    By locator = By.fromPackage("com.example");
    JsonValue target = JsonValue.parse(locator.targetOf(WIDGETS.get(0)).toJson());

    Assertions.assertEquals(60.0, target.number("x"));
    Assertions.assertEquals(30.0, target.number("y"));
    Assertions.assertThrows(UnsupportedOperationException.class, locator::asTarget);
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> By.id("a").and(locator).asTarget());
  }

  @Test
  @DisplayName("Tooltip locators match the tooltip text or its translation key in the test")
  void tooltipLocatorsMatchTheTooltip() {
    List<JsonValue> widgets =
        List.of(
            JsonValue.parse("{\"id\":\"a\",\"tooltip\":\"Delete\"}"),
            JsonValue.parse(
                "{\"id\":\"b\",\"tooltip\":\"Delete\",\"tooltipTranslationKey\":\"gui.delete\"}"));

    Assertions.assertEquals(
        "a", By.tooltip("Delete").selectFrom(widgets).orElseThrow().string("id"));
    Assertions.assertEquals(
        "b", By.tooltip("Delete", 1).selectFrom(widgets).orElseThrow().string("id"));
    Assertions.assertEquals(
        "b", By.tooltipTranslationKey("gui.delete").selectFrom(widgets).orElseThrow().string("id"));
    Assertions.assertThrows(UnsupportedOperationException.class, By.tooltip("Delete")::asTarget);
  }

  @Test
  @DisplayName("An index picks one of several matches of any locator")
  void withIndexPicksOneMatch() {
    Assertions.assertEquals(
        "button_2", By.text("Done").withIndex(1).selectFrom(WIDGETS).orElseThrow().string("id"));
    Assertions.assertEquals(
        "{\"text\":\"Done\",\"index\":1}", By.text("Done").withIndex(1).asTarget().toJson());
    Assertions.assertEquals(
        "button_1",
        By.position(15, 65)
            .and(By.text("Done"))
            .withIndex(0)
            .selectFrom(WIDGETS)
            .orElseThrow()
            .string("id"));
    Assertions.assertTrue(By.fromPackage("net.minecraft").withIndex(0).acceptsSeveralMatches());
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> By.fromPackage("net.minecraft").withIndex(-1));
  }
}
