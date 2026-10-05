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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ItemModelStateCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final String DIAMOND = "minecraft:diamond";
  private static final ItemModelResource DIAMOND_SPRITE =
      new ItemModelResource("minecraft:item/diamond", List.of("file/test_pack", "vanilla"));
  private static final ItemModelSnapshot DIAMOND_MODEL =
      new ItemModelSnapshot(
          DIAMOND,
          false,
          List.of(DIAMOND_SPRITE),
          DIAMOND_SPRITE,
          List.of(new ItemModelResource("minecraft:models/item/diamond.json", List.of("vanilla"))));

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final ItemModelStateCommandHandler handler =
      new ItemModelStateCommandHandler(
          this.runtimeStateService,
          this.clientTaskExecutor,
          item -> DIAMOND.equals(item) ? Optional.of(DIAMOND_MODEL) : Optional.empty());

  @BeforeEach
  void enterWorld() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
  }

  private CommandResult awaitResult(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  @Test
  @DisplayName("The handler requires the item model capability")
  void handlerRequiresItemModelCapability() {
    Assertions.assertEquals("state.itemModel.get", ItemModelStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_ITEM_MODEL.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("A registered item reports its sprites with the winning pack first")
  void registeredItemReportsSpritesAndPacks() throws Exception {
    JsonObject result =
        CommandFixtures.resultOf(
            this.awaitResult(CommandFixtures.handled(this.handler, params("item", DIAMOND))));

    Assertions.assertTrue(result.get("available").getAsBoolean());
    JsonObject itemModel = result.getAsJsonObject("itemModel");
    Assertions.assertEquals(DIAMOND, itemModel.get("item").getAsString());
    Assertions.assertFalse(itemModel.get("missingModel").getAsBoolean());
    JsonObject sprite = itemModel.getAsJsonArray("sprites").get(0).getAsJsonObject();
    Assertions.assertEquals("minecraft:item/diamond", sprite.get("location").getAsString());
    JsonArray packs = sprite.getAsJsonArray("packs");
    Assertions.assertEquals("file/test_pack", packs.get(0).getAsString());
    Assertions.assertEquals("vanilla", packs.get(1).getAsString());
    Assertions.assertEquals(
        "minecraft:item/diamond",
        itemModel.getAsJsonObject("particle").get("location").getAsString());
    Assertions.assertEquals(1, itemModel.getAsJsonArray("sources").size());
  }

  @Test
  @DisplayName("An unregistered item is refused after the client read")
  void unregisteredItemIsRefused() throws Exception {
    CommandResult result =
        this.awaitResult(CommandFixtures.handled(this.handler, params("item", "minecraft:nope")));

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(result));
  }

  @Test
  @DisplayName("A missing item parameter is refused")
  void missingItemIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.handler, new JsonObject())));
  }

  @Test
  @DisplayName("Without a loaded world the command is unavailable")
  void withoutWorldTheCommandIsUnavailable() {
    this.runtimeStateService.publish(SnapshotFixtures.atMenu());

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(CommandFixtures.handled(this.handler, params("item", DIAMOND))));
  }

  @Test
  @DisplayName("Without an item model inspector the command is unavailable")
  void missingInspectorIsUnavailable() {
    ItemModelStateCommandHandler unbound =
        new ItemModelStateCommandHandler(this.runtimeStateService, this.clientTaskExecutor, null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(CommandFixtures.handled(unbound, params("item", DIAMOND))));
  }
}
