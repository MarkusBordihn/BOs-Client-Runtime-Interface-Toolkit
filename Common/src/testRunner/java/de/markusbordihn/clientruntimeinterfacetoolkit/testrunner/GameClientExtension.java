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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

public final class GameClientExtension extends GameClient
    implements BeforeAllCallback, AfterAllCallback, ParameterResolver {

  public static final String RESOURCE_KEY = "clientRuntimeInterfaceToolkitClient";

  private final boolean skipWhenUnavailable;

  private GameClientExtension(GameClientBuilder builder, boolean skipWhenUnavailable) {
    super(builder);
    this.skipWhenUnavailable = skipWhenUnavailable;
  }

  public static GameClientExtension of(GameClientBuilder builder) {
    return new GameClientExtension(builder, false);
  }

  public static GameClientExtension attachIfAvailable() {
    return new GameClientExtension(GameClient.attach(), true);
  }

  @Override
  public void beforeAll(ExtensionContext context) {
    if (this.skipWhenUnavailable) {
      Assumptions.assumeTrue(
          this.isSessionAvailable(),
          "Start a Minecraft client and point -D"
              + SessionDiscovery.SESSION_FILE_PROPERTY
              + " at its config/client_runtime_interface_toolkit/session.json.");
    }

    this.open();
  }

  @Override
  public void afterAll(ExtensionContext context) {
    this.close();
  }

  @Override
  public boolean supportsParameter(
      ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.getParameter().getType() == GameClient.class;
  }

  @Override
  public Object resolveParameter(
      ParameterContext parameterContext, ExtensionContext extensionContext) {
    return this;
  }
}
