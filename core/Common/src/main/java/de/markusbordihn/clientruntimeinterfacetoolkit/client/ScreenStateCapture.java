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

import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.HudVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PresentationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.VanillaClassNames;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ScreenStateCapture {

  private ScreenStateCapture() {}

  public static ScreenSnapshot captureScreen(Minecraft minecraft) {
    Screen screen = minecraft.screen;
    boolean loadingOverlay = minecraft.getOverlay() != null;
    if (screen == null) {
      return ScreenSnapshot.CLOSED.withLoadingOverlay(loadingOverlay);
    }

    String className = VanillaClassNames.officialNameOf(screen.getClass().getName());
    return new ScreenSnapshot(
        true,
        className,
        classHierarchyOf(screen),
        ScreenSnapshot.identifierFor(className),
        screen.getTitle().getString(),
        translationKeyOf(screen.getTitle()),
        screen.isPauseScreen(),
        screen instanceof AbstractContainerScreen<?>,
        loadingOverlay);
  }

  private static List<String> classHierarchyOf(Screen screen) {
    List<String> classHierarchy = new ArrayList<>();
    for (Class<?> type = screen.getClass(); type != Screen.class; type = type.getSuperclass()) {
      classHierarchy.add(VanillaClassNames.officialNameOf(type.getName()));
    }

    return classHierarchy;
  }

  public static WindowSnapshot captureWindow(Minecraft minecraft) {
    Window window = minecraft.getWindow();
    return new WindowSnapshot(
        window.getWidth(),
        window.getHeight(),
        (int) window.getGuiScale(),
        window.getGuiScaledWidth(),
        window.getGuiScaledHeight(),
        WindowFocus.isFocusedAccordingToOperatingSystem(minecraft),
        window.getWidth() < 1 || window.getHeight() < 1,
        minecraft.mouseHandler.isMouseGrabbed());
  }

  public static CursorSnapshot captureCursor(Minecraft minecraft) {
    Window window = minecraft.getWindow();
    if (window.getScreenWidth() < 1 || window.getScreenHeight() < 1) {
      return CursorSnapshot.ORIGIN;
    }

    MouseHandler mouseHandler = minecraft.mouseHandler;
    return new CursorSnapshot(
        mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
        mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight(),
        CoordinateSpace.GUI);
  }

  public static PresentationSnapshot capturePresentation(Minecraft minecraft) {
    return new PresentationSnapshot(
        HudVisibility.of(minecraft.options.hideGui),
        perspectiveOf(minecraft.options.getCameraType()));
  }

  private static CameraPerspective perspectiveOf(CameraType cameraType) {
    return switch (cameraType) {
      case FIRST_PERSON -> CameraPerspective.FIRST;
      case THIRD_PERSON_BACK -> CameraPerspective.BACK;
      case THIRD_PERSON_FRONT -> CameraPerspective.FRONT;
    };
  }

  static String translationKeyOf(Component title) {
    if (title.getContents() instanceof TranslatableContents translatable) {
      return translatable.getKey();
    }

    return null;
  }
}
