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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureScreenshotResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CaptureWindow;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ScreenshotMetadata {

  public static final String KEY_TITLE = "Title";
  public static final String KEY_SOFTWARE = "Software";
  public static final String KEY_CREATION_TIME = "Creation Time";
  public static final String KEY_SUITE = "clientruntime.suite";
  public static final String KEY_TEST_CLASS = "clientruntime.testClass";
  public static final String KEY_TEST = "clientruntime.test";
  public static final String KEY_LABEL = "clientruntime.label";
  public static final String KEY_SCREEN = "clientruntime.screen";
  public static final String KEY_RUNTIME_PROFILE = "clientruntime.runtimeProfile";
  public static final String KEY_MINECRAFT_VERSION = "clientruntime.minecraftVersion";
  public static final String KEY_LOADER = "clientruntime.loader";
  public static final String KEY_MOD_VERSION = "clientruntime.modVersion";
  public static final String KEY_WINDOW = "clientruntime.window";
  public static final String KEY_GAME_TICK = "clientruntime.gameTick";
  public static final String KEY_SEQUENCE = "clientruntime.sequence";

  private static final String SOFTWARE_NAME = "Client Runtime Interface Toolkit";
  private static final String TITLE_SEPARATOR = " - ";

  private ScreenshotMetadata() {}

  public static Map<String, String> of(
      StatusGetResult status,
      CaptureScreenshotResult screenshot,
      Optional<String> suiteName,
      TestIdentity test,
      String label) {
    CaptureWindow window = screenshot.window();
    Map<String, String> metadata = new LinkedHashMap<>();
    put(
        metadata,
        KEY_TITLE,
        Stream.of(suiteName.orElse(""), test.title(), label)
            .filter(part -> !part.isBlank())
            .collect(Collectors.joining(TITLE_SEPARATOR)));
    put(metadata, KEY_SOFTWARE, SOFTWARE_NAME + " " + status.toolkitVersion());
    put(metadata, KEY_CREATION_TIME, screenshot.capturedAt());
    put(metadata, KEY_SUITE, suiteName.orElse(""));
    put(metadata, KEY_TEST_CLASS, test.testClass());
    put(metadata, KEY_TEST, test.testName());
    put(metadata, KEY_LABEL, label);
    put(metadata, KEY_SCREEN, screenshot.screen().id().orElse(""));
    put(metadata, KEY_RUNTIME_PROFILE, status.runtimeProfile());
    put(metadata, KEY_MINECRAFT_VERSION, status.minecraftVersion());
    put(metadata, KEY_LOADER, status.loader());
    put(metadata, KEY_MOD_VERSION, status.toolkitVersion());
    put(
        metadata,
        KEY_WINDOW,
        String.format(
            Locale.ROOT, "%dx%d@%d", window.width(), window.height(), window.guiScale()));
    put(metadata, KEY_GAME_TICK, screenshot.gameTick().map(String::valueOf).orElse(""));
    put(metadata, KEY_SEQUENCE, Long.toString(screenshot.sequence()));

    return metadata;
  }

  private static void put(Map<String, String> metadata, String key, String value) {
    if (!value.isBlank()) {
      metadata.put(key, value);
    }
  }
}
