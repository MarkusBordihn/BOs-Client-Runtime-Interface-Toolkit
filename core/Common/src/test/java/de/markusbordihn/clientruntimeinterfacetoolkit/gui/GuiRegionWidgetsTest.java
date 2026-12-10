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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetMatch;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GuiRegionWidgetsTest {

  private static final String SCREEN_CLASS_NAME = "com.example.dailyrewards.RewardScreen";
  private static final WidgetBounds FRAME = new WidgetBounds(0, 0, 320, 240);
  private static final GuiRegion DAY_ONE =
      GuiRegion.of("daily_rewards:day_1", 10, 20, 30, 40)
          .withText("Day 1", "daily_rewards.day")
          .withTooltip("Claim the reward", "daily_rewards.claim")
          .withValue("claimed");

  private final List<String> duplicateIds = new ArrayList<>();

  private static CursorSnapshot cursorAt(double x, double y) {
    return new CursorSnapshot(x, y, CoordinateSpace.GUI);
  }

  private List<WidgetDescriptor> widgetsOf(List<GuiRegion> regions, CursorSnapshot cursor) {
    return GuiRegionWidgets.widgetsOf(
        regions, SCREEN_CLASS_NAME, cursor, FRAME, String::length, this.duplicateIds::add);
  }

  @Test
  @DisplayName("A region is reported like a widget with its id, labels, value and bounds")
  void regionIsReportedLikeAWidget() {
    WidgetDescriptor widget = this.widgetsOf(List.of(DAY_ONE), cursorAt(0, 0)).get(0);

    Assertions.assertEquals("daily_rewards:day_1", widget.id());
    Assertions.assertEquals(WidgetRole.REGION, widget.role());
    Assertions.assertEquals(SCREEN_CLASS_NAME, widget.className());
    Assertions.assertEquals("Day 1", widget.text());
    Assertions.assertEquals(5, widget.textWidth());
    Assertions.assertEquals("daily_rewards.day", widget.translationKey());
    Assertions.assertEquals("Claim the reward", widget.tooltip());
    Assertions.assertEquals("daily_rewards.claim", widget.tooltipTranslationKey());
    Assertions.assertEquals("claimed", widget.value());
    Assertions.assertEquals(new WidgetBounds(10, 20, 30, 40), widget.bounds());
    Assertions.assertTrue(widget.enabled());
    Assertions.assertTrue(widget.visible());
    Assertions.assertFalse(widget.hovered());
    Assertions.assertFalse(widget.clipped());
  }

  @Test
  @DisplayName("The cursor inside the bounds marks a region hovered, the far edge does not")
  void cursorInsideMarksRegionHovered() {
    Assertions.assertTrue(this.widgetsOf(List.of(DAY_ONE), cursorAt(10, 20)).get(0).hovered());
    Assertions.assertTrue(this.widgetsOf(List.of(DAY_ONE), cursorAt(39.5, 59.5)).get(0).hovered());
    Assertions.assertFalse(this.widgetsOf(List.of(DAY_ONE), cursorAt(40, 20)).get(0).hovered());
  }

  @Test
  @DisplayName("A region reaching past the drawn GUI area is clipped")
  void regionPastTheFrameIsClipped() {
    GuiRegion outside = GuiRegion.of("daily_rewards:outside", 300, 230, 40, 20);

    Assertions.assertTrue(this.widgetsOf(List.of(outside), cursorAt(0, 0)).get(0).clipped());
  }

  @Test
  @DisplayName("A second region with a taken id is skipped and reported")
  void duplicateIdIsSkippedAndReported() {
    GuiRegion copy = GuiRegion.of("daily_rewards:day_1", 100, 100, 10, 10);

    List<WidgetDescriptor> widgets = this.widgetsOf(List.of(DAY_ONE, copy), cursorAt(0, 0));

    Assertions.assertEquals(1, widgets.size());
    Assertions.assertEquals(new WidgetBounds(10, 20, 30, 40), widgets.get(0).bounds());
    Assertions.assertEquals(List.of("daily_rewards:day_1"), this.duplicateIds);
  }

  @Test
  @DisplayName("Regions resolve by id, text and role, and a disabled one refuses a click")
  void regionsResolveLikeWidgets() {
    GuiRegion tab =
        GuiRegion.of("daily_rewards:tab_week", 60, 20, 30, 10)
            .withRole(WidgetRole.TAB)
            .withText("Week", null)
            .withEnabled(false);
    GuiSnapshot snapshot =
        new GuiSnapshot(
            ScreenSnapshot.CLOSED,
            true,
            this.widgetsOf(List.of(DAY_ONE, tab), cursorAt(0, 0)),
            List.of(),
            false,
            true);

    WidgetMatch byId =
        WidgetResolver.resolve(snapshot, new WidgetTarget.ById("daily_rewards:day_1"), true);
    Assertions.assertFalse(byId.isRefused(), String.valueOf(byId.refusal()));
    Assertions.assertEquals(25.0d, byId.target().bounds().centerX());
    WidgetMatch byText =
        WidgetResolver.resolve(
            snapshot, new WidgetTarget.ByText("Day 1", WidgetTarget.NO_INDEX), true);
    Assertions.assertFalse(byText.isRefused(), String.valueOf(byText.refusal()));
    WidgetMatch disabledTab =
        WidgetResolver.resolve(
            snapshot, new WidgetTarget.ByRole(WidgetRole.TAB, WidgetTarget.NO_INDEX), true);
    Assertions.assertTrue(disabledTab.isRefused());
  }

  @Test
  @DisplayName("A region id without a mod id namespace or an empty area is rejected")
  void invalidRegionsAreRejected() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GuiRegion.of("day_1", 0, 0, 1, 1));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GuiRegion.of("w:0.1", 0, 0, 1, 1));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GuiRegion.of("Daily:day", 0, 0, 1, 1));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> GuiRegion.of("daily_rewards:day_1", 0, 0, 0, 5));
  }
}
