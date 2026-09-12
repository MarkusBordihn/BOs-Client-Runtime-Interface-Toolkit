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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.api.ApiVersion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.InboundMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.ResponseMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import io.netty.channel.ChannelHandler;
import net.minecraft.gametest.framework.GameTestHelper;

public final class SmokeTestHelper {

  private static final String WEBSOCKET_HANDLER_CLASS =
      "io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler";
  private static final String REQUEST_ID = "gametest";

  private SmokeTestHelper() {}

  public static void serverLevelAvailable(GameTestHelper helper) {
    GameTestHelpers.assertNotNull(helper, "Server level is not available!", helper.getLevel());
    helper.succeed();
  }

  public static void loaderConstantsResolved(GameTestHelper helper) {
    GameTestHelpers.assertNotEquals(
        helper,
        "The mod version was not resolved!",
        Constants.UNKNOWN_VALUE,
        Constants.MOD_VERSION);
    GameTestHelpers.assertNotEquals(
        helper,
        "The Minecraft version was not resolved!",
        Constants.UNKNOWN_VALUE,
        Constants.MINECRAFT_VERSION);
    GameTestHelpers.assertNotEquals(
        helper,
        "The loader name was not resolved!",
        Constants.UNKNOWN_VALUE,
        Constants.LOADER_NAME);
    helper.succeed();
  }

  public static void webSocketCodecAvailable(GameTestHelper helper) {
    Class<?> handlerClass;
    try {
      handlerClass =
          Class.forName(WEBSOCKET_HANDLER_CLASS, false, SmokeTestHelper.class.getClassLoader());
    } catch (ClassNotFoundException e) {
      helper.fail("The embedded netty-codec-http is not readable from the mod class loader!");
      return;
    }

    GameTestHelpers.assertTrue(
        helper,
        "The embedded netty-codec-http does not link against the Netty core used by the game!",
        ChannelHandler.class.isAssignableFrom(handlerClass));
    helper.succeed();
  }

  public static void messageCodecRoundTrip(GameTestHelper helper) {
    InboundMessage message =
        MessageCodec.parse(
            "{\"id\":\""
                + REQUEST_ID
                + "\",\"type\":\"request\",\"command\":\""
                + StatusCommandHandler.COMMAND
                + "\"}");
    if (!(message instanceof RequestMessage request)) {
      helper.fail("A request envelope was not parsed as a request!");
      return;
    }

    GameTestHelpers.assertEquals(helper, "Request id was lost!", REQUEST_ID, request.id());
    GameTestHelpers.assertEquals(
        helper, "Request command was lost!", StatusCommandHandler.COMMAND, request.command());

    JsonObject result = new JsonObject();
    result.addProperty("apiVersion", ApiVersion.CURRENT);
    JsonObject encoded =
        JsonParser.parseString(
                MessageCodec.encode(new ResponseMessage(request.id(), request.command(), result)))
            .getAsJsonObject();

    GameTestHelpers.assertEquals(
        helper, "Response type is wrong!", "response", encoded.get("type").getAsString());
    GameTestHelpers.assertEquals(
        helper, "Response id is wrong!", REQUEST_ID, encoded.get("id").getAsString());
    GameTestHelpers.assertEquals(
        helper,
        "Response command is wrong!",
        StatusCommandHandler.COMMAND,
        encoded.get("command").getAsString());
    GameTestHelpers.assertEquals(
        helper,
        "Response result was not carried through!",
        ApiVersion.CURRENT,
        encoded.getAsJsonObject("result").get("apiVersion").getAsString());
    helper.succeed();
  }
}
