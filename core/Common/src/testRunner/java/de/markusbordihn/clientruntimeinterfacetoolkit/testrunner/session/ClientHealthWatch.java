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

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ClientHealthWatch implements AutoCloseable {

  static final Duration CHECK_INTERVAL = Duration.ofSeconds(1);

  private final Supplier<Optional<String>> failure;
  private final Consumer<String> failed;
  private final ScheduledExecutorService scheduler;

  private ClientHealthWatch(Supplier<Optional<String>> failure, Consumer<String> failed) {
    this.failure = failure;
    this.failed = failed;
    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              Thread thread = new Thread(runnable, "client-health-watch");
              thread.setDaemon(true);
              return thread;
            });
  }

  public static ClientHealthWatch start(
      Supplier<Optional<String>> failure, Consumer<String> failed) {
    ClientHealthWatch watch = new ClientHealthWatch(failure, failed);
    watch.scheduler.scheduleWithFixedDelay(
        watch::check, CHECK_INTERVAL.toMillis(), CHECK_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);

    return watch;
  }

  private void check() {
    Optional<String> reason = this.failure.get();
    if (reason.isEmpty()) {
      return;
    }

    this.scheduler.shutdown();
    this.failed.accept(reason.get());
  }

  @Override
  public void close() {
    this.scheduler.shutdownNow();
  }
}
