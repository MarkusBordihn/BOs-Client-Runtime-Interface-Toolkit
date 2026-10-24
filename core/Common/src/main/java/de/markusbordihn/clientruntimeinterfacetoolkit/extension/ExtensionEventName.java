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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ExtensionEventName {

  public static final int MAX_LENGTH = 64;

  private static final Pattern LOCAL_NAME = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)*");
  private static final Pattern FULL_NAME =
      Pattern.compile("[a-z][a-z0-9_]{0,31}(\\.[a-z][a-z0-9_]*)+");
  private static final Set<String> CORE_NAMESPACES =
      Stream.concat(Arrays.stream(EventFamily.values()), Arrays.stream(EventName.values()))
          .map(WireNamed::wireName)
          .map(ExtensionEventName::namespaceOf)
          .collect(Collectors.toUnmodifiableSet());

  private ExtensionEventName() {}

  private static String namespaceOf(String name) {
    int separator = name.indexOf('.');
    return separator < 0 ? name : name.substring(0, separator);
  }

  public static boolean isLocalName(String localName) {
    return localName != null && LOCAL_NAME.matcher(localName).matches();
  }

  public static boolean isCoreNamespace(String prefix) {
    return CORE_NAMESPACES.contains(prefix);
  }

  public static boolean isWellFormed(String name) {
    return name != null
        && name.length() <= MAX_LENGTH
        && FULL_NAME.matcher(name).matches()
        && !isCoreNamespace(namespaceOf(name));
  }
}
