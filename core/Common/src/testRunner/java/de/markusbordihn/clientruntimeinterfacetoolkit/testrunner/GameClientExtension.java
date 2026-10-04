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
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.opentest4j.TestAbortedException;

public final class GameClientExtension extends GameClient
    implements BeforeAllCallback,
        AfterAllCallback,
        BeforeEachCallback,
        AfterTestExecutionCallback,
        AfterEachCallback,
        ParameterResolver {

  public static final String RESOURCE_KEY = "clientRuntimeInterfaceToolkitClient";
  public static final String TEST_PROGRESS_PROPERTY = "clientruntime.testProgress";
  public static final String SLOW_TEST_SECONDS_PROPERTY = "clientruntime.slowTestSeconds";
  public static final long DEFAULT_SLOW_TEST_SECONDS = 60;

  private static final System.Logger progressLog =
      System.getLogger(GameClientExtension.class.getName() + ".progress");
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(GameClientExtension.class);
  private static final String SHARED_CLIENT_KEY = "sharedClient";
  private static final String TEST_PROGRESS_KEY = "testProgress";
  private static final String TEST_START_NANOS_KEY = "testStartNanos";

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
    return attachIfAvailable(UnaryOperator.identity());
  }

  public static GameClientExtension attachIfAvailable(
      UnaryOperator<GameClientBuilder> configuration) {
    Objects.requireNonNull(configuration, "configuration");

    return new GameClientExtension(
        configuration.apply(GameClient.attach()), true, false, UnaryOperator.identity());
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

  private static boolean isTestProgressEnabled() {
    return !"false".equalsIgnoreCase(System.getProperty(TEST_PROGRESS_PROPERTY, "").trim());
  }

  private static String testName(ExtensionContext context) {
    return context.getRequiredTestClass().getSimpleName() + " > " + context.getDisplayName();
  }

  private static void logTestStarted(ExtensionContext context) {
    if (!isTestProgressEnabled()) {
      return;
    }

    context.getStore(NAMESPACE).put(TEST_START_NANOS_KEY, System.nanoTime());
    progressLog.log(Level.DEBUG, "RUN  " + testName(context));
  }

  private static void logTestFinished(ExtensionContext context, Optional<Throwable> failure) {
    Long startNanos = context.getStore(NAMESPACE).remove(TEST_START_NANOS_KEY, Long.class);
    if (startNanos == null) {
      return;
    }

    Duration elapsed = Duration.ofNanos(System.nanoTime() - startNanos);
    TestProgress progress =
        context
            .getRoot()
            .getStore(NAMESPACE)
            .getOrComputeIfAbsent(TEST_PROGRESS_KEY, key -> new TestProgress(), TestProgress.class);
    TestOutcome outcome = progress.record(failure);
    Level level = outcome.level;
    String slowNotice = "";
    Duration slowTestThreshold =
        Duration.ofSeconds(Long.getLong(SLOW_TEST_SECONDS_PROPERTY, DEFAULT_SLOW_TEST_SECONDS));
    if (outcome != TestOutcome.FAIL && elapsed.compareTo(slowTestThreshold) > 0) {
      level = Level.WARNING;
      slowNotice = ", over " + slowTestThreshold.toSeconds() + " s";
    }

    progressLog.log(
        level,
        String.format(
            Locale.ROOT,
            "%s %s in %.1f s%s (%s)",
            outcome,
            testName(context),
            elapsed.toMillis() / 1000.0,
            slowNotice,
            progress));
  }

  @Override
  public void beforeAll(ExtensionContext context) {
    this.enterTestClass(context.getRequiredTestClass().getSimpleName());
    if (this.shareLaunchedClient) {
      Optional<GameClientBuilder> launch = GameClient.launchFromSystemProperties();
      if (launch.isPresent()) {
        this.openSessionOf(
            sharedClient(context, this.sharedConfiguration.apply(launch.orElseThrow())));
        this.applySessionSetup();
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
    this.applySessionSetup();
  }

  @Override
  public void afterAll(ExtensionContext context) {
    this.close();
  }

  @Override
  public void beforeEach(ExtensionContext context) {
    logTestStarted(context);
    this.beginTest(
        new TestIdentity(
            context.getRequiredTestClass().getSimpleName(),
            context.getRequiredTestMethod().getName(),
            context.getDisplayName()));
    this.runEvidence().begin();
  }

  @Override
  public void afterTestExecution(ExtensionContext context) {
    Optional<Throwable> failure = context.getExecutionException();
    logTestFinished(context, failure);
    Optional<String> evidenceNotice = this.runEvidence().end(failure);
    if (failure.isPresent() && evidenceNotice.isPresent()) {
      failure.get().addSuppressed(new TestEvidenceNotice(evidenceNotice.get()));
    }
  }

  @Override
  public void afterEach(ExtensionContext context) {
    try {
      this.resetBetweenTests();
    } finally {
      this.enterTestClass(context.getRequiredTestClass().getSimpleName());
    }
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

  private enum TestOutcome {
    PASS(Level.INFO),
    SKIP(Level.INFO),
    FAIL(Level.ERROR);

    private final Level level;

    TestOutcome(Level level) {
      this.level = level;
    }
  }

  private static final class TestProgress {

    private final AtomicInteger passed = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private final AtomicInteger skipped = new AtomicInteger();

    private TestOutcome record(Optional<Throwable> failure) {
      if (failure.isEmpty()) {
        this.passed.incrementAndGet();
        return TestOutcome.PASS;
      }

      if (failure.get() instanceof TestAbortedException) {
        this.skipped.incrementAndGet();
        return TestOutcome.SKIP;
      }

      this.failed.incrementAndGet();
      return TestOutcome.FAIL;
    }

    @Override
    public String toString() {
      return this.passed + " passed, " + this.failed + " failed, " + this.skipped + " skipped";
    }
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
            "The shared client failed to start, no test class launches it again: "
                + this.startFailureFirstLine(),
            this.startFailure);
      }

      return this.client;
    }

    private String startFailureFirstLine() {
      String message = this.startFailure.getMessage();
      if (message == null) {
        return this.startFailure.getClass().getSimpleName();
      }

      return message.lines().findFirst().orElse(message);
    }

    @Override
    public void close() {
      if (this.client != null) {
        this.client.close();
      }
    }
  }
}
