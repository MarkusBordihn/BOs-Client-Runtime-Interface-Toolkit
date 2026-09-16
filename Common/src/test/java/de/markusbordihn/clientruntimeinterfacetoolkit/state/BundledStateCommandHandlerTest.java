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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateResultKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundledStateCommandHandlerTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final LocalProfileService localProfileService = new LocalProfileService();
  private final CaptureSchedule captureSchedule = new CaptureSchedule();
  private final BundledStateCommandHandler handler =
      new BundledStateCommandHandler(
          this.runtimeStateService,
          this.localProfileService,
          this.captureSchedule,
          new AccessPolicy(registry()));

  private static CapabilityRegistry registry() {
    CapabilityRegistry registry = new CapabilityRegistry();
    ToolkitCapability.ALL.forEach(registry::register);
    return registry;
  }

  private static JsonObject params(String params) {
    return JsonParser.parseString(params).getAsJsonObject();
  }

  @Test
  @DisplayName("The handler requires the bundled state capability")
  void handlerRequiresBundledStateCapability() {
    Assertions.assertEquals("state.get", BundledStateCommandHandler.COMMAND);
    Assertions.assertEquals(ToolkitCapability.STATE_BUNDLE.capability(), this.handler.capability());
    Assertions.assertEquals(SubjectScope.SELF, this.handler.capability().scope());
  }

  @Test
  @DisplayName("A missing, empty or misspelled include is refused")
  void unusableIncludeIsRefused() {
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.failure("{}"));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.failure("{\"include\":[]}"));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.failure("{\"include\":\"world\"}"));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, this.failure("{\"include\":[\"weather\"]}"));
  }

  @Test
  @DisplayName("Every requested section is answered under its own key")
  void everySectionIsAnsweredUnderItsOwnKey() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.localProfileService.update(SnapshotFixtures.profileSource());

    JsonObject result =
        this.result("{\"include\":[\"player\",\"hotbar\",\"target\",\"world\",\"profile\"]}");

    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());
    Assertions.assertTrue(result.getAsJsonArray("unavailable").isEmpty(), result.toString());
    Assertions.assertEquals(
        Set.of("player", "hotbar", "target", "world", "profile"),
        result.getAsJsonObject("state").keySet());
    Assertions.assertEquals(SnapshotFixtures.GAME_TICK, result.get("gameTick").getAsLong());
  }

  @Test
  @DisplayName("The screen section answers the screen, the window and the cursor")
  void screenSectionAnswersWindowAndCursor() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    Assertions.assertEquals(
        Set.of("screen", "window", "cursor"),
        this.result("{\"include\":[\"screen\"]}").getAsJsonObject("state").keySet());
  }

  @Test
  @DisplayName("Every section writes exactly the result keys the contract names")
  void everySectionWritesTheContractedResultKeys() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.localProfileService.update(SnapshotFixtures.profileSource());

    for (StateSection section : StateSection.values()) {
      Assertions.assertEquals(
          section.resultKeys().stream().map(StateResultKey::wireName).collect(Collectors.toSet()),
          this.result("{\"include\":[\"" + section.wireName() + "\"]}")
              .getAsJsonObject("state")
              .keySet(),
          section.wireName());
    }
  }

  @Test
  @DisplayName("A section without a capture is named in unavailable")
  void sectionWithoutCaptureIsNamedInUnavailable() {
    this.runtimeStateService.publish(
        SnapshotFixtures.inWorld()
            .withWorldState(SnapshotFixtures.inventory(), null, SnapshotFixtures.world()));

    JsonObject result = this.result("{\"include\":[\"player\",\"target\"]}");

    Assertions.assertFalse(result.get("available").getAsBoolean(), result.toString());
    Assertions.assertEquals(1, result.getAsJsonArray("unavailable").size());
    Assertions.assertEquals("target", result.getAsJsonArray("unavailable").get(0).getAsString());
    Assertions.assertTrue(result.getAsJsonObject("state").get("target").isJsonNull());
  }

  @Test
  @DisplayName("A section that needs a world is refused at the menu")
  void sectionThatNeedsAWorldIsRefusedAtTheMenu() {
    CommandResult.Failed failed =
        Assertions.assertInstanceOf(
            CommandResult.Failed.class,
            this.handler.handle(
                CommandFixtures.context(ConnectionMode.MENU),
                params("{\"include\":[\"target\"]}")));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, failed.error().code());
  }

  @Test
  @DisplayName("The first bundled inventory read is answered from the next capture")
  void firstInventoryReadIsAnsweredFromTheNextCapture() {
    this.runtimeStateService.publish(
        SnapshotFixtures.inWorld()
            .withWorldState(null, SnapshotFixtures.blockTarget(), SnapshotFixtures.world()));

    CompletableFuture<CommandResult> answer =
        Assertions.assertInstanceOf(
                CommandResult.Deferred.class,
                this.handler.handle(
                    CommandFixtures.context(), params("{\"include\":[\"inventory\"]}")))
            .future();
    Assertions.assertNull(answer.getNow(null));
    Assertions.assertTrue(this.captureSchedule.inventoryDemanded(Set.of(), Set.of()));
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    Assertions.assertTrue(
        CommandFixtures.resultOf(answer.getNow(null)).get("available").getAsBoolean());
  }

  private JsonObject result(String params) {
    return CommandFixtures.resultOf(this.handler.handle(CommandFixtures.context(), params(params)));
  }

  private ApiErrorCode failure(String params) {
    return Assertions.assertInstanceOf(
            CommandResult.Failed.class,
            this.handler.handle(CommandFixtures.context(), params(params)))
        .error()
        .code();
  }
}
