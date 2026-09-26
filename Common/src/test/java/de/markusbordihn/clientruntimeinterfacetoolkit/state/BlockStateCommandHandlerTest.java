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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BlockStateCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final BlockPositionSnapshot LEVER_POSITION = new BlockPositionSnapshot(-4, 64, 7);

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private BlockPositionSnapshot inspectedPosition;

  private static JsonObject leverParams() {
    JsonObject params = new JsonObject();
    params.addProperty("x", LEVER_POSITION.x());
    params.addProperty("y", LEVER_POSITION.y());
    params.addProperty("z", LEVER_POSITION.z());

    return params;
  }

  private static ApiErrorCode errorCodeOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private BlockStateCommandHandler handler(BlockInspector blockInspector) {
    return new BlockStateCommandHandler(
        this.runtimeStateService, this.clientTaskExecutor, blockInspector);
  }

  private BlockStateSnapshot inspect(BlockPositionSnapshot position) {
    this.inspectedPosition = position;
    if (!position.equals(LEVER_POSITION)) {
      return BlockStateSnapshot.unavailable(position, BlockAvailability.OUT_OF_RANGE);
    }

    return new BlockStateSnapshot(
        position, BlockAvailability.LOADED, "minecraft:lever", Map.of("powered", "true"));
  }

  private JsonObject awaitResult(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return CommandFixtures.resultOf(
        deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS));
  }

  @Test
  @DisplayName("The handler requires the block state capability")
  void handlerRequiresBlockCapability() {
    Assertions.assertEquals("state.block.get", BlockStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_BLOCK.capability(), this.handler(this::inspect).capability());
  }

  @Test
  @DisplayName("A loaded block reports its id and properties, read on the client tick")
  void loadedBlockReportsIdAndProperties() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), leverParams()));
    JsonObject block = result.getAsJsonObject("block");

    Assertions.assertEquals(LEVER_POSITION, this.inspectedPosition);
    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertEquals(-4, block.getAsJsonObject("position").get("x").getAsInt());
    Assertions.assertEquals("loaded", block.get("availability").getAsString());
    Assertions.assertEquals("minecraft:lever", block.get("id").getAsString());
    Assertions.assertEquals(
        "true", block.getAsJsonObject("properties").get("powered").getAsString());
  }

  @Test
  @DisplayName("A block out of reach is unavailable without an id or properties")
  void blockOutOfReachIsUnavailable() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = leverParams();
    params.addProperty("x", 400);

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));
    JsonObject block = result.getAsJsonObject("block");

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertEquals("out_of_range", block.get("availability").getAsString());
    Assertions.assertTrue(block.get("id").isJsonNull());
    Assertions.assertTrue(block.get("properties").isJsonNull());
  }

  @Test
  @DisplayName("A fractional or missing coordinate is refused")
  void fractionalOrMissingCoordinateIsRefused() {
    JsonObject fractional = leverParams();
    fractional.addProperty("x", -4.5d);
    JsonObject missing = leverParams();
    missing.remove("z");

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.handler(this::inspect), fractional)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(CommandFixtures.handled(this.handler(this::inspect), missing)));
  }

  @Test
  @DisplayName("Without a block inspector the command is unavailable")
  void withoutInspectorTheCommandIsUnavailable() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(CommandFixtures.handled(this.handler(null), leverParams())));
  }
}
