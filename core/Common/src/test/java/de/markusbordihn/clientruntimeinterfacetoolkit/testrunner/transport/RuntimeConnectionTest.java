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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RuntimeConnectionTest {

  private final MessageRouter router = new MessageRouter();
  private final WebSocket webSocket = Mockito.mock(WebSocket.class);
  private final RuntimeConnection connection =
      new RuntimeConnection(this.router, this.webSocket, "session");

  RuntimeConnectionTest() {
    Mockito.when(this.webSocket.sendText(Mockito.any(), Mockito.anyBoolean()))
        .thenReturn(CompletableFuture.completedFuture(this.webSocket));
  }

  @Test
  @DisplayName("An unanswered request drops the connection and fails the other open requests")
  void unansweredRequestDropsTheConnection() {
    CompletableFuture<JsonValue> otherRequest = this.router.expect("other", "status.get");

    ConnectionClosedException failure =
        Assertions.assertThrows(
            ConnectionClosedException.class,
            () -> this.connection.send("gui.close", Parameters.of(), Duration.ofMillis(10)));

    Assertions.assertInstanceOf(TimeoutException.class, failure.getCause());
    Mockito.verify(this.webSocket).abort();
    Assertions.assertTrue(otherRequest.isCompletedExceptionally());
  }

  @Test
  @DisplayName("An interrupted request keeps the connection open")
  void interruptedRequestKeepsTheConnection() {
    Thread.currentThread().interrupt();

    Assertions.assertThrows(
        ConnectionClosedException.class,
        () -> this.connection.send("gui.close", Parameters.of(), Duration.ofSeconds(5)));

    Assertions.assertTrue(Thread.interrupted());
    Mockito.verify(this.webSocket, Mockito.never()).abort();
  }
}
