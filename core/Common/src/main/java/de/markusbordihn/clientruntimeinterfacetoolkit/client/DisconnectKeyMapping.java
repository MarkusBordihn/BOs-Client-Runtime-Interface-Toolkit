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

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class DisconnectKeyMapping {

  public static final KeyMapping.Category CATEGORY =
      new KeyMapping.Category(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "general"));

  public static final KeyMapping KEY_MAPPING =
      new KeyMapping(
          "key." + Constants.MOD_ID + ".disconnect",
          InputConstants.Type.KEYSYM,
          GLFW.GLFW_KEY_PAUSE,
          CATEGORY);

  private static boolean wasPhysicallyDown;

  private DisconnectKeyMapping() {}

  public static boolean consumePhysicalPress() {
    boolean physicallyDown = isPhysicallyDown();
    boolean pressed = physicallyDown && !wasPhysicallyDown;
    wasPhysicallyDown = physicallyDown;
    return pressed;
  }

  public static Optional<Component> boundKeyName() {
    if (KEY_MAPPING.isUnbound()) {
      return Optional.empty();
    }

    return Optional.of(KEY_MAPPING.getTranslatedKeyMessage());
  }

  private static boolean isPhysicallyDown() {
    if (KEY_MAPPING.isUnbound()) {
      return false;
    }

    Window window = Minecraft.getInstance().getWindow();
    InputConstants.Key key = InputConstants.getKey(KEY_MAPPING.saveString());
    if (key.getType() == InputConstants.Type.MOUSE) {
      return GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
    }

    return key.getType() == InputConstants.Type.KEYSYM
        && InputConstants.isKeyDown(window, key.getValue());
  }
}
