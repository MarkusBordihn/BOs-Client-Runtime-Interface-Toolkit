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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsConnection;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConnectionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.gametest.GameTestHelpers;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ObsConnectionTestHelper {

  // GameTestServer.waitUntilNextTick does not wait on 1.21.11, so only the deadline measures time.
  public static final int TIMEOUT_TICKS = 1_000_000;

  private static final long CONNECT_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);
  private static final String PASSWORD = "gametest-password";
  private static final String REQUEST_TYPE = "GetVersion";
  private static final int REQUEST_TIMEOUT_MILLIS = 5000;

  private ObsConnectionTestHelper() {}

  public static void requestBeforeIdentifyIsAnsweredOnceReady(GameTestHelper helper) {
    answersARequest(helper, FakeObsServer.withoutPassword(), null);
  }

  public static void passwordAnswersTheChallenge(GameTestHelper helper) {
    answersARequest(helper, FakeObsServer.withPassword(PASSWORD), PASSWORD);
  }

  public static void wrongPasswordIsRefused(GameTestHelper helper) {
    isRefused(helper, FakeObsServer.withPassword(PASSWORD), "wrong-" + PASSWORD);
  }

  public static void missingPasswordIsRefused(GameTestHelper helper) {
    isRefused(helper, FakeObsServer.withPassword(PASSWORD), null);
  }

  private static void answersARequest(
      GameTestHelper helper, FakeObsServer server, String password) {
    ObsConnection connection =
        new ObsConnection(server.endpoint(), password, REQUEST_TIMEOUT_MILLIS);
    connection.start();
    CompletableFuture<JsonObject> response = connection.request(REQUEST_TYPE, new JsonObject());

    succeedWhen(
        helper,
        server,
        connection,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "The connection did not identify with the fake OBS",
              ObsConnectionState.READY,
              connection.state());
          GameTestHelpers.assertTrue(
              helper, "The fake OBS did not answer the request yet", response.isDone());
          GameTestHelpers.assertEquals(
              helper,
              "The response belongs to another request",
              REQUEST_TYPE,
              response.join().get("requestType").getAsString());
        });
  }

  private static void isRefused(GameTestHelper helper, FakeObsServer server, String password) {
    ObsConnection connection =
        new ObsConnection(server.endpoint(), password, REQUEST_TIMEOUT_MILLIS);
    connection.start();

    succeedWhen(
        helper,
        server,
        connection,
        () -> {
          GameTestHelpers.assertEquals(
              helper,
              "The connection was not refused",
              ObsConnectionState.REFUSED,
              connection.state());
          GameTestHelpers.assertTrue(
              helper,
              "A refused connection still accepts requests",
              connection.request(REQUEST_TYPE, new JsonObject()).isCompletedExceptionally());
        });
  }

  private static void succeedWhen(
      GameTestHelper helper, FakeObsServer server, ObsConnection connection, Runnable condition) {
    long deadlineNanos = System.nanoTime() + CONNECT_TIMEOUT_NANOS;
    helper.succeedWhen(
        () -> {
          try {
            condition.run();
          } catch (GameTestAssertException e) {
            if (System.nanoTime() - deadlineNanos > 0) {
              throw new IllegalStateException(e.getMessage(), e);
            }
            throw e;
          }
          CompletableFuture.runAsync(
              () -> {
                connection.close();
                server.close();
              });
        });
  }
}
