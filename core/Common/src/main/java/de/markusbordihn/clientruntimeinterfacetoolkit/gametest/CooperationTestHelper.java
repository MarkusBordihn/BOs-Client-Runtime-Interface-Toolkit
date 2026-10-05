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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocolException;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.MinecraftCoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CooperationTestHelper {

  private static final String CONTROL = ToolkitCapability.COOP_CONTROL.capability().id();
  private static final String SETUP = ToolkitCapability.WORLD_SETUP.capability().id();
  private static final String PLAYER_STATE =
      ToolkitCapability.STATE_SERVER_PLAYER.capability().id();
  private static final String BLOCK_STATE = ToolkitCapability.STATE_BLOCK.capability().id();
  private static final String ENTITIES_STATE = ToolkitCapability.STATE_ENTITIES.capability().id();
  private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000c00b");
  private static final UUID UNLISTED = UUID.fromString("00000000-0000-0000-0000-00000000dead");
  private static final String PLAYER_NAME = "Tester";
  private static final String BEDROCK_ITEM_ID = "minecraft:bedrock";
  private static final String COMMAND_BLOCK_ITEM_ID = "minecraft:command_block";
  private static final String STONE_ITEM_ID = "minecraft:stone";
  private static final String UNKNOWN_ITEM_ID = "minecraft:no_such_item";
  private static final String MALFORMED_ITEM_ID = "Not An Item";
  private static final String DAMAGED_FISHING_ROD_ITEM_ID = "minecraft:fishing_rod{Damage:3}";
  private static final String TRAILING_TEXT_ITEM_ID = "minecraft:stone and more";
  private static final String PIG_ENTITY_ID = "minecraft:pig";
  private static final String PLAYER_ENTITY_ID = "minecraft:player";
  private static final String UNKNOWN_ENTITY_ID = "minecraft:no_such_entity";
  private static final String GAMETEST_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "gametest.3x3x3";
  private static final String UNKNOWN_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "no_such_template";
  private static final String SAVED_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "guest_save";
  private static final BlockPos FIXTURE_POSITION = new BlockPos(1, 2, 1);
  private static final long NETHER_TIME_OFFSET = 6000L;
  private static final Vec3 TELEPORT_OFFSET = new Vec3(2.5d, 0.0d, -1.5d);

  private CooperationTestHelper() {}

  public static void listedPlayerIsGrantedOnThisServer(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));

    hello(coordinator, PLAYER);

    GameTestHelpers.assertEquals(
        helper,
        "The server granted the wrong capabilities!",
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL, SETUP),
        grantOf(helper, sent).capabilities());
    GameTestHelpers.assertTrue(
        helper, "The server kept no grant for the player!", coordinator.hasGrant(PLAYER));

    helper.succeed();
  }

  public static void worldSetupOffOmitsTheSetupCapability(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();

    hello(coordinator(helper, sent, config(false)), PLAYER);

    GameTestHelpers.assertEquals(
        helper,
        "The server granted world setup although it is switched off!",
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL),
        grantOf(helper, sent).capabilities());

    helper.succeed();
  }

  public static void unlistedPlayerIsGrantedNothing(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));

    hello(coordinator, UNLISTED);

    GameTestHelpers.assertEquals(
        helper, "The server granted an unlisted player!", CoopGrant.NOTHING, grantOf(helper, sent));
    GameTestHelpers.assertFalse(
        helper, "The server kept a grant for an unlisted player!", coordinator.hasGrant(UNLISTED));

    helper.succeed();
  }

  public static void revokedGrantDeniesTheNextRequest(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(true));
    hello(coordinator, PLAYER);
    String grantId = grantOf(helper, sent).grantId();

    coordinator.revoke(PLAYER, "The operator withdrew it.");
    request(coordinator, PLAYER, grantId, CoopPlayerStateRequest.INSTANCE);

    assertRefused(helper, sent, ApiErrorCode.UNAUTHORIZED);
    helper.succeed();
  }

  public static void worldSetupOffRefusesASetupRequest(GameTestHelper helper) {
    List<CoopMessage> sent = new ArrayList<>();
    CoopServerCoordinator coordinator = coordinator(helper, sent, config(false));
    hello(coordinator, PLAYER);
    String grantId = grantOf(helper, sent).grantId();
    long dayTime = helper.getLevel().getDayTime();

    request(coordinator, PLAYER, grantId, new CoopTimeRequest(1234L));

    assertRefused(helper, sent, ApiErrorCode.POLICY_DENIED);
    GameTestHelpers.assertEquals(
        helper,
        "A refused request still changed the world!",
        dayTime,
        helper.getLevel().getDayTime());

    helper.succeed();
  }

  public static void requestOfAPlayerOffThisServerIsRefused(GameTestHelper helper) {
    CoopResponse response =
        new MinecraftCoopServerBridge(helper.getLevel().getServer())
            .apply(PLAYER, CoopPlayerStateRequest.INSTANCE);

    assertRefusal(helper, response, ApiErrorCode.CAPABILITY_UNAVAILABLE);
    helper.succeed();
  }

  public static void teleportBeyondTheWorldBorderIsRefused(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          Vec3 start = guest.position();
          double beyondBorder = helper.getLevel().getWorldBorder().getMaxX() + 1.0d;

          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(), new CoopTeleportRequest(beyondBorder, start.y, start.z)),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertEquals(
              helper, "A refused teleport still moved the player!", start, guest.position());
        });

    helper.succeed();
  }

  public static void teleportInsideTheWorldBorderMovesThePlayer(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          Vec3 target = guest.position().add(TELEPORT_OFFSET);

          assertResponse(
              helper,
              bridge.apply(guest.getUUID(), new CoopTeleportRequest(target.x, target.y, target.z)),
              CoopAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "The teleport left the player elsewhere!", target, guest.position());
        });

    helper.succeed();
  }

  public static void playerStateReportsWhatTheServerKnows(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          ServerPlayerSnapshot snapshot =
              assertResponse(
                  helper,
                  bridge.apply(guest.getUUID(), CoopPlayerStateRequest.INSTANCE),
                  ServerPlayerSnapshot.class);
          GameTestHelpers.assertEquals(
              helper,
              "The player state names the wrong dimension!",
              helper.getLevel().dimension().location().toString(),
              snapshot.dimension());
          GameTestHelpers.assertEquals(
              helper,
              "The player state reports the wrong position!",
              guest.position(),
              new Vec3(snapshot.x(), snapshot.y(), snapshot.z()));
          GameTestHelpers.assertEquals(
              helper,
              "The player state reports the wrong game tick!",
              helper.getLevel().getGameTime(),
              snapshot.gameTick());
        });

    helper.succeed();
  }

  public static void unknownItemIsRefused(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(UNKNOWN_ITEM_ID, 1)),
              ApiErrorCode.INVALID_PARAMS);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(MALFORMED_ITEM_ID, 1)),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertTrue(
              helper, "A refused item still filled the inventory!", guest.getInventory().isEmpty());
        });

    helper.succeed();
  }

  public static void timeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    ServerLevel overworld = server.overworld();
    long dayTime = overworld.getDayTime();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            guest.teleportTo(
                server.getLevel(Level.NETHER), guest.getX(), 64.0d, guest.getZ(), 0, 0);

            assertResponse(
                helper,
                bridge.apply(guest.getUUID(), new CoopTimeRequest(dayTime + NETHER_TIME_OFFSET)),
                CoopAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper,
                "A time request from the Nether left the overworld time unchanged!",
                dayTime + NETHER_TIME_OFFSET,
                overworld.getDayTime());
          });
    } finally {
      overworld.setDayTime(dayTime);
    }

    helper.succeed();
  }

  public static void operatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(BEDROCK_ITEM_ID, 1)),
              ApiErrorCode.POLICY_DENIED);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(COMMAND_BLOCK_ITEM_ID, 1)),
              ApiErrorCode.POLICY_DENIED);
          assertResponse(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(STONE_ITEM_ID, 1)),
              CoopAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper,
              "A guest received an operator item!",
              0,
              guest.getInventory().countItem(Items.BEDROCK)
                  + guest.getInventory().countItem(Items.COMMAND_BLOCK));
          GameTestHelpers.assertEquals(
              helper,
              "A guest did not receive the ordinary item!",
              1,
              guest.getInventory().countItem(Items.STONE));
        });

    helper.succeed();
  }

  public static void itemNbtIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(DAMAGED_FISHING_ROD_ITEM_ID, 1)),
              ApiErrorCode.POLICY_DENIED);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopGiveRequest(TRAILING_TEXT_ITEM_ID, 1)),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertTrue(
              helper, "A refused item still filled the inventory!", guest.getInventory().isEmpty());
        });

    helper.succeed();
  }

  public static void giveIntoASlotReplacesItsStack(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          guest.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.DIRT));

          assertResponse(
              helper,
              bridge.apply(
                  guest.getUUID(), new CoopGiveRequest(STONE_ITEM_ID, 2, Inventory.SLOT_OFFHAND)),
              CoopAcknowledgement.class);
          ItemStack replaced = guest.getInventory().getItem(Inventory.SLOT_OFFHAND);
          GameTestHelpers.assertTrue(
              helper,
              "The slot still holds the stack it had before!",
              replaced.is(Items.STONE) && replaced.getCount() == 2);
          GameTestHelpers.assertEquals(
              helper,
              "The replaced stack landed elsewhere in the inventory!",
              0,
              guest.getInventory().countItem(Items.DIRT));
        });

    helper.succeed();
  }

  public static void inventoryClearEmptiesEverySlot(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          guest.getInventory().add(new ItemStack(Items.STONE, 5));
          guest.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.DIRT));
          guest.getInventory().armor.set(0, new ItemStack(Items.IRON_BOOTS));

          assertResponse(
              helper,
              bridge.apply(guest.getUUID(), CoopInventoryClearRequest.INSTANCE),
              CoopAcknowledgement.class);
          GameTestHelpers.assertTrue(
              helper, "A cleared inventory still holds items!", guest.getInventory().isEmpty());
        });

    helper.succeed();
  }

  public static void onlySpawnedFixturesCanBeRemoved(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          Entity bystander = helper.spawn(EntityType.PIG, FIXTURE_POSITION);
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          CoopSpawnRequest spawnPig =
              new CoopSpawnRequest(PIG_ENTITY_ID, position.x, position.y, position.z, true);

          CoopEntityAcknowledgement spawned =
              assertResponse(
                  helper, bridge.apply(guest.getUUID(), spawnPig), CoopEntityAcknowledgement.class);
          Entity fixture = helper.getLevel().getEntity(spawned.entity());
          GameTestHelpers.assertTrue(
              helper,
              "The spawned entity carries no fixture tag!",
              fixture != null && fixture.getTags().contains(CoopSpawnRequest.FIXTURE_TAG));

          guest.addTag(CoopSpawnRequest.FIXTURE_TAG);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopRemoveRequest(bystander.getUUID())),
              ApiErrorCode.POLICY_DENIED);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopRemoveRequest(guest.getUUID())),
              ApiErrorCode.POLICY_DENIED);
          GameTestHelpers.assertFalse(
              helper, "A refused removal still removed the entity!", bystander.isRemoved());

          for (int attempt = 0; attempt < 2; attempt++) {
            assertResponse(
                helper,
                bridge.apply(guest.getUUID(), new CoopRemoveRequest(fixture.getUUID())),
                CoopAcknowledgement.class);
          }
          GameTestHelpers.assertTrue(
              helper, "The fixture is still in the world!", fixture.isRemoved());
        });

    helper.succeed();
  }

  public static void playersAndUnknownEntityTypesAreNotSpawned(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));

          for (String entityType :
              List.of(PLAYER_ENTITY_ID, UNKNOWN_ENTITY_ID, MALFORMED_ITEM_ID)) {
            assertRefusal(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopSpawnRequest(entityType, position.x, position.y, position.z, false)),
                ApiErrorCode.INVALID_PARAMS);
          }
        });

    helper.succeed();
  }

  public static void structureIsPlacedByIdAndUnknownOnesAreRefused(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          BlockPos origin = helper.absolutePos(BlockPos.ZERO);
          BlockPositionSnapshot position =
              new BlockPositionSnapshot(origin.getX(), origin.getY(), origin.getZ());

          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), structure(UNKNOWN_STRUCTURE_ID, position)),
              ApiErrorCode.INVALID_PARAMS);
          CoopStructureAcknowledgement acknowledgement =
              assertResponse(
                  helper,
                  bridge.apply(guest.getUUID(), structure(GAMETEST_STRUCTURE_ID, position)),
                  CoopStructureAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "The placed box starts elsewhere!", position, acknowledgement.from());
          GameTestHelpers.assertEquals(
              helper,
              "The placed box has the wrong size!",
              new BlockPositionSnapshot(origin.getX() + 2, origin.getY() + 2, origin.getZ() + 2),
              acknowledgement.to());
        });

    helper.succeed();
  }

  public static void structureSaveIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          BlockPos origin = helper.absolutePos(BlockPos.ZERO);
          BlockPositionSnapshot from =
              new BlockPositionSnapshot(origin.getX(), origin.getY(), origin.getZ());
          BlockPositionSnapshot to =
              new BlockPositionSnapshot(origin.getX() + 2, origin.getY() + 2, origin.getZ() + 2);

          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(), new CoopStructureSaveRequest(SAVED_STRUCTURE_ID, from, to)),
              ApiErrorCode.POLICY_DENIED);
          GameTestHelpers.assertTrue(
              helper,
              "A refused save still created a structure template!",
              helper
                  .getLevel()
                  .getStructureManager()
                  .get(new ResourceLocation(SAVED_STRUCTURE_ID))
                  .isEmpty());
        });

    helper.succeed();
  }

  private static void withGuest(
      GameTestHelper helper, BiConsumer<MinecraftCoopServerBridge, ServerPlayer> test) {
    MinecraftServer server = helper.getLevel().getServer();
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      test.accept(new MinecraftCoopServerBridge(server), guest);
    } finally {
      server.getPlayerList().remove(guest);
    }
  }

  private static CoopStructureRequest structure(String structure, BlockPositionSnapshot position) {
    return new CoopStructureRequest(
        structure, position, StructureRotation.NONE, StructureMirror.NONE);
  }

  private static CooperationConfig config(boolean worldSetup) {
    return new CooperationConfig(true, List.of(PLAYER), List.of(), worldSetup, true);
  }

  private static CoopServerCoordinator coordinator(
      GameTestHelper helper, List<CoopMessage> sent, CooperationConfig config) {
    return new CoopServerCoordinator(
        config,
        new MinecraftCoopServerBridge(helper.getLevel().getServer()),
        (player, payload) -> {
          try {
            sent.add(CoopPayloadCodec.decode(payload));
          } catch (CoopProtocolException e) {
            helper.fail("The server sent an unreadable payload: " + e.getMessage());
          }
        });
  }

  private static void hello(CoopServerCoordinator coordinator, UUID player) {
    coordinator.receive(
        player, PLAYER_NAME, CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION)));
  }

  private static void request(
      CoopServerCoordinator coordinator, UUID player, String grantId, CoopRequest request) {
    coordinator.receive(
        player, PLAYER_NAME, CoopPayloadCodec.encode(new CoopRequestEnvelope(grantId, 1, request)));
  }

  private static CoopGrant grantOf(GameTestHelper helper, List<CoopMessage> sent) {
    CoopMessage message = lastMessage(helper, sent);
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a hello with " + message + " instead of a grant!",
        message instanceof CoopGrant);

    return (CoopGrant) message;
  }

  private static void assertRefused(
      GameTestHelper helper, List<CoopMessage> sent, ApiErrorCode expected) {
    CoopMessage message = lastMessage(helper, sent);
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a request with " + message + " instead of a response!",
        message instanceof CoopResponseEnvelope);

    assertRefusal(helper, ((CoopResponseEnvelope) message).response(), expected);
  }

  private static void assertRefusal(
      GameTestHelper helper, CoopResponse response, ApiErrorCode expected) {
    GameTestHelpers.assertTrue(
        helper,
        "The server answered a refused request with " + response + "!",
        response instanceof CoopRefusal);
    GameTestHelpers.assertEquals(
        helper,
        "The server refused with the wrong error code!",
        expected.name(),
        ((CoopRefusal) response).errorCode());
  }

  private static <T> T assertResponse(GameTestHelper helper, CoopResponse response, Class<T> type) {
    GameTestHelpers.assertTrue(
        helper,
        "The server answered with " + response + " instead of a " + type.getSimpleName() + "!",
        type.isInstance(response));

    return type.cast(response);
  }

  private static CoopMessage lastMessage(GameTestHelper helper, List<CoopMessage> sent) {
    GameTestHelpers.assertFalse(helper, "The server answered nothing!", sent.isEmpty());

    return sent.get(sent.size() - 1);
  }
}
