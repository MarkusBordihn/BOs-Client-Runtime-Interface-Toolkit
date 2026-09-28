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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionDiscovery;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionUnavailableException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

public final class GameClientExtension extends GameClient
    implements BeforeAllCallback,
        AfterAllCallback,
        BeforeEachCallback,
        AfterEachCallback,
        ParameterResolver {

  public static final String RESOURCE_KEY = "clientRuntimeInterfaceToolkitClient";

  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(GameClientExtension.class);
  private static final String SHARED_CLIENT_KEY = "sharedClient";

  private final boolean skipWhenUnavailable;
  private final boolean shareLaunchedClient;
  private final UnaryOperator<GameClientBuilder> sharedConfiguration;

  private GameClientExtension(
      GameClientBuilder builder,
      boolean skipWhenUnavailable,
      boolean shareLaunchedClient,
      UnaryOperator<GameClientBuilder> sharedConfiguration) {
    super(builder);
    this.skipWhenUnavailable = skipWhenUnavailable;
    this.shareLaunchedClient = shareLaunchedClient;
    this.sharedConfiguration = sharedConfiguration;
  }

  public static GameClientExtension of(GameClientBuilder builder) {
    return new GameClientExtension(builder, false, false, UnaryOperator.identity());
  }

  public static GameClientExtension attachIfAvailable() {
    return new GameClientExtension(GameClient.attach(), true, false, UnaryOperator.identity());
  }

  public static GameClientExtension shared() {
    return shared(UnaryOperator.identity());
  }

  public static GameClientExtension shared(UnaryOperator<GameClientBuilder> configuration) {
    Objects.requireNonNull(configuration, "configuration");

    GameClientBuilder attach =
        configuration.apply(GameClient.attach().ignoringLaunchConfiguration());

    return new GameClientExtension(attach.withQuitOnClose(false), true, true, configuration);
  }

  private static GameClient sharedClient(ExtensionContext context, GameClientBuilder launch) {
    return context
        .getRoot()
        .getStore(NAMESPACE)
        .getOrComputeIfAbsent(
            SHARED_CLIENT_KEY, key -> SharedClient.start(launch), SharedClient.class)
        .client();
  }

  @Override
  public void beforeAll(ExtensionContext context) {
    this.enterTestClass(context.getRequiredTestClass().getSimpleName());
    if (this.shareLaunchedClient) {
      Optional<GameClientBuilder> launch = GameClient.launchFromSystemProperties();
      if (launch.isPresent()) {
        this.openSessionOf(
            sharedClient(context, this.sharedConfiguration.apply(launch.orElseThrow())));
        return;
      }
    }

    if (this.skipWhenUnavailable) {
      Assumptions.assumeTrue(
          this.isSessionAvailable(),
          "Start a Minecraft client and point -D"
              + SessionDiscovery.SESSION_FILE_PROPERTY
              + " at its config/client_runtime_interface_toolkit/session.json"
              + (this.shareLaunchedClient
                  ? ", or name a run task with -D" + GameClientBuilder.RUN_TASK_PROPERTY + "."
                  : "."));
    }

    this.open();
  }

  @Override
  public void afterAll(ExtensionContext context) {
    this.close();
  }

  @Override
  public void beforeEach(ExtensionContext context) {
    this.beginTest(
        new TestIdentity(
            context.getRequiredTestClass().getSimpleName(),
            context.getRequiredTestMethod().getName(),
            context.getDisplayName()));
  }

  @Override
  public void afterEach(ExtensionContext context) {
    this.enterTestClass(context.getRequiredTestClass().getSimpleName());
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

  private static final class SharedClient implements ExtensionContext.Store.CloseableResource {

    private final GameClient client;
    private final RuntimeException startFailure;

    private SharedClient(GameClient client, RuntimeException startFailure) {
      this.client = client;
      this.startFailure = startFailure;
    }

    private static SharedClient start(GameClientBuilder launch) {
      try {
        return new SharedClient(launch.start(), null);
      } catch (RuntimeException e) {
        return new SharedClient(null, e);
      }
    }

    private GameClient client() {
      if (this.startFailure != null) {
        throw new SessionUnavailableException(
            "The shared client failed to start, no test class launches it again.",
            this.startFailure);
      }

      return this.client;
    }

    @Override
    public void close() {
      if (this.client != null) {
        this.client.close();
      }
    }
  }
}
