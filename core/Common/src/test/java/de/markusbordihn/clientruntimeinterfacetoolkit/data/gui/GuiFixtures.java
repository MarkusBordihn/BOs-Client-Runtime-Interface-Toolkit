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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.gui;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.List;

public final class GuiFixtures {

  public static final String BUTTON_ID = "w:0";
  public static final String DISABLED_BUTTON_ID = "w:1";
  public static final String FOCUSED_EDIT_BOX_ID = "w:2";
  public static final String EDIT_BOX_ID = "w:3";
  public static final String HIDDEN_BUTTON_ID = "w:6";
  public static final String CLIPPED_BUTTON_ID = "w:7";

  public static final String BUTTON_TEXT = "Done";
  public static final String BUTTON_TRANSLATION_KEY = "gui.done";
  public static final String BUTTON_TOOLTIP = "Closes the screen";
  public static final String BUTTON_TOOLTIP_TRANSLATION_KEY = "gui.done.tooltip";
  public static final String AMBIGUOUS_TEXT = "Reset";
  public static final String HIDDEN_BUTTON_TEXT = "Hidden";
  public static final String CLIPPED_BUTTON_TEXT = "Scrolled away";
  public static final String FOCUSED_EDIT_BOX_VALUE = "abc";
  public static final String EDIT_BOX_VALUE = "xyz";

  public static final int BUTTON_TEXT_WIDTH = 22;
  public static final int CLIPPED_BUTTON_TEXT_WIDTH = 120;

  public static final WidgetBounds BUTTON_BOUNDS = new WidgetBounds(10, 20, 100, 20);
  public static final WidgetBounds FOCUSED_EDIT_BOX_BOUNDS = new WidgetBounds(10, 80, 100, 20);
  public static final WidgetBounds EDIT_BOX_BOUNDS = new WidgetBounds(10, 110, 100, 20);
  public static final WidgetBounds CLIPPED_BUTTON_BOUNDS = new WidgetBounds(10, 230, 100, 20);

  public static final int FILLED_SLOT = 0;
  public static final int EMPTY_SLOT = 1;
  public static final int INACTIVE_SLOT = 5;
  public static final WidgetBounds FILLED_SLOT_BOUNDS =
      new WidgetBounds(80, 104, SlotDescriptor.SIZE, SlotDescriptor.SIZE);

  private GuiFixtures() {}

  public static GuiSnapshot screen() {
    return new GuiSnapshot(SnapshotFixtures.titleScreen(), true, widgets(), List.of(), false, true);
  }

  public static GuiSnapshot unclosableScreen() {
    return new GuiSnapshot(
        SnapshotFixtures.titleScreen(), false, widgets(), List.of(), false, true);
  }

  public static GuiSnapshot container() {
    return new GuiSnapshot(
        SnapshotFixtures.containerScreen(), true, widgets(), slots(), false, true);
  }

  public static GuiSnapshot closed() {
    return GuiSnapshot.CLOSED;
  }

  public static List<WidgetDescriptor> widgets() {
    return List.of(
        button(BUTTON_ID, BUTTON_TEXT, BUTTON_TRANSLATION_KEY, BUTTON_BOUNDS, true, true)
            .withTooltip(BUTTON_TOOLTIP, BUTTON_TOOLTIP_TRANSLATION_KEY),
        button(
            DISABLED_BUTTON_ID,
            "Cancel",
            "gui.cancel",
            new WidgetBounds(10, 50, 100, 20),
            false,
            true),
        editBox(FOCUSED_EDIT_BOX_ID, FOCUSED_EDIT_BOX_BOUNDS, true, FOCUSED_EDIT_BOX_VALUE),
        editBox(EDIT_BOX_ID, EDIT_BOX_BOUNDS, false, EDIT_BOX_VALUE),
        button("w:4", AMBIGUOUS_TEXT, null, new WidgetBounds(10, 140, 100, 20), true, true),
        button("w:5", AMBIGUOUS_TEXT, null, new WidgetBounds(10, 170, 100, 20), true, true),
        button(
            HIDDEN_BUTTON_ID,
            HIDDEN_BUTTON_TEXT,
            null,
            new WidgetBounds(10, 200, 100, 20),
            true,
            false),
        clippedButton());
  }

  public static List<SlotDescriptor> slots() {
    return List.of(
        new SlotDescriptor(
            FILLED_SLOT,
            true,
            FILLED_SLOT_BOUNDS,
            new ItemStackSnapshot(FILLED_SLOT, "minecraft:stone_sword", 1, "Stone Sword", 12, 131)),
        new SlotDescriptor(
            EMPTY_SLOT,
            true,
            new WidgetBounds(98, 104, SlotDescriptor.SIZE, SlotDescriptor.SIZE),
            ItemStackSnapshot.empty(EMPTY_SLOT)),
        new SlotDescriptor(
            INACTIVE_SLOT,
            false,
            new WidgetBounds(170, 104, SlotDescriptor.SIZE, SlotDescriptor.SIZE),
            ItemStackSnapshot.empty(INACTIVE_SLOT)));
  }

  private static WidgetDescriptor button(
      String id,
      String text,
      String translationKey,
      WidgetBounds bounds,
      boolean enabled,
      boolean visible) {
    return new WidgetDescriptor(
        id,
        WidgetRole.BUTTON,
        "net.minecraft.client.gui.components.Button",
        text,
        BUTTON_TEXT_WIDTH,
        translationKey,
        null,
        null,
        bounds,
        enabled,
        visible,
        false,
        false,
        false,
        null);
  }

  private static WidgetDescriptor clippedButton() {
    return new WidgetDescriptor(
        CLIPPED_BUTTON_ID,
        WidgetRole.BUTTON,
        "net.minecraft.client.gui.components.Button",
        CLIPPED_BUTTON_TEXT,
        CLIPPED_BUTTON_TEXT_WIDTH,
        null,
        null,
        null,
        CLIPPED_BUTTON_BOUNDS,
        true,
        true,
        false,
        false,
        true,
        null);
  }

  public static WidgetDescriptor editBox(
      String id, WidgetBounds bounds, boolean focused, String value) {
    return new WidgetDescriptor(
        id,
        WidgetRole.EDIT_BOX,
        "net.minecraft.client.gui.components.EditBox",
        null,
        0,
        null,
        null,
        null,
        bounds,
        true,
        true,
        focused,
        false,
        false,
        value);
  }
}
