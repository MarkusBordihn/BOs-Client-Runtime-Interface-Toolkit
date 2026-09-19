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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MessageRouterTest {

  @Test
  @DisplayName("Request ids start at one and never repeat")
  void requestIdsAreUnique() {
    MessageRouter router = new MessageRouter();

    Assertions.assertEquals("1", router.nextRequestId());
    Assertions.assertEquals("2", router.nextRequestId());
    Assertions.assertEquals("3", router.nextRequestId());
  }

  @Test
  @DisplayName("A response completes the request carrying the same id")
  void responseCompletesMatchingRequest() {
    MessageRouter router = new MessageRouter();
    CompletableFuture<JsonValue> first = router.expect("1", "state.get");
    CompletableFuture<JsonValue> second = router.expect("2", "state.gui.get");

    router.accept(
        "{\"type\":\"response\",\"id\":\"2\",\"command\":\"state.gui.get\","
            + "\"result\":{\"sequence\":7}}");

    Assertions.assertFalse(first.isDone());
    Assertions.assertEquals(7L, second.join().integer("sequence"));
    Assertions.assertEquals(1, router.pendingRequestCount());
  }

  @Test
  @DisplayName("A response without a pending request is dropped")
  void responseForUnknownRequestIsDropped() {
    MessageRouter router = new MessageRouter();

    router.accept("{\"type\":\"response\",\"id\":\"9\",\"command\":\"status.get\",\"result\":{}}");

    Assertions.assertEquals(0, router.pendingRequestCount());
  }

  @Test
  @DisplayName("An error fails the request with its code and data")
  void errorFailsRequest() {
    MessageRouter router = new MessageRouter();
    CompletableFuture<JsonValue> result = router.expect("1", "gui.click");

    router.accept(
        "{\"type\":\"error\",\"id\":\"1\",\"command\":\"gui.click\",\"error\":{\"code\":\"notFound\","
            + "\"message\":\"No widget\",\"data\":{\"text\":\"Done\"}}}");

    CompletionException failure = Assertions.assertThrows(CompletionException.class, result::join);
    CommandFailedException cause =
        Assertions.assertInstanceOf(CommandFailedException.class, failure.getCause());
    Assertions.assertEquals("gui.click", cause.command());
    Assertions.assertEquals("notFound", cause.code());
    Assertions.assertEquals("Done", cause.data().string("text"));
    Assertions.assertTrue(cause.getMessage().contains("No widget"));
    Assertions.assertEquals(0, router.pendingRequestCount());
  }

  @Test
  @DisplayName("auth.ok completes the authentication with the session id")
  void authenticationCarriesSessionId() {
    MessageRouter router = new MessageRouter();

    router.accept("{\"type\":\"auth.ok\",\"sessionId\":\"abc\",\"apiVersion\":\"1.0\"}");

    Assertions.assertEquals("abc", router.authentication().join());
  }

  @Test
  @DisplayName("An event reaches every listener with sequence and tick")
  void eventReachesEveryListener() {
    MessageRouter router = new MessageRouter();
    List<RuntimeEvent> received = new ArrayList<>();
    router.addEventListener(received::add);
    router.addEventListener(received::add);

    router.accept(
        "{\"type\":\"event\",\"event\":\"screen.changed\",\"sequence\":4,\"gameTick\":120,"
            + "\"data\":{\"id\":\"minecraft:pause\"}}");

    Assertions.assertEquals(2, received.size());
    RuntimeEvent event = received.get(0);
    Assertions.assertEquals("screen.changed", event.name());
    Assertions.assertEquals(4L, event.sequence());
    Assertions.assertEquals(120L, event.gameTick());
    Assertions.assertEquals("minecraft:pause", event.data().string("id"));
  }

  @Test
  @DisplayName("A frame type this runner predates leaves every request pending")
  void unknownFrameTypeIsIgnored() {
    MessageRouter router = new MessageRouter();
    CompletableFuture<JsonValue> result = router.expect("1", "state.get");

    router.accept("{\"type\":\"progress\",\"id\":\"1\",\"percent\":40}");

    Assertions.assertFalse(result.isDone());
    Assertions.assertEquals(1, router.pendingRequestCount());
  }

  @Test
  @DisplayName("A closed connection fails the authentication and every pending request")
  void closeFailsEveryPendingRequest() {
    MessageRouter router = new MessageRouter();
    CompletableFuture<JsonValue> result = router.expect("1", "state.get");

    router.closed(new ConnectionClosedException("The client is gone."));

    Assertions.assertThrows(CompletionException.class, result::join);
    Assertions.assertThrows(CompletionException.class, () -> router.authentication().join());
    Assertions.assertEquals(0, router.pendingRequestCount());
  }

  @Test
  @DisplayName("A forgotten request is no longer completed")
  void forgottenRequestIsNotCompleted() {
    MessageRouter router = new MessageRouter();
    CompletableFuture<JsonValue> result = router.expect("1", "state.get");

    router.forget("1");
    router.accept("{\"type\":\"response\",\"id\":\"1\",\"command\":\"state.get\",\"result\":{}}");

    Assertions.assertFalse(result.isDone());
  }
}
