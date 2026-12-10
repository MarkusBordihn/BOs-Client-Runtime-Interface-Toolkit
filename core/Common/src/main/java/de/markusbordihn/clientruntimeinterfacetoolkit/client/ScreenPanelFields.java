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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;

final class ScreenPanelFields {

  private static final String LEFT = "leftPos";
  private static final String TOP = "topPos";
  private static final String WIDTH = "imageWidth";
  private static final String HEIGHT = "imageHeight";
  private static final List<String> PANEL_FIELD_NAMES = List.of(LEFT, TOP, WIDTH, HEIGHT);
  private static final String MINECRAFT_PACKAGE_PREFIX = "net.minecraft.";
  private static final ScreenPanelFields ABSENT = new ScreenPanelFields(null, null, null, null);
  private static final ClassValue<ScreenPanelFields> FIELDS_BY_SCREEN_TYPE =
      new ClassValue<>() {
        @Override
        protected ScreenPanelFields computeValue(Class<?> screenType) {
          return lookUp(screenType);
        }
      };

  private final Field left;
  private final Field top;
  private final Field width;
  private final Field height;

  private ScreenPanelFields(Field left, Field top, Field width, Field height) {
    this.left = left;
    this.top = top;
    this.width = width;
    this.height = height;
  }

  static WidgetBounds panelOf(Screen screen) {
    return FIELDS_BY_SCREEN_TYPE.get(screen.getClass()).read(screen);
  }

  // Vanilla field names differ between dev and production mappings, so only mod classes count.
  private static ScreenPanelFields lookUp(Class<?> screenType) {
    Map<String, Field> intFields = new HashMap<>();
    for (Class<?> type = screenType;
        type != null && !type.getName().startsWith(MINECRAFT_PACKAGE_PREFIX);
        type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        if (field.getType() == int.class) {
          intFields.putIfAbsent(field.getName(), field);
        }
      }
    }

    if (!intFields.keySet().containsAll(PANEL_FIELD_NAMES)) {
      return ABSENT;
    }

    try {
      for (String name : PANEL_FIELD_NAMES) {
        intFields.get(name).setAccessible(true);
      }
    } catch (RuntimeException e) {
      return ABSENT;
    }

    return new ScreenPanelFields(
        intFields.get(LEFT), intFields.get(TOP), intFields.get(WIDTH), intFields.get(HEIGHT));
  }

  private WidgetBounds read(Screen screen) {
    if (this.left == null) {
      return null;
    }

    try {
      return new WidgetBounds(
          this.left.getInt(screen),
          this.top.getInt(screen),
          this.width.getInt(screen),
          this.height.getInt(screen));
    } catch (IllegalAccessException e) {
      return null;
    }
  }
}
