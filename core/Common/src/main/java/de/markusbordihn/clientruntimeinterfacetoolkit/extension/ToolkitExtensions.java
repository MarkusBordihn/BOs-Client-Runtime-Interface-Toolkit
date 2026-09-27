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

package de.markusbordihn.clientruntimeinterfacetoolkit.extension;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ToolkitExtensions {

  public static final ToolkitExtensions INSTANCE = new ToolkitExtensions();

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_-]{1,63}");

  private final Map<String, ToolkitExtension> extensions = new LinkedHashMap<>();
  private boolean frozen;

  ToolkitExtensions() {}

  public synchronized void register(ToolkitExtension extension) {
    Objects.requireNonNull(extension, "extension");
    String modId = extension.modId();
    if (this.frozen) {
      log.warn("Ignored the extension of {}, the toolkit has already started.", modId);
      return;
    }

    if (modId == null || !MOD_ID.matcher(modId).matches() || Constants.MOD_ID.equals(modId)) {
      log.warn("Ignored an extension with the mod id {}, which is not a valid mod id.", modId);
      return;
    }

    if (this.extensions.putIfAbsent(modId, extension) != null) {
      log.warn("Ignored a second extension of {}.", modId);
      return;
    }

    log.info("Registered the toolkit extension of {}.", modId);
  }

  public synchronized List<ToolkitExtension> freeze() {
    this.frozen = true;
    return List.copyOf(this.extensions.values());
  }
}
