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

import net.minecraft.client.Minecraft;

// Minecraft.handleKeybinds aborts mining unless grabbed; MouseHandler.turnPlayer must not see it.
public final class HeldAttackMouseGrab {

  private static MouseGrabFlagWriter flagWriter;
  private static boolean grabbedForTick;

  private HeldAttackMouseGrab() {}

  public static void install(MouseGrabFlagWriter writer) {
    flagWriter = writer;
  }

  public static void beginTick(boolean toolkitAttached) {
    Minecraft minecraft = Minecraft.getInstance();
    if (toolkitAttached
        && flagWriter != null
        && minecraft.gui.screen() == null
        && minecraft.options.keyAttack.isDown()
        && !minecraft.mouseHandler.isMouseGrabbed()) {
      flagWriter.write(minecraft.mouseHandler, true);
      grabbedForTick = true;
    }
  }

  public static void endTick() {
    clearFlag();
  }

  // Minecraft.setScreen calls MouseHandler.releaseMouse, which moves the OS cursor if still
  // grabbed.
  public static void beforeScreenOpens() {
    clearFlag();
  }

  private static void clearFlag() {
    if (grabbedForTick) {
      grabbedForTick = false;
      flagWriter.write(Minecraft.getInstance().mouseHandler, false);
    }
  }
}
