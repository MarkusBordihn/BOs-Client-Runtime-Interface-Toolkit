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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraShot;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraOffsetSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightBlock;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionHost;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TimelineDispatchTest {

  private static final String OWNER_SESSION = "s1";
  private static final String CAMERA_GET = CameraStateCommandHandler.COMMAND;
  private static final String VALID_TIMELINE =
      "{\"tracks\":[{\"id\":\"a\",\"entries\":[{\"command\":\""
          + CAMERA_GET
          + "\"},{\"waitTicks\":3},{\"command\":\""
          + CAMERA_GET
          + "\"}]}]}";

  private final CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
  private final CommandDispatcher commandDispatcher =
      new CommandDispatcher(new AccessPolicy(this.capabilityRegistry));
  private final ReleaseRefusingCameraView cameraView = new ReleaseRefusingCameraView();
  private final CommandContext context = TimelineServiceTest.contextOf(OWNER_SESSION);

  @TempDir Path configDirectory;

  private ExtensionHost host;

  @BeforeEach
  void installAddon() {
    this.host =
        new ExtensionHost(
            List.of(new ToolkitAddonExtension(this.cameraView)),
            ToolkitConfig.DEFAULT,
            new ClientTaskExecutor(),
            this.configDirectory);
    this.host.connect(this.commandDispatcher, (run, note) -> false);
    this.host.installCommands(this.commandDispatcher, this.capabilityRegistry);
  }

  private CommandResult dispatch(String command, String params) {
    return this.commandDispatcher.dispatch(
        this.context,
        new RequestMessage("r1", command, JsonParser.parseString(params).getAsJsonObject()));
  }

  private CommandResult start(String params) {
    return this.dispatch(TimelineStartCommandHandler.COMMAND, params);
  }

  private JsonObject timeline() {
    CommandResult result = this.dispatch(TimelineStateCommandHandler.COMMAND, "{}");

    return Assertions.assertInstanceOf(CommandResult.Ok.class, result)
        .result()
        .getAsJsonObject()
        .getAsJsonObject(TimelineResponses.FIELD_TIMELINE);
  }

  private void tickTimes(int count) {
    for (int i = 0; i < count; i++) {
      this.host.runClientTickHooks();
    }
  }

  private void writeTimeline(String name, String content) throws IOException {
    Path directory = this.configDirectory.resolve(ToolkitAddonExtension.TIMELINE_DIRECTORY_NAME);
    Files.createDirectories(directory);
    Files.writeString(directory.resolve(name + ".json"), content);
  }

  private void assertInvalid(CommandResult result, String messagePart) {
    CommandResult.Failed failed = Assertions.assertInstanceOf(CommandResult.Failed.class, result);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, failed.error().code());
    Assertions.assertTrue(
        failed.error().message().contains(messagePart), () -> failed.error().message());
  }

  private void assertCompletes(String params) {
    Assertions.assertInstanceOf(CommandResult.Ok.class, this.start(params));
    this.tickTimes(10);

    JsonObject timeline = this.timeline();
    Assertions.assertEquals("completed", timeline.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(
        100, timeline.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
  }

  @Test
  @DisplayName("Broken timelines are refused one by one and a valid one runs afterwards")
  void brokenTimelinesDoNotBlockTheNextOne() throws IOException {
    this.writeTimeline("broken", "{\"tracks\":[");
    this.writeTimeline("deep", "{\"tracks\":" + "[".repeat(10_000) + "]".repeat(10_000) + "}");

    this.assertInvalid(this.start("{}"), "Exactly one of");
    this.assertInvalid(this.start("{\"file\":\"missing\"}"), "missing.json");
    this.assertInvalid(this.start("{\"file\":\"../escape\"}"), "file");
    this.assertInvalid(this.start("{\"file\":\"broken\"}"), "is not valid JSON");
    this.assertInvalid(this.start("{\"file\":\"deep\"}"), "is nested deeper than");
    this.assertInvalid(this.start("{\"tracks\":\"all\"}"), "must be an array of tracks");
    this.assertInvalid(
        this.start(
            "{\"tracks\":[{\"id\":\"a\",\"entries\":[{\"command\":\""
                + TimelineStartCommandHandler.COMMAND
                + "\"}]}]}"),
        TimelineStartCommandHandler.COMMAND);
    Assertions.assertTrue(
        Assertions.assertInstanceOf(
                CommandResult.Ok.class, this.dispatch(TimelineStateCommandHandler.COMMAND, "{}"))
            .result()
            .getAsJsonObject()
            .get(TimelineResponses.FIELD_TIMELINE)
            .isJsonNull());

    this.assertCompletes(VALID_TIMELINE);
  }

  @Test
  @DisplayName("A failing entry ends only its timeline and reports the refusal")
  void failingEntryEndsOnlyItsTimeline() {
    this.start(
        "{\"tracks\":[{\"id\":\"a\",\"entries\":[{\"command\":\""
            + CameraPlayCommandHandler.COMMAND
            + "\",\"params\":{}},{\"waitTicks\":5}]}]}");
    this.tickTimes(2);

    JsonObject failed = this.timeline();
    JsonObject failure = failed.getAsJsonObject(TimelineResponses.FIELD_FAILURE);

    Assertions.assertEquals("failed", failed.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(
        CameraPlayCommandHandler.COMMAND,
        failure.get(TimelineResponses.FIELD_COMMAND).getAsString());
    Assertions.assertEquals(
        "INVALID_PARAMS", failure.get(TimelineResponses.FIELD_CODE).getAsString());
    this.assertCompletes(VALID_TIMELINE);
  }

  @Test
  @DisplayName("Pause, resume, progress and cancel work through the dispatcher")
  void controlsWorkThroughTheDispatcher() {
    this.start(
        "{\"tracks\":[{\"id\":\"a\",\"entries\":["
            + "{\"command\":\""
            + CAMERA_GET
            + "\"},{\"waitTicks\":4},{\"waitTicks\":4},{\"command\":\""
            + CAMERA_GET
            + "\"}]}]}");
    this.tickTimes(2);

    this.dispatch(TimelinePauseCommandHandler.COMMAND, "{}");
    this.tickTimes(20);
    JsonObject paused = this.timeline();
    this.dispatch(TimelineResumeCommandHandler.COMMAND, "{}");
    this.tickTimes(4);
    JsonObject resumed = this.timeline();
    CommandResult cancelled = this.dispatch(TimelineCancelCommandHandler.COMMAND, "{}");

    Assertions.assertEquals("paused", paused.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(25, paused.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
    Assertions.assertEquals(2, paused.get(TimelineResponses.FIELD_ELAPSED_TICKS).getAsInt());
    Assertions.assertEquals("running", resumed.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(50, resumed.get(TimelineResponses.FIELD_PROGRESS_PERCENT).getAsInt());
    Assertions.assertEquals(
        "cancelled",
        TimelineCommandHandlersTest.stateOf(
            Assertions.assertInstanceOf(CommandResult.Ok.class, cancelled)
                .result()
                .getAsJsonObject()));
  }

  @Test
  @DisplayName("A timeline file from the config folder runs under its file name")
  void timelineFileRuns() throws IOException {
    this.writeTimeline("demo", VALID_TIMELINE);

    this.assertCompletes("{\"file\":\"demo\"}");

    Assertions.assertEquals(
        "demo", this.timeline().get(TimelineResponses.FIELD_NAME).getAsString());
  }

  @Test
  @DisplayName("A camera that fails to release does not keep the timeline from stopping")
  void cameraFailureDoesNotKeepTheTimelineRunning() {
    this.cameraView.refuseRelease = true;
    this.start("{\"tracks\":[{\"id\":\"a\",\"entries\":[{\"waitTicks\":100}]}]}");
    this.tickTimes(2);

    this.host.toolkitStopping();
    JsonObject stopped = this.timeline();

    Assertions.assertEquals("cancelled", stopped.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(
        TimelineService.TOOLKIT_STOPPING,
        stopped.get(TimelineResponses.FIELD_DETAIL).getAsString());
    this.assertCompletes(VALID_TIMELINE);
  }

  @Test
  @DisplayName("Closing the owning session cancels the timeline, another session does not")
  void sessionCloseCancelsOnlyItsTimeline() {
    this.start("{\"tracks\":[{\"id\":\"a\",\"entries\":[{\"waitTicks\":100}]}]}");

    this.host.sessionClosed("other");
    String afterOtherSession =
        this.timeline().get(TimelineResponses.FIELD_STATE).getAsString();
    this.host.sessionClosed(OWNER_SESSION);
    JsonObject afterOwnerSession = this.timeline();

    Assertions.assertEquals("running", afterOtherSession);
    Assertions.assertEquals(
        "cancelled", afterOwnerSession.get(TimelineResponses.FIELD_STATE).getAsString());
    Assertions.assertEquals(
        TimelineService.SESSION_CLOSED,
        afterOwnerSession.get(TimelineResponses.FIELD_DETAIL).getAsString());
  }

  private static final class ReleaseRefusingCameraView implements CameraView {

    private boolean refuseRelease;

    @Override
    public void showOnClientThread(CameraShot shot, List<PositionSnapshot> requiredPositions) {}

    @Override
    public void release() {
      if (this.refuseRelease) {
        throw new IllegalStateException("Release refused by the test.");
      }
    }

    @Override
    public CameraShot shot() {
      return null;
    }

    @Override
    public boolean isWorldTicking() {
      return true;
    }

    @Override
    public CameraKeyframe captureOnClientThread() {
      return null;
    }

    @Override
    public List<CameraSightBlock> blocksBetweenOnClientThread(
        PositionSnapshot eye, PositionSnapshot target) {
      return List.of();
    }

    @Override
    public Optional<PositionSnapshot> locate(CameraEntityTarget target, float partialTick) {
      return Optional.empty();
    }

    @Override
    public Optional<Float> yawDegrees(CameraEntityTarget target, CameraOffsetSpace space) {
      return Optional.empty();
    }

    @Override
    public PositionSnapshot unblockedEye(PositionSnapshot anchor, PositionSnapshot eye) {
      return eye;
    }

    @Override
    public CompletableFuture<UUID> findEntityTagged(String tag) {
      return CompletableFuture.failedFuture(new IllegalArgumentException("No tags in this test."));
    }

    @Override
    public void renderFrameStarting(float partialTick) {}
  }
}
