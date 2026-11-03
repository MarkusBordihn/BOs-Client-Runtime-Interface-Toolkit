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

package de.markusbordihn.clientruntimeinterfacetoolkit.resources;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackListing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ResourcePackSelectCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final String VANILLA = "vanilla";
  private static final String TEST_PACK = "file/test_pack";
  private static final String OTHER_PACK = "file/other_pack";

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RecordingController controller = new RecordingController();
  private final ResourcePackService resourcePackService =
      this.service(ToolkitConfig.DEFAULT, () -> false);
  private final ResourcePackSelectCommandHandler handler =
      new ResourcePackSelectCommandHandler(this.resourcePackService);

  private static JsonObject packs(String... packIds) {
    JsonArray packArray = new JsonArray();
    for (String packId : packIds) {
      packArray.add(packId);
    }
    JsonObject params = new JsonObject();
    params.add(ResourcePackSelectCommandHandler.PARAM_PACKS, packArray);
    return params;
  }

  private static List<String> selectedOf(JsonObject result) {
    List<String> selected = new ArrayList<>();
    for (JsonElement packId : result.getAsJsonArray(ResourceResponses.SELECTED)) {
      selected.add(packId.getAsString());
    }
    return selected;
  }

  private ResourcePackService service(ToolkitConfig config, BooleanSupplier coopControlGranted) {
    return new ResourcePackService(
        config, this.clientTaskExecutor, this.controller, coopControlGranted);
  }

  private CommandResult awaited(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  private void closeSession(int remainingSessions) {
    this.resourcePackService.sessionClosed(remainingSessions);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
  }

  @Test
  @DisplayName("The command needs the resource packs capability")
  void commandNeedsTheResourcePacksCapability() {
    Assertions.assertEquals(
        ToolkitCapability.RESOURCE_PACKS.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("A selection reaches the controller and the answer lists the new order")
  void selectionReachesTheControllerAndTheAnswer() throws Exception {
    JsonObject result =
        CommandFixtures.resultOf(
            this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, TEST_PACK))));

    Assertions.assertEquals(List.of(List.of(VANILLA, TEST_PACK)), this.controller.selections);
    Assertions.assertEquals(List.of(VANILLA, TEST_PACK), selectedOf(result));
    Assertions.assertEquals(3, result.getAsJsonArray(ResourceResponses.PACKS).size());
  }

  @Test
  @DisplayName("Selecting the loaded packs in their order again skips the reload")
  void unchangedSelectionSkipsTheReload() throws Exception {
    this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, TEST_PACK)));

    JsonObject result =
        CommandFixtures.resultOf(
            this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, TEST_PACK))));
    this.awaited(CommandFixtures.handled(this.handler, packs(TEST_PACK, VANILLA)));

    Assertions.assertEquals(List.of(VANILLA, TEST_PACK), selectedOf(result));
    Assertions.assertEquals(
        List.of(List.of(VANILLA, TEST_PACK), List.of(TEST_PACK, VANILLA)),
        this.controller.selections);
  }

  @Test
  @DisplayName("A missing pack list and a pack named twice are refused")
  void missingListAndDuplicatePackAreRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.handler, new JsonObject())));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.handler, packs(TEST_PACK, TEST_PACK))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            CommandFixtures.handled(
                this.handler, params(ResourcePackSelectCommandHandler.PARAM_PACKS, TEST_PACK))));
    Assertions.assertTrue(this.controller.selections.isEmpty());
  }

  @Test
  @DisplayName("An unknown pack is refused without a reload")
  void unknownPackIsRefusedWithoutReload() throws Exception {
    CommandResult result =
        this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, "file/missing")));

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(result));
    Assertions.assertTrue(this.controller.selections.isEmpty());
  }

  @Test
  @DisplayName("A multiplayer server refuses a change unless control was allowed or granted")
  void multiplayerServerRefusesUnlessAllowed() throws Exception {
    CommandContext multiplayer = CommandFixtures.context(ConnectionMode.MULTIPLAYER);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        errorCodeOf(this.resourcePackService.select(multiplayer, List.of(VANILLA))));
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED, errorCodeOf(this.resourcePackService.reload(multiplayer)));
    Assertions.assertInstanceOf(
        CommandResult.Ok.class,
        this.awaited(this.service(ToolkitConfig.DEFAULT, () -> true).reload(multiplayer)));
    Assertions.assertInstanceOf(
        CommandResult.Ok.class,
        this.awaited(
            this.service(
                    ToolkitConfig.DEFAULT.with(ConfigKey.ALLOW_MULTIPLAYER_CONTROL, true),
                    () -> false)
                .select(multiplayer, List.of(VANILLA))));
  }

  @Test
  @DisplayName("The listing names every pack and the current selection without a reload")
  void listingNamesEveryPackAndTheSelection() throws Exception {
    JsonObject result = CommandFixtures.resultOf(this.awaited(this.resourcePackService.listing()));

    Assertions.assertEquals(3, result.getAsJsonArray(ResourceResponses.PACKS).size());
    Assertions.assertEquals(List.of(VANILLA), selectedOf(result));
    Assertions.assertEquals(0, this.controller.reloads);
    Assertions.assertTrue(this.controller.selections.isEmpty());
  }

  @Test
  @DisplayName("A reload keeps the selection and answers with the listing")
  void reloadKeepsTheSelection() throws Exception {
    JsonObject result =
        CommandFixtures.resultOf(
            this.awaited(this.resourcePackService.reload(CommandFixtures.context())));

    Assertions.assertEquals(1, this.controller.reloads);
    Assertions.assertTrue(this.controller.selections.isEmpty());
    Assertions.assertEquals(List.of(VANILLA), selectedOf(result));
  }

  @Test
  @DisplayName("The last closing session restores the selection before the first change")
  void lastClosingSessionRestoresTheFirstSelection() throws Exception {
    this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, TEST_PACK)));
    this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, OTHER_PACK)));

    this.closeSession(1);

    Assertions.assertEquals(2, this.controller.selections.size());

    this.closeSession(0);

    Assertions.assertEquals(List.of(VANILLA), this.controller.selections.get(2));
    Assertions.assertEquals(List.of(VANILLA), this.controller.selected);

    this.closeSession(0);

    Assertions.assertEquals(3, this.controller.selections.size());
  }

  @Test
  @DisplayName("A selection that already matches the original one needs no restoring reload")
  void matchingSelectionNeedsNoRestoringReload() throws Exception {
    this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA, TEST_PACK)));
    this.awaited(CommandFixtures.handled(this.handler, packs(VANILLA)));

    this.closeSession(0);

    Assertions.assertEquals(2, this.controller.selections.size());
  }

  @Test
  @DisplayName("A client without a controller answers with an unavailable capability")
  void clientWithoutControllerAnswersUnavailable() {
    ResourcePackService withoutController =
        new ResourcePackService(ToolkitConfig.DEFAULT, this.clientTaskExecutor, null, () -> false);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(
            CommandFixtures.handled(
                new ResourcePackSelectCommandHandler(withoutController), packs(VANILLA))));
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, errorCodeOf(withoutController.listing()));
  }

  private static final class RecordingController implements ResourcePackController {

    private static final List<ResourcePackDescriptor> PACKS =
        List.of(
            new ResourcePackDescriptor(
                VANILLA, "Default", ResourcePackSource.BUILT_IN, true, true, true),
            new ResourcePackDescriptor(
                TEST_PACK, "Test Pack", ResourcePackSource.DEFAULT, false, false, true),
            new ResourcePackDescriptor(
                OTHER_PACK, "Other Pack", ResourcePackSource.DEFAULT, false, false, true));

    private final List<List<String>> selections = new ArrayList<>();
    private List<String> selected = List.of(VANILLA);
    private int reloads;

    @Override
    public ResourcePackListing rescanListing() {
      return new ResourcePackListing(PACKS, this.selected);
    }

    @Override
    public CompletableFuture<ResourcePackListing> selectAndReload(List<String> packIdsLowestFirst) {
      this.selections.add(packIdsLowestFirst);
      this.selected = List.copyOf(packIdsLowestFirst);
      return CompletableFuture.completedFuture(this.rescanListing());
    }

    @Override
    public CompletableFuture<ResourcePackListing> reload() {
      this.reloads++;
      return CompletableFuture.completedFuture(this.rescanListing());
    }
  }
}
