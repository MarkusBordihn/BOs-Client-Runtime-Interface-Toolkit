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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Loader;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

// Forge and NeoForge size their early loading window from fml.toml, never from options.txt.
public final class FmlConfiguration {

  public static final String FILE_NAME = "fml.toml";
  public static final String KEY_EARLY_WINDOW_WIDTH = "earlyWindowWidth";
  public static final String KEY_EARLY_WINDOW_HEIGHT = "earlyWindowHeight";
  public static final String KEY_VERSION_CHECK = "versionCheck";
  public static final String KEY_DEPENDENCY_OVERRIDES = "dependencyOverrides";

  private final KeyValueFile file;
  private final Loader loader;

  public FmlConfiguration(Path configDirectory, Loader loader) {
    this.file = new KeyValueFile(configDirectory.resolve(FILE_NAME), " = ");
    this.loader = loader;
  }

  public Path file() {
    return this.file.path();
  }

  public void pinForTestRun() {
    Map<String, String> pinned = new LinkedHashMap<>();
    pinned.put(KEY_VERSION_CHECK, "false");
    this.pin(pinned);
  }

  public void pinForTestRun(int earlyWindowWidth, int earlyWindowHeight) {
    Map<String, String> pinned = new LinkedHashMap<>();
    pinned.put(KEY_EARLY_WINDOW_WIDTH, Integer.toString(earlyWindowWidth));
    pinned.put(KEY_EARLY_WINDOW_HEIGHT, Integer.toString(earlyWindowHeight));
    pinned.put(KEY_VERSION_CHECK, "false");
    this.pin(pinned);
  }

  private void pin(Map<String, String> pinned) {
    // NeoForge 21.1 and 21.11 report an fml.toml without this key as incorrect on every start,
    // because their correction never adds the key back.
    if (this.loader == Loader.NEOFORGE && !this.declaresDependencyOverrides()) {
      pinned.put(KEY_DEPENDENCY_OVERRIDES, "{}");
    }
    this.file.merge(pinned);
  }

  private boolean declaresDependencyOverrides() {
    return this.file.lines().stream()
        .map(line -> line.trim().replaceFirst("^\\[+", ""))
        .anyMatch(declaration -> declaration.startsWith(KEY_DEPENDENCY_OVERRIDES));
  }
}
