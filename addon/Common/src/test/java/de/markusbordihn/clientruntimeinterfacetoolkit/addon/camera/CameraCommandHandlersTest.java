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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraCommandHandlersTest {

  private static final String DETACH_PARAMS =
      "{\"position\":{\"x\":-3.7,\"y\":71.62,\"z\":12.5},\"yaw\":135.5,\"pitch\":-20}";

  private final FakeCameraView view = new FakeCameraView();
  private final CameraService service = new CameraService(this.view);
  private final ClientTaskExecutor executor = new ClientTaskExecutor();

  private static CommandContext contextOf(String sessionId) {
    Session.Channel channel =
        new Session.Channel() {
          @Override
          public void send(String message) {}

          @Override
          public void sendBinary(byte[] frame) {}

          @Override
          public boolean isWritable() {
            return true;
          }

          @Override
          public void close() {}
        };
    Session session = new Session(sessionId, channel, new RequestRateLimiter(20, 40, () -> 0L));

    return new CommandContext(session, ConnectionMode.SINGLEPLAYER, "r1");
  }

  private static JsonObject paramsOf(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }

  private static JsonObject resultOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Ok.class, result).result().getAsJsonObject();
  }

  private CommandResult detach(String json) {
    CommandResult result =
        new CameraDetachCommandHandler(this.service, this.executor)
            .handle(contextOf("s1"), paramsOf(json));
    this.executor.drain(ThreadAffinity.CLIENT_TICK);

    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join();
  }

  @Test
  @DisplayName("Detach places the view with fractional coordinates and reports it")
  void detachPlacesTheView() {
    CommandResult result = this.detach(DETACH_PARAMS);

    JsonObject state = resultOf(result);
    Assertions.assertTrue(state.get("detached").getAsBoolean());
    Assertions.assertEquals("fixed", state.get("mode").getAsString());
    Assertions.assertEquals(-3.7, state.getAsJsonObject("position").get("x").getAsDouble());
    Assertions.assertEquals(-3.7, this.view.placement().eyeX());
    Assertions.assertEquals(-20.0f, this.view.placement().pitchDegrees());
  }

  @Test
  @DisplayName("Yaw and pitch default to zero")
  void yawAndPitchDefaultToZero() {
    this.detach("{\"position\":{\"x\":0,\"y\":64,\"z\":0}}");

    Assertions.assertEquals(0.0f, this.view.placement().yawDegrees());
    Assertions.assertEquals(0.0f, this.view.placement().pitchDegrees());
  }

  @Test
  @DisplayName("A pitch beyond straight up or down is rejected before anything is queued")
  void aPitchOutOfRangeIsRejected() {
    CameraDetachCommandHandler handler = new CameraDetachCommandHandler(this.service, this.executor);

    JsonObject params = paramsOf("{\"position\":{\"x\":0,\"y\":64,\"z\":0},\"pitch\":91}");

    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class, () -> handler.handle(contextOf("s1"), params));

    Assertions.assertTrue(exception.getMessage().contains("between -90 and 90"));
    Assertions.assertNull(this.view.placement());
  }

  @Test
  @DisplayName("A missing position or coordinate is rejected")
  void aMissingPositionIsRejected() {
    CameraDetachCommandHandler handler = new CameraDetachCommandHandler(this.service, this.executor);

    Assertions.assertThrows(
        InvalidParameterException.class, () -> handler.handle(contextOf("s1"), paramsOf("{}")));
    Assertions.assertThrows(
        InvalidParameterException.class,
        () -> handler.handle(contextOf("s1"), paramsOf("{\"position\":{\"x\":0,\"y\":64}}")));
  }

  @Test
  @DisplayName("A position outside the loaded chunks answers with invalid parameters")
  void aPositionOutsideLoadedChunksIsInvalid() {
    this.view.failingWith(new InvalidParameterException("The position is outside the chunks."));

    CommandResult result = this.detach(DETACH_PARAMS);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  @Test
  @DisplayName("Without a world the capability is unavailable")
  void withoutAWorldTheCapabilityIsUnavailable() {
    this.view.failingWith(new IllegalStateException("No world is loaded."));

    CommandResult result = this.detach(DETACH_PARAMS);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  @Test
  @DisplayName("State follows detach and release")
  void stateFollowsDetachAndRelease() {
    CameraStateCommandHandler state = new CameraStateCommandHandler(this.service);
    CameraReleaseCommandHandler release = new CameraReleaseCommandHandler(this.service);
    this.detach(DETACH_PARAMS);

    JsonObject detached = resultOf(state.handle(contextOf("s1"), new JsonObject()));
    JsonObject firstRelease = resultOf(release.handle(contextOf("s1"), new JsonObject()));
    JsonObject secondRelease = resultOf(release.handle(contextOf("s1"), new JsonObject()));
    JsonObject attached = resultOf(state.handle(contextOf("s1"), new JsonObject()));

    Assertions.assertEquals(135.5, detached.get("yaw").getAsDouble());
    Assertions.assertTrue(firstRelease.get("released").getAsBoolean());
    Assertions.assertFalse(secondRelease.get("released").getAsBoolean());
    Assertions.assertFalse(attached.get("detached").getAsBoolean());
    Assertions.assertTrue(attached.get("position").isJsonNull());
  }
}
