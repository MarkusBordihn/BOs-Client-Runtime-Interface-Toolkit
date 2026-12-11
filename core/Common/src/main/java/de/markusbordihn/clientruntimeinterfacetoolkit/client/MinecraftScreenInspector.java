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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.SlotDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiRegionWidgets;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.WidgetRoleMapper;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ItemStackCapture;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.ItemTabButton;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationThunk;
import net.minecraft.client.gui.narration.NarrationTrigger;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

public final class MinecraftScreenInspector {

  private static final String ROOT_ID = "w:";
  private static final String ID_SEPARATOR = ".";

  private final ContainerScreenBounds containerScreenBounds;

  public MinecraftScreenInspector(ContainerScreenBounds containerScreenBounds) {
    this.containerScreenBounds = containerScreenBounds;
  }

  public GuiSnapshot inspect(GuiQuery query) {
    Minecraft minecraft = Minecraft.getInstance();
    Screen screen = minecraft.gui.screen();
    if (screen == null) {
      return GuiSnapshot.CLOSED;
    }

    CursorSnapshot cursor = ScreenStateCapture.captureCursor(minecraft);
    WidgetBounds frameBounds = ScreenRenderObservation.guiBounds();
    ScreenWalk walk = new ScreenWalk(query, cursor, minecraft.font, frameBounds);
    walk.visitChildren(screen.children(), "", 1);
    walk.addRegions(
        GuiRegionWidgets.widgetsOf(
            GuiRegions.INSTANCE.regionsOf(screen),
            screen.getClass().getName(),
            cursor,
            frameBounds,
            minecraft.font::width,
            GuiRegions.INSTANCE::reportDuplicateId));
    return new GuiSnapshot(
        ScreenStateCapture.captureScreen(minecraft),
        screen.shouldCloseOnEsc(),
        walk.widgets,
        this.captureSlots(screen),
        walk.truncated,
        walk.frameBounds != null);
  }

  private List<SlotDescriptor> captureSlots(Screen screen) {
    if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
      return List.of();
    }

    int left = this.containerScreenBounds.left(containerScreen);
    int top = this.containerScreenBounds.top(containerScreen);
    List<Slot> menuSlots = containerScreen.getMenu().slots;
    List<SlotDescriptor> slots = new ArrayList<>(menuSlots.size());
    RegistryAccess registries = Minecraft.getInstance().level.registryAccess();
    for (Slot slot : menuSlots) {
      slots.add(
          new SlotDescriptor(
              slot.index,
              slot.isActive(),
              new WidgetBounds(
                  left + slot.x, top + slot.y, SlotDescriptor.SIZE, SlotDescriptor.SIZE),
              ItemStackCapture.captureWithNbt(slot.index, slot.getItem(), registries)));
    }

    return slots;
  }

  private static final class ScreenWalk {

    private final GuiQuery query;
    private final double cursorX;
    private final double cursorY;
    private final Font font;
    private final WidgetBounds frameBounds;
    private final List<WidgetDescriptor> widgets = new ArrayList<>();
    private final Set<GuiEventListener> ancestors =
        Collections.newSetFromMap(new IdentityHashMap<>());
    private WidgetBounds clip;
    private boolean truncated;

    private ScreenWalk(GuiQuery query, CursorSnapshot cursor, Font font, WidgetBounds frameBounds) {
      this.query = query;
      this.cursorX = cursor.x();
      this.cursorY = cursor.y();
      this.font = font;
      this.frameBounds = frameBounds;
    }

    private static WidgetRole roleOf(GuiEventListener element) {
      List<String> superclassNames = new ArrayList<>();
      for (Class<?> type = element.getClass();
          type != null && type != Object.class;
          type = type.getSuperclass()) {
        superclassNames.add(type.getSimpleName());
      }

      return WidgetRoleMapper.roleOf(superclassNames, element instanceof ContainerEventHandler);
    }

    private static WidgetBounds boundsOf(ScreenRectangle rectangle) {
      return new WidgetBounds(
          rectangle.left(), rectangle.top(), rectangle.width(), rectangle.height());
    }

    private static String widgetValue(AbstractWidget widget) {
      if (widget instanceof EditBox editBox) {
        return editBox.getValue();
      }

      if (widget instanceof Checkbox checkbox) {
        return String.valueOf(checkbox.selected());
      }

      if (widget instanceof CycleButton<?> cycleButton) {
        return String.valueOf(cycleButton.getValue());
      }

      return null;
    }

    private static WidgetDescriptor withTooltipOf(WidgetDescriptor descriptor, Tooltip tooltip) {
      if (tooltip == null) {
        return descriptor;
      }

      TooltipNarration narration = new TooltipNarration();
      tooltip.updateNarration(narration);
      if (narration.hint == null) {
        return descriptor;
      }

      return descriptor.withTooltip(
          narration.hint.getString(), ScreenStateCapture.translationKeyOf(narration.hint));
    }

    private static String childId(String parentId, int index) {
      if (parentId.isEmpty()) {
        return ROOT_ID + index;
      }

      return parentId + ID_SEPARATOR + index;
    }

    private void visitChildren(
        List<? extends GuiEventListener> children, String parentId, int depth) {
      if (depth > this.query.maxDepth()) {
        this.truncated = true;
        return;
      }

      int index = 0;
      for (GuiEventListener child : children) {
        this.visit(child, childId(parentId, index), depth);
        index++;
      }
    }

    private void visit(GuiEventListener element, String id, int depth) {
      if (this.widgets.size() >= this.query.maxWidgets()) {
        this.truncated = true;
        return;
      }

      if (element instanceof AbstractWidget widget
          && !widget.isVisible()
          && !this.query.includeInvisible()) {
        return;
      }

      if (!this.ancestors.add(element)) {
        return;
      }

      this.widgets.add(this.describe(element, id));
      if (element instanceof AbstractSelectionList<?> selectionList) {
        WidgetBounds enclosingClip = this.clip;
        this.clip = boundsOf(selectionList.getRectangle());
        this.visitEntries(selectionList, id, depth + 1);
        this.clip = enclosingClip;
      } else if (element instanceof ContainerEventHandler container) {
        this.visitChildren(container.children(), id, depth + 1);
      }

      this.ancestors.remove(element);
    }

    private WidgetDescriptor describe(GuiEventListener element, String id) {
      if (element instanceof AbstractWidget widget) {
        Component message = widget.getMessage();
        WidgetBounds bounds = boundsOf(widget.getRectangle());
        return withTooltipOf(
            new WidgetDescriptor(
                id,
                roleOf(widget),
                widget.getClass().getName(),
                message.getString(),
                this.drawnTextWidth(widget, message),
                ScreenStateCapture.translationKeyOf(message),
                null,
                null,
                bounds,
                widget.active,
                widget.isVisible(),
                widget.isFocused(),
                widget.isHovered(),
                this.clipped(bounds),
                widgetValue(widget)),
            widget.tooltip.get());
      }

      WidgetBounds bounds = boundsOf(element.getRectangle());
      return new WidgetDescriptor(
          id,
          roleOf(element),
          element.getClass().getName(),
          null,
          0,
          null,
          null,
          null,
          bounds,
          true,
          true,
          element.isFocused(),
          element.isMouseOver(this.cursorX, this.cursorY),
          this.clipped(bounds),
          null);
    }

    private int drawnTextWidth(AbstractWidget widget, Component message) {
      if (drawsOnlyItsIconAndNarratesTheMessage(widget)) {
        return 0;
      }

      return this.font.width(message);
    }

    private static boolean drawsOnlyItsIconAndNarratesTheMessage(AbstractWidget widget) {
      if (widget instanceof ImageButton || widget instanceof ItemTabButton) {
        return true;
      }

      if (widget instanceof CycleButton<?> cycleButton) {
        return cycleButton.displayState == CycleButton.DisplayState.HIDE;
      }

      return widget instanceof SpriteIconButton spriteIconButton
          && spriteIconButton.displayState == SpriteIconButton.DisplayState.ICON_ONLY;
    }

    private boolean clipped(WidgetBounds bounds) {
      if (this.clip != null && !this.clip.contains(bounds)) {
        return true;
      }

      return this.frameBounds != null && !this.frameBounds.contains(bounds);
    }

    private void addRegions(List<WidgetDescriptor> regionWidgets) {
      for (WidgetDescriptor regionWidget : regionWidgets) {
        if (this.widgets.size() >= this.query.maxWidgets()) {
          this.truncated = true;
          return;
        }

        this.widgets.add(regionWidget);
      }
    }

    private void visitEntries(AbstractSelectionList<?> selectionList, String parentId, int depth) {
      if (depth > this.query.maxDepth()) {
        this.truncated = true;
        return;
      }

      ScreenRectangle rectangle = selectionList.getRectangle();
      int rowLeft = selectionList.getRowLeft();
      int rowWidth = selectionList.getRowRight() - rowLeft;
      int rowCenterX = rowLeft + rowWidth / 2;
      int scanY = rectangle.top();
      int index = 0;
      for (GuiEventListener entry : selectionList.children()) {
        if (this.widgets.size() >= this.query.maxWidgets()) {
          this.truncated = true;
          return;
        }

        int entryY = scanY;
        while (entryY <= rectangle.bottom() && !entry.isMouseOver(rowCenterX, entryY)) {
          entryY++;
        }

        WidgetBounds bounds = WidgetBounds.EMPTY;
        if (entryY <= rectangle.bottom()) {
          int entryTop = entryY;
          while (entryY <= rectangle.bottom() && entry.isMouseOver(rowCenterX, entryY)) {
            entryY++;
          }
          scanY = entryY;
          bounds = new WidgetBounds(rowLeft, entryTop, rowWidth, entryY - entryTop);
        }

        this.addEntry(entry, childId(parentId, index), bounds, depth);
        index++;
      }
    }

    private void addEntry(GuiEventListener entry, String id, WidgetBounds bounds, int depth) {
      boolean visible = bounds.height() > 0;
      if (!visible && !this.query.includeInvisible()) {
        return;
      }

      String text = null;
      String translationKey = null;
      if (entry instanceof ObjectSelectionList.Entry<?> selectableEntry) {
        Component narration = selectableEntry.getNarration();
        text = narration.getString();
        translationKey = ScreenStateCapture.translationKeyOf(narration);
      }

      this.widgets.add(
          new WidgetDescriptor(
              id,
              WidgetRole.LIST_ENTRY,
              entry.getClass().getName(),
              text,
              0,
              translationKey,
              null,
              null,
              bounds,
              true,
              visible,
              entry.isFocused(),
              entry.isMouseOver(this.cursorX, this.cursorY),
              this.clipped(bounds),
              WorldListEntryCapture.folderNameOf(entry)));

      if (entry instanceof ContainerEventHandler container) {
        this.visitChildren(container.children(), id, depth + 1);
      }
    }
  }

  private static final class TooltipNarration implements NarrationElementOutput {

    private Component hint;

    @Override
    public void add(NarratedElementType type, Component contents) {
      if (type == NarratedElementType.HINT) {
        this.hint = contents;
      }
    }

    @Override
    public void add(NarratedElementType type, NarrationThunk<?> flattenedContents) {}

    @Override
    public NarrationElementOutput nest() {
      return this;
    }

    @Override
    public NarrationTrigger narrationTrigger() {
      return NarrationTrigger.MOUSE;
    }
  }
}
