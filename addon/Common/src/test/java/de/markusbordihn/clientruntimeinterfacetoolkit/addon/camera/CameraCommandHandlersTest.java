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

import com.google.gson.JsonArray;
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
  private static final String KEYFRAMES =
      "[{\"position\":{\"x\":0,\"y\":64,\"z\":0},\"yaw\":0,\"pitch\":0},"
          + "{\"position\":{\"x\":8,\"y\":66,\"z\":0},\"yaw\":90,\"pitch\":10}]";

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

  private CommandResult play(String json) {
    CommandResult result =
        new CameraPlayCommandHandler(this.service, this.executor)
            .handle(contextOf("s1"), paramsOf(json));
    this.executor.drain(ThreadAffinity.CLIENT_TICK);

    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join();
  }

  private void assertPlayRejected(String json, String messagePart) {
    CameraPlayCommandHandler handler = new CameraPlayCommandHandler(this.service, this.executor);

    InvalidParameterException exception =
        Assertions.assertThrows(
            InvalidParameterException.class, () -> handler.handle(contextOf("s1"), paramsOf(json)));

    Assertions.assertTrue(exception.getMessage().contains(messagePart), exception.getMessage());
    Assertions.assertNull(this.view.shot());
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
    CameraDetachCommandHandler handler =
        new CameraDetachCommandHandler(this.service, this.executor);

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
    CameraDetachCommandHandler handler =
        new CameraDetachCommandHandler(this.service, this.executor);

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

  @Test
  @DisplayName("The player stays hidden unless showPlayer is set")
  void thePlayerStaysHiddenByDefault() {
    JsonObject state = resultOf(this.detach(DETACH_PARAMS));

    Assertions.assertFalse(state.get("showPlayer").getAsBoolean());
    Assertions.assertFalse(this.view.shot().showsPlayer());
  }

  @Test
  @DisplayName("Detach with showPlayer reports and keeps the player shown")
  void detachWithShowPlayerShowsThePlayer() {
    JsonObject state =
        resultOf(this.detach("{\"position\":{\"x\":0,\"y\":64,\"z\":0},\"showPlayer\":true}"));

    Assertions.assertTrue(state.get("showPlayer").getAsBoolean());
    Assertions.assertTrue(this.view.shot().showsPlayer());
  }

  @Test
  @DisplayName("Play with showPlayer reports and keeps the player shown")
  void playWithShowPlayerShowsThePlayer() {
    JsonObject state =
        resultOf(
            this.play("{\"keyframes\":" + KEYFRAMES + ",\"durationTicks\":20,\"showPlayer\":true}"));

    Assertions.assertTrue(state.get("showPlayer").getAsBoolean());
    Assertions.assertTrue(this.view.shot().showsPlayer());
  }

  @Test
  @DisplayName("A showPlayer that is not a boolean is rejected")
  void aNonBooleanShowPlayerIsRejected() {
    CameraDetachCommandHandler handler =
        new CameraDetachCommandHandler(this.service, this.executor);

    JsonObject params = paramsOf("{\"position\":{\"x\":0,\"y\":64,\"z\":0},\"showPlayer\":1}");

    Assertions.assertThrows(
        InvalidParameterException.class, () -> handler.handle(contextOf("s1"), params));
    Assertions.assertNull(this.view.shot());
  }

  @Test
  @DisplayName("Play starts a path and reports it running")
  void playStartsAPath() {
    JsonObject state =
        resultOf(
            this.play(
                "{\"keyframes\":"
                    + KEYFRAMES
                    + ",\"durationTicks\":40,\"holdAfterTicks\":10,"
                    + "\"easing\":\"ease_in_out\"}"));

    JsonObject path = state.getAsJsonObject("path");
    Assertions.assertTrue(state.get("detached").getAsBoolean());
    Assertions.assertEquals("path", state.get("mode").getAsString());
    Assertions.assertEquals(1, path.get("pathId").getAsLong());
    Assertions.assertEquals("running", path.get("state").getAsString());
    Assertions.assertEquals(0, path.get("elapsedTicks").getAsLong());
    Assertions.assertEquals(50, path.get("durationTicks").getAsLong());
  }

  @Test
  @DisplayName("Play accepts keyframes without rotation when a look-at point is given")
  void playAcceptsLookAtWithoutRotation() {
    JsonObject state =
        resultOf(
            this.play(
                "{\"keyframes\":[{\"position\":{\"x\":0,\"y\":64,\"z\":0}},"
                    + "{\"position\":{\"x\":8,\"y\":64,\"z\":0}}],"
                    + "\"lookAt\":{\"x\":0,\"y\":64,\"z\":5},\"durationTicks\":20}"));

    Assertions.assertEquals(0.0, state.get("yaw").getAsDouble(), 1.0e-4);
  }

  @Test
  @DisplayName("Play refuses a field of view")
  void playRefusesAFieldOfView() {
    this.assertPlayRejected(
        "{\"keyframes\":" + KEYFRAMES + ",\"durationTicks\":20,\"fov\":70}",
        "fov is not supported");
  }

  @Test
  @DisplayName("Play refuses keyframes without rotation and without a look-at point")
  void playRefusesMissingRotation() {
    this.assertPlayRejected(
        "{\"keyframes\":[{\"position\":{\"x\":0,\"y\":64,\"z\":0}},"
            + "{\"position\":{\"x\":8,\"y\":64,\"z\":0}}],\"durationTicks\":20}",
        "yaw and pitch");
  }

  @Test
  @DisplayName("Play refuses fewer than two keyframes, a non-array and an unknown easing")
  void playRefusesMalformedPaths() {
    this.assertPlayRejected(
        "{\"keyframes\":[{\"position\":{\"x\":0,\"y\":64,\"z\":0},\"yaw\":0,"
            + "\"pitch\":0}],\"durationTicks\":20}",
        "keyframes");
    this.assertPlayRejected(
        "{\"keyframes\":{},\"durationTicks\":20}", "must be an array of keyframes");
    this.assertPlayRejected(
        "{\"keyframes\":" + KEYFRAMES + ",\"durationTicks\":20,\"easing\":\"bounce\"}", "easing");
    this.assertPlayRejected("{\"keyframes\":" + KEYFRAMES + "}", "durationTicks");
  }

  @Test
  @DisplayName("Detach refuses the path mode")
  void detachRefusesThePathMode() {
    CameraDetachCommandHandler handler =
        new CameraDetachCommandHandler(this.service, this.executor);
    JsonObject params = paramsOf("{\"mode\":\"path\",\"position\":{\"x\":0,\"y\":64,\"z\":0}}");

    Assertions.assertThrows(
        InvalidParameterException.class, () -> handler.handle(contextOf("s1"), params));
  }

  @Test
  @DisplayName("A captured keyframe can be played back as it is")
  void aCapturedKeyframeCanBePlayedBack() {
    CommandResult captured =
        new CameraKeyframeCaptureCommandHandler(this.service, this.executor)
            .handle(contextOf("s1"), new JsonObject());
    this.executor.drain(ThreadAffinity.CLIENT_TICK);
    JsonObject keyframe =
        resultOf(
            Assertions.assertInstanceOf(CommandResult.Deferred.class, captured).future().join());
    JsonArray keyframes = new JsonArray();
    keyframes.add(keyframe);
    keyframes.add(keyframe);
    JsonObject params = new JsonObject();
    params.add("keyframes", keyframes);
    params.addProperty("durationTicks", 20);

    JsonObject state = resultOf(this.play(params.toString()));

    Assertions.assertEquals(4.5, keyframe.getAsJsonObject("position").get("x").getAsDouble());
    Assertions.assertEquals(45.0, state.get("yaw").getAsDouble(), 1.0e-4);
    Assertions.assertTrue(this.view.shot() instanceof CameraPathPlayback);
  }

  @Test
  @DisplayName("Capturing a keyframe without a world answers with an unavailable capability")
  void capturingAKeyframeWithoutAWorldIsUnavailable() {
    this.view.failingWith(new IllegalStateException("No world is loaded."));

    CommandResult captured =
        new CameraKeyframeCaptureCommandHandler(this.service, this.executor)
            .handle(contextOf("s1"), new JsonObject());
    this.executor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(
                CommandResult.Failed.class,
                Assertions.assertInstanceOf(CommandResult.Deferred.class, captured).future().join())
            .error()
            .code());
  }

  @Test
  @DisplayName("State reports no path before play, then its progress and completion")
  void stateReportsThePathProgress() {
    CameraStateCommandHandler state = new CameraStateCommandHandler(this.service);
    JsonObject beforePlay = resultOf(state.handle(contextOf("s1"), new JsonObject()));
    this.play("{\"keyframes\":" + KEYFRAMES + ",\"durationTicks\":20}");
    for (int i = 0; i < 5; i++) {
      this.service.clientTick();
    }
    JsonObject running =
        resultOf(state.handle(contextOf("s1"), new JsonObject())).getAsJsonObject("path");
    for (int i = 0; i < 30; i++) {
      this.service.clientTick();
    }
    JsonObject completed =
        resultOf(state.handle(contextOf("s1"), new JsonObject())).getAsJsonObject("path");

    Assertions.assertTrue(beforePlay.get("path").isJsonNull());
    Assertions.assertEquals("running", running.get("state").getAsString());
    Assertions.assertEquals(5, running.get("elapsedTicks").getAsLong());
    Assertions.assertEquals(20, running.get("durationTicks").getAsLong());
    Assertions.assertEquals("completed", completed.get("state").getAsString());
    Assertions.assertEquals(20, completed.get("elapsedTicks").getAsLong());
    Assertions.assertEquals(running.get("pathId"), completed.get("pathId"));
  }

  @Test
  @DisplayName("Releasing a running path leaves it cancelled with a reason in the state")
  void releasingARunningPathLeavesItCancelled() {
    CameraStateCommandHandler state = new CameraStateCommandHandler(this.service);
    this.play("{\"keyframes\":" + KEYFRAMES + ",\"durationTicks\":20}");

    JsonObject released =
        resultOf(
            new CameraReleaseCommandHandler(this.service)
                .handle(contextOf("s1"), new JsonObject()));
    JsonObject after = resultOf(state.handle(contextOf("s1"), new JsonObject()));

    JsonObject path = after.getAsJsonObject("path");
    Assertions.assertTrue(released.get("released").getAsBoolean());
    Assertions.assertFalse(after.get("detached").getAsBoolean());
    Assertions.assertEquals("cancelled", path.get("state").getAsString());
    Assertions.assertFalse(path.get("detail").getAsString().isBlank());
  }
}
