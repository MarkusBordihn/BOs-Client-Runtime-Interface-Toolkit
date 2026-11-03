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

public final class ToolkitProperties {

  public static final String FILE_NAME = "toolkit.properties";
  public static final String KEY_RUNTIME_PROFILE = "runtime_profile";
  public static final String KEY_BIND_ADDRESS = "bind_address";
  public static final String KEY_PORT = "port";
  public static final String KEY_RATE_LIMIT_PER_SECOND = "rate_limit_per_second";
  public static final String KEY_RATE_LIMIT_BURST = "rate_limit_burst";
  public static final String KEY_SCREENSHOT_RATE_LIMIT_PER_SECOND =
      "screenshot_rate_limit_per_second";
  public static final String KEY_WINDOW_WIDTH = "window_width";
  public static final String KEY_WINDOW_HEIGHT = "window_height";
  public static final String KEY_GUI_SCALE = "gui_scale";
  public static final String KEY_RESET_PROFILE_ON_START = "reset_profile_on_start";
  public static final String KEY_COMMAND_ALLOWLIST = "command_allowlist";

  private final Path file;

  public ToolkitProperties(Path toolkitDirectory) {
    this.file = toolkitDirectory.resolve(FILE_NAME);
  }

  public Path file() {
    return this.file;
  }

  public Map<String, String> read() {
    Map<String, String> values = new LinkedHashMap<>();
    for (String line : this.lines()) {
      int separator = line.indexOf('=');
      if (!line.startsWith("#") && separator > 0) {
        values.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
      }
    }

    return values;
  }

  public void merge(Map<String, String> values) {
    if (values.isEmpty()) {
      return;
    }

    Map<String, String> remaining = new LinkedHashMap<>(values);
    List<String> merged = new ArrayList<>();
    for (String line : this.lines()) {
      merged.add(this.replaceValue(line, remaining));
    }
    remaining.forEach((key, value) -> merged.add(key + "=" + value));

    this.write(merged);
  }

  private String replaceValue(String line, Map<String, String> remaining) {
    int separator = line.indexOf('=');
    if (line.startsWith("#") || separator <= 0) {
      return line;
    }

    String key = line.substring(0, separator).trim();
    String value = remaining.remove(key);

    return value == null ? line : key + "=" + value;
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
