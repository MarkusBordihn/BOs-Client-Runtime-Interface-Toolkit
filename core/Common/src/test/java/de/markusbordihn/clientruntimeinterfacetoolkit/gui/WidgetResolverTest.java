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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetMatch;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WidgetResolverTest {

  private static WidgetMatch resolve(WidgetTarget target, boolean requireEnabled) {
    return WidgetResolver.resolve(GuiFixtures.screen(), target, requireEnabled);
  }

  private static WidgetTarget byText(String text) {
    return new WidgetTarget.ByText(text, WidgetTarget.NO_INDEX);
  }

  @Test
  @DisplayName("Resolves a widget by its identifier")
  void resolvesById() {
    WidgetMatch match = resolve(new WidgetTarget.ById(GuiFixtures.BUTTON_ID), true);
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, match.target().id());
    Assertions.assertEquals(GuiFixtures.BUTTON_BOUNDS, match.target().bounds());
  }

  @Test
  @DisplayName("Refuses an identifier that no open widget carries")
  void refusesAnUnknownId() {
    WidgetMatch match = resolve(new WidgetTarget.ById("w:99"), true);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
  }

  @Test
  @DisplayName("Refuses a disabled widget for an action that needs it enabled")
  void refusesADisabledWidget() {
    WidgetMatch match = resolve(new WidgetTarget.ById(GuiFixtures.DISABLED_BUTTON_ID), true);
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, match.refusal().code());
  }

  @Test
  @DisplayName("Resolves a disabled widget when the action does not need it enabled")
  void resolvesADisabledWidgetForHover() {
    WidgetMatch match = resolve(new WidgetTarget.ById(GuiFixtures.DISABLED_BUTTON_ID), false);
    Assertions.assertEquals(GuiFixtures.DISABLED_BUTTON_ID, match.target().id());
  }

  @Test
  @DisplayName("Resolves a widget by its label")
  void resolvesByText() {
    WidgetMatch match = resolve(byText(GuiFixtures.BUTTON_TEXT), true);
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, match.target().id());
  }

  @Test
  @DisplayName("Refuses a label that more than one widget carries")
  void refusesAnAmbiguousText() {
    WidgetMatch match = resolve(byText(GuiFixtures.AMBIGUOUS_TEXT), true);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
    Assertions.assertTrue(match.refusal().message().contains("w:4, w:5"));
  }

  @Test
  @DisplayName("Picks one of several widgets with the same label by index")
  void picksAnAmbiguousTextByIndex() {
    WidgetMatch match = resolve(new WidgetTarget.ByText(GuiFixtures.AMBIGUOUS_TEXT, 1), true);
    Assertions.assertEquals("w:5", match.target().id());
  }

  @Test
  @DisplayName("Refuses an index beyond the matching widgets")
  void refusesAnIndexBeyondTheMatches() {
    WidgetMatch match = resolve(new WidgetTarget.ByText(GuiFixtures.AMBIGUOUS_TEXT, 2), true);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
    Assertions.assertTrue(match.refusal().message().contains("index 2"));
  }

  @Test
  @DisplayName("Skips an invisible widget while matching a label")
  void skipsAnInvisibleWidget() {
    WidgetMatch match = resolve(byText(GuiFixtures.HIDDEN_BUTTON_TEXT), true);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
  }

  @Test
  @DisplayName("Resolves a widget by its translation key")
  void resolvesByTranslationKey() {
    WidgetMatch match =
        resolve(
            new WidgetTarget.ByTranslationKey(
                GuiFixtures.BUTTON_TRANSLATION_KEY, WidgetTarget.NO_INDEX),
            true);
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, match.target().id());
  }

  @Test
  @DisplayName("Picks one of several widgets with the same role by index")
  void picksARoleByIndex() {
    WidgetMatch ambiguous =
        resolve(new WidgetTarget.ByRole(WidgetRole.EDIT_BOX, WidgetTarget.NO_INDEX), true);
    WidgetMatch second = resolve(new WidgetTarget.ByRole(WidgetRole.EDIT_BOX, 1), true);

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, ambiguous.refusal().code());
    Assertions.assertTrue(ambiguous.refusal().message().contains("role editbox"));
    Assertions.assertEquals(GuiFixtures.EDIT_BOX_ID, second.target().id());
  }

  @Test
  @DisplayName("Resolves a container slot by its index")
  void resolvesBySlot() {
    WidgetMatch match =
        WidgetResolver.resolve(
            GuiFixtures.container(), new WidgetTarget.BySlot(GuiFixtures.FILLED_SLOT), true);
    Assertions.assertTrue(match.target().isSlot());
    Assertions.assertEquals(GuiFixtures.FILLED_SLOT, match.target().slotIndex());
  }

  @Test
  @DisplayName("Refuses a slot index that the open menu does not have")
  void refusesAnUnknownSlot() {
    WidgetMatch match =
        WidgetResolver.resolve(GuiFixtures.container(), new WidgetTarget.BySlot(42), true);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
  }

  @Test
  @DisplayName("Takes a position as the target without looking for a widget")
  void takesAPositionAsTheTarget() {
    WidgetMatch match = resolve(new WidgetTarget.ByPosition(40.0d, 60.0d), true);
    Assertions.assertEquals(40.0d, match.target().bounds().centerX());
    Assertions.assertEquals(60.0d, match.target().bounds().centerY());
    Assertions.assertNull(match.widget());
  }

  @Test
  @DisplayName("Resolves the focused edit box when no target is given")
  void resolvesTheFocusedEditBox() {
    WidgetMatch match = WidgetResolver.resolveFocusedEditBox(GuiFixtures.screen());
    Assertions.assertEquals(GuiFixtures.FOCUSED_EDIT_BOX_ID, match.target().id());
    Assertions.assertEquals(WidgetRole.EDIT_BOX, match.widget().role());
  }

  @Test
  @DisplayName("Refuses a missing target while no edit box is focused")
  void refusesWithoutAFocusedEditBox() {
    List<WidgetDescriptor> unfocused =
        GuiFixtures.widgets().stream().filter(widget -> !widget.focused()).toList();
    GuiSnapshot snapshot =
        new GuiSnapshot(GuiFixtures.screen().screen(), true, unfocused, List.of(), false, true);

    WidgetMatch match = WidgetResolver.resolveFocusedEditBox(snapshot);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, match.refusal().code());
  }
}
