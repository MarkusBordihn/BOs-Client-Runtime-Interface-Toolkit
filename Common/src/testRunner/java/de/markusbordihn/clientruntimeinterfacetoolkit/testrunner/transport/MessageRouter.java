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
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.BinaryFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class MessageRouter {

  public static final String TYPE_AUTH_OK = "auth.ok";
  public static final String TYPE_RESPONSE = "response";
  public static final String TYPE_ERROR = "error";
  public static final String TYPE_EVENT = "event";
  public static final int MAXIMUM_BUFFERED_BINARY_FRAMES = 16;

  private final Map<String, PendingRequest> pendingRequests = new ConcurrentHashMap<>();
  private final Map<String, CompletableFuture<BinaryFrame>> binaryFrames =
      new ConcurrentHashMap<>();
  private final Queue<String> binaryFrameArrivals = new ConcurrentLinkedQueue<>();
  private final List<Consumer<RuntimeEvent>> eventListeners = new CopyOnWriteArrayList<>();
  private final CompletableFuture<String> authentication = new CompletableFuture<>();
  private final AtomicLong nextRequestId = new AtomicLong(1);

  public String nextRequestId() {
    return Long.toString(this.nextRequestId.getAndIncrement());
  }

  public CompletableFuture<JsonValue> expect(String requestId, String command) {
    PendingRequest request = new PendingRequest(command, new CompletableFuture<>());
    this.pendingRequests.put(requestId, request);

    return request.result();
  }

  public void forget(String requestId) {
    this.pendingRequests.remove(requestId);
  }

  public CompletableFuture<String> authentication() {
    return this.authentication;
  }

  public void addEventListener(Consumer<RuntimeEvent> listener) {
    this.eventListeners.add(listener);
  }

  public void removeEventListener(Consumer<RuntimeEvent> listener) {
    this.eventListeners.remove(listener);
  }

  public int pendingRequestCount() {
    return this.pendingRequests.size();
  }

  public void accept(String frame) {
    JsonValue message = JsonValue.parse(frame);
    switch (message.optionalString("type").orElse("")) {
      case TYPE_AUTH_OK -> this.authenticate(message);
      case TYPE_RESPONSE -> this.complete(message);
      case TYPE_ERROR -> this.fail(message);
      case TYPE_EVENT -> this.dispatch(RuntimeEvent.parse(message));
      default -> this.skipFrameTypeThisRunnerPredates();
    }
  }

  public void accept(byte[] frame) {
    BinaryFrame binaryFrame;
    try {
      binaryFrame = BinaryFrame.parse(frame);
    } catch (IllegalArgumentException e) {
      this.skipFrameTypeThisRunnerPredates();
      return;
    }

    this.pendingBinaryFrame(binaryFrame.frameId()).complete(binaryFrame);
    this.binaryFrameArrivals.add(binaryFrame.frameId());
    while (this.binaryFrameArrivals.size() > MAXIMUM_BUFFERED_BINARY_FRAMES) {
      this.binaryFrames.remove(this.binaryFrameArrivals.poll());
    }
  }

  public CompletableFuture<BinaryFrame> expectBinaryFrame(String frameId) {
    return this.pendingBinaryFrame(frameId);
  }

  public void forgetBinaryFrame(String frameId) {
    this.binaryFrames.remove(frameId);
    this.binaryFrameArrivals.remove(frameId);
  }

  public void closed(Throwable cause) {
    this.authentication.completeExceptionally(cause);
    this.pendingRequests.values().forEach(request -> request.result().completeExceptionally(cause));
    this.pendingRequests.clear();
    this.binaryFrames.values().forEach(frame -> frame.completeExceptionally(cause));
    this.binaryFrames.clear();
    this.binaryFrameArrivals.clear();
  }

  private CompletableFuture<BinaryFrame> pendingBinaryFrame(String frameId) {
    return this.binaryFrames.computeIfAbsent(frameId, key -> new CompletableFuture<>());
  }

  private void skipFrameTypeThisRunnerPredates() {}

  private void authenticate(JsonValue message) {
    this.authentication.complete(message.optionalString("sessionId").orElse(""));
  }

  private void complete(JsonValue message) {
    PendingRequest request = this.take(message);
    if (request == null) {
      return;
    }

    request.result().complete(message.find("result").orElse(JsonValue.EMPTY));
  }

  private void fail(JsonValue message) {
    PendingRequest request = this.take(message);
    if (request == null) {
      return;
    }

    JsonValue error = message.find("error").orElse(JsonValue.EMPTY);
    request
        .result()
        .completeExceptionally(
            new CommandFailedException(
                message.optionalString("command").orElse(request.command()),
                error.optionalString("code").orElse("unknown"),
                error.optionalString("message").orElse(""),
                error.find("data").orElse(JsonValue.EMPTY)));
  }

  private PendingRequest take(JsonValue message) {
    return message
        .find("id")
        .map(JsonValue::asString)
        .map(this.pendingRequests::remove)
        .orElse(null);
  }

  private void dispatch(RuntimeEvent event) {
    this.eventListeners.forEach(listener -> listener.accept(event));
  }

  private record PendingRequest(String command, CompletableFuture<JsonValue> result) {}
}
