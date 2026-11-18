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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.command;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import org.junit.jupiter.api.Assertions;
import org.mockito.Mockito;

public final class CommandFixtures {

  private static final int REQUESTS_PER_SECOND = 100;
  private static final int BURST_BUDGET = 200;

  private CommandFixtures() {}

  public static JsonObject result(CommandHandler handler) {
    CommandResult.Ok result =
        Assertions.assertInstanceOf(
            CommandResult.Ok.class, handler.handle(context(), new JsonObject()));
    return result.result().getAsJsonObject();
  }

  public static CommandResult handled(CommandHandler handler, JsonObject params) {
    return handled(handler, context(), params);
  }

  public static CommandResult handled(
      CommandHandler handler, CommandContext context, JsonObject params) {
    return CommandDispatcher.resultOf(handler, context, params);
  }

  public static JsonObject resultOf(CommandResult commandResult) {
    CommandResult.Ok result = Assertions.assertInstanceOf(CommandResult.Ok.class, commandResult);
    return result.result().getAsJsonObject();
  }

  public static CommandResult joined(CommandResult deferredResult) {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, deferredResult)
        .future()
        .join();
  }

  public static JsonObject completed(CommandResult deferredResult) {
    return resultOf(joined(deferredResult));
  }

  public static ApiErrorCode errorCodeOf(CommandResult commandResult) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, commandResult).error().code();
  }

  public static JsonObject params(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }

  public static JsonObject params(String name, String value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  public static JsonObject params(String name, boolean value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  public static JsonObject params(String name, int value) {
    JsonObject params = new JsonObject();
    params.addProperty(name, value);

    return params;
  }

  public static CommandContext context() {
    return context(ConnectionMode.SINGLEPLAYER);
  }

  public static CommandContext context(ConnectionMode connectionMode) {
    return context("s1", connectionMode);
  }

  public static CommandContext context(String sessionId, ConnectionMode connectionMode) {
    Session session =
        new Session(
            sessionId,
            Mockito.mock(Session.Channel.class),
            new RequestRateLimiter(REQUESTS_PER_SECOND, BURST_BUDGET, () -> 0L));
    return new CommandContext(session, connectionMode, "r1");
  }
}
