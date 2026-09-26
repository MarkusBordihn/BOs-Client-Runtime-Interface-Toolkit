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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// A released Fabric jar reports intermediary names like net.minecraft.class_442, not official ones.
public final class VanillaClassNames {

  private static final String RESOURCE_PATH =
      "/" + Constants.MOD_ID + "/gui_class_names.properties";
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Map<String, String> OFFICIAL_NAMES = load();

  private VanillaClassNames() {}

  public static String officialNameOf(String className) {
    return officialNameOf(OFFICIAL_NAMES, className);
  }

  public static String officialSimpleNameOf(String className) {
    String officialName = officialNameOf(className);
    int lastSeparator = Math.max(officialName.lastIndexOf('.'), officialName.lastIndexOf('$'));
    return officialName.substring(lastSeparator + 1);
  }

  static String officialNameOf(Map<String, String> officialNames, String className) {
    String officialName = officialNames.get(className);
    if (officialName != null) {
      return officialName;
    }

    int nestedSeparator = className.indexOf('$');
    if (nestedSeparator > 0) {
      String enclosingName = officialNames.get(className.substring(0, nestedSeparator));
      if (enclosingName != null) {
        return enclosingName + className.substring(nestedSeparator);
      }
    }

    return className;
  }

  private static Map<String, String> load() {
    try (InputStream stream = VanillaClassNames.class.getResourceAsStream(RESOURCE_PATH)) {
      if (stream == null) {
        return Map.of();
      }

      Properties properties = new Properties();
      properties.load(stream);
      Map<String, String> officialNames = new HashMap<>(properties.size());
      properties.forEach(
          (intermediaryName, officialName) ->
              officialNames.put(String.valueOf(intermediaryName), String.valueOf(officialName)));
      log.info("Translating {} vanilla GUI class names to official names.", officialNames.size());
      return Map.copyOf(officialNames);
    } catch (IOException e) {
      log.error("Unable to read {}, reporting the names of the running client:", RESOURCE_PATH, e);
      return Map.of();
    }
  }
}
