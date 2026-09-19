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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ResponseMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeConnectionFrameTest {

  @Test
  @DisplayName("The client reads the request frame the runner sends")
  void requestFrameIsReadByTheClient() {
    MessageRouter router = new MessageRouter();
    String requestId = router.nextRequestId();

    String frame =
        RuntimeConnection.requestFrame(
                requestId, "state.gui.get", Parameters.of().with("maxWidgets", 4L))
            .toJson();

    RequestMessage request =
        Assertions.assertInstanceOf(RequestMessage.class, MessageCodec.parse(frame));
    Assertions.assertEquals(requestId, request.id());
    Assertions.assertEquals("state.gui.get", request.command());
    Assertions.assertEquals(4L, request.params().get("maxWidgets").getAsLong());
  }

  @Test
  @DisplayName("The runner routes the response the client encodes back to its request")
  void encodedResponseReachesThePendingRequest() {
    MessageRouter router = new MessageRouter();
    String requestId = router.nextRequestId();
    CompletableFuture<JsonValue> result = router.expect(requestId, "status.get");

    JsonObject payload = new JsonObject();
    payload.addProperty("apiVersion", "1");

    router.accept(MessageCodec.encode(new ResponseMessage(requestId, "status.get", payload)));

    Assertions.assertEquals("1", result.join().string("apiVersion"));
  }
}
