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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import java.util.List;
import java.util.Locale;

public record ScreenSnapshot(
    boolean open,
    String className,
    List<String> classHierarchy,
    String id,
    String title,
    String titleKey,
    boolean pauseScreen,
    boolean containerScreen,
    boolean loadingOverlay) {

  public static final ScreenSnapshot CLOSED =
      new ScreenSnapshot(false, null, List.of(), null, null, null, false, false, false);

  private static final String VANILLA_PACKAGE_PREFIX = "net.minecraft.";
  private static final String VANILLA_NAMESPACE = "minecraft:";
  private static final String SCREEN_SUFFIX = "Screen";

  public ScreenSnapshot {
    classHierarchy = List.copyOf(classHierarchy);
  }

  public static String identifierFor(String className) {
    if (!className.startsWith(VANILLA_PACKAGE_PREFIX)) {
      return className.toLowerCase(Locale.ROOT);
    }

    String simpleName = className.substring(className.lastIndexOf('.') + 1).replace('$', '.');
    if (simpleName.endsWith(SCREEN_SUFFIX) && simpleName.length() > SCREEN_SUFFIX.length()) {
      simpleName = simpleName.substring(0, simpleName.length() - SCREEN_SUFFIX.length());
    }

    return VANILLA_NAMESPACE + toSnakeCase(simpleName);
  }

  private static String toSnakeCase(String camelCase) {
    StringBuilder snakeCase = new StringBuilder(camelCase.length() + 4);
    for (int i = 0; i < camelCase.length(); i++) {
      char character = camelCase.charAt(i);
      if (Character.isUpperCase(character)
          && i > 0
          && snakeCase.charAt(snakeCase.length() - 1) != '_') {
        snakeCase.append('_');
      }
      snakeCase.append(Character.toLowerCase(character));
    }

    return snakeCase.toString();
  }

  public ScreenSnapshot withLoadingOverlay(boolean loadingOverlay) {
    return new ScreenSnapshot(
        this.open,
        this.className,
        this.classHierarchy,
        this.id,
        this.title,
        this.titleKey,
        this.pauseScreen,
        this.containerScreen,
        loadingOverlay);
  }
}
