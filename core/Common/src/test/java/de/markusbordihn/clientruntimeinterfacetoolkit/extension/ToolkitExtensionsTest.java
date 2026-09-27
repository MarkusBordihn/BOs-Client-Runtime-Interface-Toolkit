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
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolkitExtensionsTest {

  private final ToolkitExtensions extensions = new ToolkitExtensions();

  private static ToolkitExtension extension(String modId) {
    return () -> modId;
  }

  @Test
  @DisplayName("Registered extensions are handed out in registration order")
  void registeredExtensionsKeepTheirOrder() {
    ToolkitExtension first = extension("first_mod");
    ToolkitExtension second = extension("second-mod");
    this.extensions.register(first);
    this.extensions.register(second);

    Assertions.assertEquals(List.of(first, second), this.extensions.freeze());
  }

  @Test
  @DisplayName("A registration after the first start is ignored")
  void registrationAfterFreezeIsIgnored() {
    ToolkitExtension early = extension("early_mod");
    this.extensions.register(early);
    this.extensions.freeze();

    this.extensions.register(extension("late_mod"));

    Assertions.assertEquals(List.of(early), this.extensions.freeze());
  }

  @Test
  @DisplayName("A second extension of the same mod is ignored")
  void secondExtensionOfTheSameModIsIgnored() {
    ToolkitExtension first = extension("some_mod");
    this.extensions.register(first);

    this.extensions.register(extension("some_mod"));

    Assertions.assertEquals(List.of(first), this.extensions.freeze());
  }

  @Test
  @DisplayName("An extension with an invalid or the toolkit's own mod id is ignored")
  void invalidModIdIsIgnored() {
    this.extensions.register(extension(null));
    this.extensions.register(extension(""));
    this.extensions.register(extension("Upper_Case"));
    this.extensions.register(extension("mod.with.dots"));
    this.extensions.register(extension(Constants.MOD_ID));

    Assertions.assertEquals(List.of(), this.extensions.freeze());
  }
}
