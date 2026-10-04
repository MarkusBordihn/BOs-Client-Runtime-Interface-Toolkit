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

package de.markusbordihn.clientruntimeinterfacetoolkit.config;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class ConfigLoader<T> {

  protected static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final String fileName;
  private final String header;

  protected ConfigLoader(String fileName, String header) {
    this.fileName = fileName;
    this.header = header;
  }

  public static Path configDirectory() {
    return Constants.CONFIG_DIR.resolve(Constants.MOD_ID);
  }

  protected static boolean normalizeBoolean(
      Properties properties, WireNamed key, boolean fallback) {
    boolean value = booleanValue(properties, key.wireName(), fallback);
    properties.setProperty(key.wireName(), Boolean.toString(value));
    return value;
  }

  protected static void normalizeInt(
      Properties properties, WireNamed key, int fallback, int minimum, int maximum) {
    String name = key.wireName();
    properties.setProperty(
        name, Integer.toString(intValue(properties, name, fallback, minimum, maximum)));
  }

  protected static String normalizeString(Properties properties, WireNamed key, String fallback) {
    String value = stringValue(properties, key.wireName(), fallback);
    properties.setProperty(key.wireName(), value);
    return value;
  }

  protected static void normalizeStringList(
      Properties properties, WireNamed key, List<String> fallback) {
    String name = key.wireName();
    properties.setProperty(name, String.join(",", stringList(properties, name, fallback)));
  }

  private static boolean booleanValue(Properties properties, String key, boolean fallback) {
    String value = properties.getProperty(key);
    if (value == null) {
      return fallback;
    }

    String normalized = value.trim();
    if ("true".equalsIgnoreCase(normalized)) {
      return true;
    }

    if ("false".equalsIgnoreCase(normalized)) {
      return false;
    }

    log.warn("Ignoring malformed value for {}: {}", key, normalized);
    return fallback;
  }

  private static int intValue(
      Properties properties, String key, int fallback, int minimum, int maximum) {
    String value = properties.getProperty(key);
    if (value == null) {
      return fallback;
    }

    try {
      int parsed = Integer.parseInt(value.trim());
      if (parsed < minimum || parsed > maximum) {
        log.warn("Ignoring out of range value for {}: {}", key, parsed);
        return fallback;
      }

      return parsed;
    } catch (NumberFormatException e) {
      log.warn("Ignoring malformed value for {}: {}", key, value.trim());
      return fallback;
    }
  }

  private static String stringValue(Properties properties, String key, String fallback) {
    String value = properties.getProperty(key);
    if (value == null) {
      return fallback;
    }

    return value.trim();
  }

  private static List<String> stringList(Properties properties, String key, List<String> fallback) {
    String value = properties.getProperty(key);
    if (value == null) {
      return fallback;
    }

    return Arrays.stream(value.split(","))
        .map(String::trim)
        .filter(entry -> !entry.isEmpty())
        .toList();
  }

  public final T load() {
    Path file = configDirectory().resolve(this.fileName);
    T config = this.sanitize(this.read(file));
    this.writeIfChanged(file, config);
    return config;
  }

  public abstract T sanitize(T config);

  protected abstract T defaultConfig();

  protected abstract T fromProperties(Properties properties);

  protected abstract Map<String, String> toProperties(T config);

  private T read(Path file) {
    if (!Files.exists(file)) {
      return this.defaultConfig();
    }

    Properties properties = new Properties();
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      properties.load(reader);
    } catch (IOException e) {
      log.error("Unable to read {}, using defaults: {}", file, e.getMessage());
      return this.defaultConfig();
    }

    return this.fromProperties(properties);
  }

  private void writeIfChanged(Path file, T config) {
    String content = this.render(config);
    try {
      if (Files.exists(file) && content.equals(Files.readString(file, StandardCharsets.UTF_8))) {
        return;
      }

      Files.createDirectories(file.getParent());
      Files.writeString(file, content, StandardCharsets.UTF_8);
      log.info("Wrote configuration to {}.", file);
    } catch (IOException e) {
      log.error("Unable to write configuration to {}: {}", file, e.getMessage());
    }
  }

  private String render(T config) {
    StringBuilder content = new StringBuilder(this.header);
    if (content.charAt(content.length() - 1) != '\n') {
      content.append('\n');
    }

    this.toProperties(config)
        .forEach((key, value) -> content.append(key).append('=').append(value).append('\n'));
    return content.toString();
  }
}
