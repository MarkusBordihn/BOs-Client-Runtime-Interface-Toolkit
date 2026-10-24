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

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutIssue;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LayoutInspectionTest {

  private static final WidgetBounds BUTTON_BOUNDS = new WidgetBounds(10, 20, 100, 20);

  @Test
  @DisplayName("A clipped widget lies outside, a clipped row of a list does not")
  void clippedWidgetLiesOutsideUnlessInsideAList() {
    WidgetDescriptor clipped = this.widget("w:0", WidgetRole.BUTTON, BUTTON_BOUNDS, true);
    WidgetDescriptor list =
        this.widget("w:1", WidgetRole.LIST, new WidgetBounds(0, 60, 200, 100), false);
    WidgetDescriptor row =
        this.widget("w:1.0", WidgetRole.LIST_ENTRY, new WidgetBounds(0, 150, 200, 20), true);
    WidgetDescriptor rowButton =
        this.widget("w:1.0.0", WidgetRole.BUTTON, new WidgetBounds(5, 150, 50, 20), true);

    Assertions.assertEquals(
        List.of(new LayoutIssue(LayoutCheck.OUTSIDE, clipped, null)),
        this.inspect(LayoutCheck.OUTSIDE, clipped, list, row, rowButton));
  }

  @Test
  @DisplayName("Overlapping leaf widgets are reported, touching edges and parents are not")
  void overlappingLeafWidgetsAreReported() {
    WidgetDescriptor button = this.button("w:0", BUTTON_BOUNDS);
    WidgetDescriptor overlapping = this.button("w:1", new WidgetBounds(100, 30, 100, 20));
    WidgetDescriptor touching = this.button("w:2", new WidgetBounds(10, 40, 80, 20));
    WidgetDescriptor container =
        this.widget("w:3", WidgetRole.CONTAINER, new WidgetBounds(0, 0, 300, 300), false);
    WidgetDescriptor row =
        this.widget("w:4", WidgetRole.LIST_ENTRY, new WidgetBounds(0, 200, 200, 20), false);
    WidgetDescriptor rowButton = this.button("w:4.0", new WidgetBounds(5, 200, 50, 20));

    Assertions.assertEquals(
        List.of(new LayoutIssue(LayoutCheck.OVERLAP, button, overlapping)),
        this.inspect(
            LayoutCheck.OVERLAP, button, overlapping, touching, container, row, rowButton));
  }

  @Test
  @DisplayName("Text wider than a button minus its margins overflows, an edit box never does")
  void textWiderThanButtonOverflows() {
    WidgetDescriptor overflowing = this.withTextWidth(this.button("w:0", BUTTON_BOUNDS), 97);
    WidgetDescriptor fitting = this.withTextWidth(this.button("w:1", BUTTON_BOUNDS), 96);
    WidgetDescriptor editBox =
        this.withTextWidth(this.widget("w:2", WidgetRole.EDIT_BOX, BUTTON_BOUNDS, false), 300);

    Assertions.assertEquals(
        List.of(new LayoutIssue(LayoutCheck.TEXT_OVERFLOW, overflowing, null)),
        this.inspect(LayoutCheck.TEXT_OVERFLOW, overflowing, fitting, editBox));
  }

  @Test
  @DisplayName("An image button and a plain text button never overflow")
  void imageAndPlainTextButtonsNeverOverflow() {
    WidgetDescriptor imageButton =
        this.withTextWidth(
            this.withClassName(
                this.button("w:0", BUTTON_BOUNDS),
                "net.minecraft.client.gui.components.ImageButton"),
            300);
    WidgetDescriptor plainTextButton =
        this.withTextWidth(
            this.withClassName(
                this.button("w:1", BUTTON_BOUNDS),
                "net.minecraft.client.gui.components.PlainTextButton"),
            100);

    Assertions.assertEquals(
        List.of(), this.inspect(LayoutCheck.TEXT_OVERFLOW, imageButton, plainTextButton));
  }

  @Test
  @DisplayName("A missing translation shows its key, a version, address or file name is no key")
  void missingTranslationShowsItsKey() {
    WidgetDescriptor untranslated =
        this.withText(this.button("w:0", BUTTON_BOUNDS), "gui.done", "gui.done");
    WidgetDescriptor literalKey =
        this.withText(this.button("w:1", BUTTON_BOUNDS), "screen.easy_npc.title", null);
    WidgetDescriptor version = this.withText(this.button("w:2", BUTTON_BOUNDS), "1.21.11", null);
    WidgetDescriptor translated =
        this.withText(this.button("w:3", BUTTON_BOUNDS), "Done", "gui.done");
    WidgetDescriptor address =
        this.withText(this.button("w:4", BUTTON_BOUNDS), "play.example.com", null);
    WidgetDescriptor fileName =
        this.withText(this.button("w:5", BUTTON_BOUNDS), "config.client.toml", null);

    Assertions.assertEquals(
        List.of(
            new LayoutIssue(LayoutCheck.RAW_TRANSLATION_KEY, untranslated, null),
            new LayoutIssue(LayoutCheck.RAW_TRANSLATION_KEY, literalKey, null)),
        this.inspect(
            LayoutCheck.RAW_TRANSLATION_KEY,
            untranslated,
            literalKey,
            version,
            translated,
            address,
            fileName));
  }

  @Test
  @DisplayName("An ignored id matching neither a widget nor a parent of one is named")
  void unmatchedIgnoredWidgetIdsAreNamed() {
    WidgetDescriptor container =
        this.widget("w:0", WidgetRole.CONTAINER, new WidgetBounds(0, 0, 300, 300), false);
    WidgetDescriptor child = this.widget("w:0.1", WidgetRole.BUTTON, BUTTON_BOUNDS, false);

    Assertions.assertEquals(
        List.of("w:0.2", "w:9"),
        LayoutInspection.unmatchedIgnoredWidgetIds(
            new StateCondition.LayoutClean(
                EnumSet.allOf(LayoutCheck.class), Set.of("w:0", "w:0.1", "w:0.2", "w:9")),
            this.gui(container, child)));
  }

  @Test
  @DisplayName("An ignored widget hides itself and its children from every check")
  void ignoredWidgetHidesItselfAndItsChildren() {
    WidgetDescriptor container =
        this.widget("w:0", WidgetRole.CONTAINER, new WidgetBounds(0, 0, 300, 300), true);
    WidgetDescriptor child = this.widget("w:0.0", WidgetRole.BUTTON, BUTTON_BOUNDS, true);
    WidgetDescriptor overlapping = this.button("w:1", BUTTON_BOUNDS);

    Assertions.assertEquals(
        List.of(),
        LayoutInspection.inspect(
            new StateCondition.LayoutClean(EnumSet.allOf(LayoutCheck.class), Set.of("w:0")),
            this.gui(container, child, overlapping)));
  }

  @Test
  @DisplayName("An invisible widget is never reported")
  void invisibleWidgetIsNeverReported() {
    WidgetDescriptor hidden = this.button("w:0", BUTTON_BOUNDS);
    WidgetDescriptor invisible =
        new WidgetDescriptor(
            hidden.id(),
            hidden.role(),
            hidden.className(),
            "gui.done",
            500,
            null,
            null,
            null,
            hidden.bounds(),
            true,
            false,
            false,
            false,
            true,
            null);

    Assertions.assertEquals(
        List.of(),
        LayoutInspection.inspect(
            new StateCondition.LayoutClean(EnumSet.allOf(LayoutCheck.class), Set.of()),
            this.gui(invisible, this.button("w:1", BUTTON_BOUNDS))));
  }

  private List<LayoutIssue> inspect(LayoutCheck check, WidgetDescriptor... widgets) {
    return LayoutInspection.inspect(
        new StateCondition.LayoutClean(Set.of(check), Set.of()), this.gui(widgets));
  }

  private GuiSnapshot gui(WidgetDescriptor... widgets) {
    return new GuiSnapshot(
        SnapshotFixtures.titleScreen(), true, List.of(widgets), List.of(), false, true);
  }

  private WidgetDescriptor button(String id, WidgetBounds bounds) {
    return this.widget(id, WidgetRole.BUTTON, bounds, false);
  }

  private WidgetDescriptor widget(
      String id, WidgetRole role, WidgetBounds bounds, boolean clipped) {
    return new WidgetDescriptor(
        id, role, null, null, 0, null, null, null, bounds, true, true, false, false, clipped, null);
  }

  private WidgetDescriptor withClassName(WidgetDescriptor widget, String className) {
    return new WidgetDescriptor(
        widget.id(),
        widget.role(),
        className,
        widget.text(),
        widget.textWidth(),
        widget.translationKey(),
        null,
        null,
        widget.bounds(),
        true,
        true,
        false,
        false,
        widget.clipped(),
        null);
  }

  private WidgetDescriptor withTextWidth(WidgetDescriptor widget, int textWidth) {
    return new WidgetDescriptor(
        widget.id(),
        widget.role(),
        widget.className(),
        "Label",
        textWidth,
        null,
        null,
        null,
        widget.bounds(),
        true,
        true,
        false,
        false,
        widget.clipped(),
        null);
  }

  private WidgetDescriptor withText(WidgetDescriptor widget, String text, String translationKey) {
    return new WidgetDescriptor(
        widget.id(),
        widget.role(),
        widget.className(),
        text,
        0,
        translationKey,
        null,
        null,
        widget.bounds(),
        true,
        true,
        false,
        false,
        widget.clipped(),
        null);
  }
}
