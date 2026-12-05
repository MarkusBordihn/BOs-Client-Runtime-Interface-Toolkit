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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EntitiesStateCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final String NPC_UUID = "0a1b2c3d-0000-0000-0000-00000000e0c1";
  private static final EntitySnapshot NEAR_VILLAGER =
      entity("00000000-0000-0000-0000-000000000001", "minecraft:villager", 3.5d);
  private static final EntitySnapshot FAR_VILLAGER =
      entity("00000000-0000-0000-0000-000000000002", "minecraft:villager", 12.0d);
  private static final EntitySnapshot NPC = entity(NPC_UUID, "easy_npc:humanoid", 6.25d);
  private static final EntitySnapshot DISTANT_ZOMBIE =
      entity("00000000-0000-0000-0000-000000000003", "minecraft:zombie", 30.0d);
  private static final List<EntitySnapshot> CANDIDATES =
      List.of(DISTANT_ZOMBIE, FAR_VILLAGER, NPC, NEAR_VILLAGER);

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private EntityQuery inspectedQuery;

  private static List<String> uuidsOf(JsonObject result) {
    JsonArray entities = result.getAsJsonArray("entities");
    return entities.asList().stream()
        .map(entity -> entity.getAsJsonObject().get("uuid").getAsString())
        .toList();
  }

  private EntitiesStateCommandHandler handler(EntityInspector entityInspector) {
    return new EntitiesStateCommandHandler(
        this.runtimeStateService, this.clientTaskExecutor, entityInspector);
  }

  private EntityListSnapshot inspect(EntityQuery query) {
    this.inspectedQuery = query;
    return EntityInspector.nearest(CANDIDATES, query);
  }

  private JsonObject awaitResult(CommandResult result) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return CommandFixtures.resultOf(
        deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS));
  }

  @Test
  @DisplayName("The handler requires the server-granted entities capability")
  void handlerRequiresEntitiesCapability() {
    Assertions.assertEquals("state.entities.get", EntitiesStateCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.STATE_ENTITIES.capability(), this.handler(this::inspect).capability());
  }

  @Test
  @DisplayName("Without parameters the default radius applies and the nearest entity comes first")
  void defaultsListNearestFirstWithinDefaultRadius() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), new JsonObject()));

    Assertions.assertEquals(EntityQuery.DEFAULT_RADIUS, this.inspectedQuery.radius());
    Assertions.assertEquals(EntityQuery.DEFAULT_RESULTS, this.inspectedQuery.maxResults());
    Assertions.assertTrue(result.get("available").getAsBoolean());
    Assertions.assertFalse(result.get("truncated").getAsBoolean());
    Assertions.assertEquals(
        List.of(NEAR_VILLAGER.uuid(), NPC_UUID, FAR_VILLAGER.uuid()), uuidsOf(result));
  }

  @Test
  @DisplayName("A type and a uuid narrow the list to the matching entity")
  void typeAndUuidNarrowTheList() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = new JsonObject();
    params.addProperty("type", "easy_npc:humanoid");
    params.addProperty("uuid", NPC_UUID.toUpperCase());

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));
    JsonObject npc = result.getAsJsonArray("entities").get(0).getAsJsonObject();

    Assertions.assertEquals(List.of(NPC_UUID), uuidsOf(result));
    Assertions.assertEquals("easy_npc:humanoid", npc.get("type").getAsString());
    Assertions.assertTrue(npc.get("customName").isJsonNull());
    Assertions.assertEquals(6.25d, npc.getAsJsonObject("position").get("x").getAsDouble());
    Assertions.assertEquals(6.25d, npc.get("distance").getAsDouble());
  }

  @Test
  @DisplayName("Each entity carries its bounding box, eye height, pose and visibility")
  void entityCarriesBoundsEyeHeightPoseAndVisibility() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = new JsonObject();
    params.addProperty("uuid", NPC_UUID);

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));
    JsonObject npc = result.getAsJsonArray("entities").get(0).getAsJsonObject();
    JsonObject boundingBox = npc.getAsJsonObject("boundingBox");

    Assertions.assertEquals(5.95d, boundingBox.getAsJsonObject("min").get("x").getAsDouble());
    Assertions.assertEquals(65.95d, boundingBox.getAsJsonObject("max").get("y").getAsDouble());
    Assertions.assertEquals(1.62d, npc.get("eyeHeight").getAsDouble());
    Assertions.assertEquals("standing", npc.get("pose").getAsString());
    Assertions.assertFalse(npc.get("invisible").getAsBoolean());
    Assertions.assertFalse(npc.get("customNameVisible").getAsBoolean());
  }

  @Test
  @DisplayName("Each entity carries its head yaw, fire state, vehicle, passengers and targeted")
  void entityCarriesHeadYawFireVehicleAndPassengers() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = new JsonObject();
    params.addProperty("uuid", NPC_UUID);

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));
    JsonObject npc = result.getAsJsonArray("entities").get(0).getAsJsonObject();

    Assertions.assertEquals(45.0d, npc.get("headYaw").getAsDouble());
    Assertions.assertFalse(npc.get("onFire").getAsBoolean());
    Assertions.assertTrue(npc.get("vehicle").isJsonNull());
    Assertions.assertTrue(npc.getAsJsonArray("passengers").isEmpty());
    Assertions.assertFalse(npc.get("targeted").getAsBoolean());
  }

  @Test
  @DisplayName("Each entity carries its health and maximum health")
  void entityCarriesHealth() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = new JsonObject();
    params.addProperty("uuid", NPC_UUID);

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));
    JsonObject npc = result.getAsJsonArray("entities").get(0).getAsJsonObject();

    Assertions.assertEquals(12.5d, npc.get("health").getAsDouble());
    Assertions.assertEquals(20.0d, npc.get("maxHealth").getAsDouble());
  }

  @Test
  @DisplayName("An entity without health reports null health, a targeted entity reports so")
  void entityWithoutHealthReportsNullHealth() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    EntitySnapshot boat =
        SnapshotFixtures.targetedEntityWithoutHealth(
            "00000000-0000-0000-0000-000000000004", "minecraft:boat", 2.0d);

    JsonObject result =
        this.awaitResult(
            CommandFixtures.handled(
                this.handler(query -> EntityInspector.nearest(List.of(boat), query)),
                new JsonObject()));
    JsonObject described = result.getAsJsonArray("entities").get(0).getAsJsonObject();

    Assertions.assertTrue(described.get("health").isJsonNull());
    Assertions.assertTrue(described.get("maxHealth").isJsonNull());
    Assertions.assertTrue(described.get("targeted").getAsBoolean());
  }

  @Test
  @DisplayName("More matches than maxResults are cut to the nearest and reported as truncated")
  void moreMatchesThanMaxResultsAreTruncated() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    JsonObject params = new JsonObject();
    params.addProperty("radius", EntityQuery.MAXIMUM_RADIUS);
    params.addProperty("maxResults", 2);

    JsonObject result =
        this.awaitResult(CommandFixtures.handled(this.handler(this::inspect), params));

    Assertions.assertTrue(result.get("truncated").getAsBoolean());
    Assertions.assertEquals(List.of(NEAR_VILLAGER.uuid(), NPC_UUID), uuidsOf(result));
  }

  @Test
  @DisplayName("A radius or result count beyond the caps and a malformed uuid are refused")
  void valuesBeyondTheCapsAreRefused() {
    JsonObject wideRadius = new JsonObject();
    wideRadius.addProperty("radius", EntityQuery.MAXIMUM_RADIUS + 1);
    JsonObject manyResults = new JsonObject();
    manyResults.addProperty("maxResults", EntityQuery.MAXIMUM_RESULTS + 1);
    JsonObject malformedUuid = new JsonObject();
    malformedUuid.addProperty("uuid", "not-a-uuid");

    for (JsonObject params : List.of(wideRadius, manyResults, malformedUuid)) {
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS,
          errorCodeOf(CommandFixtures.handled(this.handler(this::inspect), params)));
    }
  }

  @Test
  @DisplayName("Without a world the answer is unavailable and empty")
  void withoutWorldTheAnswerIsUnavailable() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject result =
        this.awaitResult(
            CommandFixtures.handled(
                this.handler(query -> EntityListSnapshot.NO_WORLD), new JsonObject()));

    Assertions.assertFalse(result.get("available").getAsBoolean());
    Assertions.assertTrue(result.getAsJsonArray("entities").isEmpty());
  }

  @Test
  @DisplayName("Without an entity inspector the command is unavailable")
  void withoutInspectorTheCommandIsUnavailable() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(CommandFixtures.handled(this.handler(null), new JsonObject())));
  }
}
