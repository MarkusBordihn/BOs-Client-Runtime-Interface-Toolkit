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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Forge and NeoForge size their early loading window from fml.toml, never from options.txt.
public final class FmlConfiguration {

  public static final String FILE_NAME = "fml.toml";
  public static final String KEY_EARLY_WINDOW_WIDTH = "earlyWindowWidth";
  public static final String KEY_EARLY_WINDOW_HEIGHT = "earlyWindowHeight";
  public static final String KEY_VERSION_CHECK = "versionCheck";

  private final Path file;

  public FmlConfiguration(Path configDirectory) {
    this.file = configDirectory.resolve(FILE_NAME);
  }

  public Path file() {
    return this.file;
  }

  public void pinForTestRun() {
    Map<String, String> remaining = new LinkedHashMap<>();
    remaining.put(KEY_VERSION_CHECK, "false");
    this.pin(remaining);
  }

  public void pinForTestRun(int earlyWindowWidth, int earlyWindowHeight) {
    Map<String, String> remaining = new LinkedHashMap<>();
    remaining.put(KEY_EARLY_WINDOW_WIDTH, Integer.toString(earlyWindowWidth));
    remaining.put(KEY_EARLY_WINDOW_HEIGHT, Integer.toString(earlyWindowHeight));
    remaining.put(KEY_VERSION_CHECK, "false");
    this.pin(remaining);
  }

  private void pin(Map<String, String> remaining) {
    List<String> pinned = new ArrayList<>();
    for (String line : this.lines()) {
      pinned.add(this.replaceValue(line, remaining));
    }
    remaining.forEach((key, value) -> pinned.add(key + " = " + value));

    this.write(pinned);
  }

  private String replaceValue(String line, Map<String, String> remaining) {
    int separator = line.indexOf('=');
    if (line.trim().startsWith("#") || separator <= 0) {
      return line;
    }

    String key = line.substring(0, separator).trim();
    String value = remaining.remove(key);

    return value == null ? line : key + " = " + value;
  }

  private List<String> lines() {
    if (!Files.isRegularFile(this.file)) {
      return List.of();
    }

    try {
      return Files.readAllLines(this.file, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new SessionUnavailableException("Unable to read " + this.file + ".", e);
    }
  }

  private void write(List<String> lines) {
    try {
      Files.createDirectories(this.file.getParent());
      Files.write(this.file, lines, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new SessionUnavailableException("Unable to write " + this.file + ".", e);
    }
  }
}
