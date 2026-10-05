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

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocolException;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.MinecraftCoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClocks;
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
    long dayTime = helper.getLevel().getOverworldClockTime();

    request(coordinator, PLAYER, grantId, new CoopTimeRequest(1234L));

    assertRefused(helper, sent, ApiErrorCode.POLICY_DENIED);
    GameTestHelpers.assertEquals(
        helper,
        "A refused request still changed the world!",
        dayTime,
        helper.getLevel().getOverworldClockTime());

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
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      Vec3 start = guest.position();
      double beyondBorder = helper.getLevel().getWorldBorder().getMaxX() + 1.0d;

      CoopResponse response =
          new MinecraftCoopServerBridge(helper.getLevel().getServer())
              .apply(guest.getUUID(), new CoopTeleportRequest(beyondBorder, start.y, start.z));

      assertRefusal(helper, response, ApiErrorCode.INVALID_PARAMS);
      GameTestHelpers.assertEquals(
          helper, "A refused teleport still moved the player!", start, guest.position());
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(guest);
    }

    helper.succeed();
  }

  public static void teleportInsideTheWorldBorderMovesThePlayer(GameTestHelper helper) {
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      Vec3 target = guest.position().add(TELEPORT_OFFSET);

      CoopResponse response =
          new MinecraftCoopServerBridge(helper.getLevel().getServer())
              .apply(guest.getUUID(), new CoopTeleportRequest(target.x, target.y, target.z));

      GameTestHelpers.assertTrue(
          helper,
          "The server refused the teleport with " + response + "!",
          response instanceof CoopAcknowledgement);
      GameTestHelpers.assertEquals(
          helper, "The teleport left the player elsewhere!", target, guest.position());
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(guest);
    }

    helper.succeed();
  }

  public static void playerStateReportsWhatTheServerKnows(GameTestHelper helper) {
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      CoopResponse response =
          new MinecraftCoopServerBridge(helper.getLevel().getServer())
              .apply(guest.getUUID(), CoopPlayerStateRequest.INSTANCE);

      GameTestHelpers.assertTrue(
          helper,
          "The server answered the player state with " + response + "!",
          response instanceof ServerPlayerSnapshot);
      ServerPlayerSnapshot snapshot = (ServerPlayerSnapshot) response;
      GameTestHelpers.assertEquals(
          helper,
          "The player state names the wrong dimension!",
          helper.getLevel().dimension().identifier().toString(),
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
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(guest);
    }

    helper.succeed();
  }

  public static void unknownItemIsRefused(GameTestHelper helper) {
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      MinecraftCoopServerBridge bridge =
          new MinecraftCoopServerBridge(helper.getLevel().getServer());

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
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(guest);
    }

    helper.succeed();
  }

  public static void timeRequestFromTheNetherSetsTheOverworldTime(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    ServerLevel overworld = server.overworld();
    long dayTime = overworld.getOverworldClockTime();
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      guest.teleportTo(
          server.getLevel(Level.NETHER), guest.getX(), 64.0d, guest.getZ(), Set.of(), 0, 0, false);

      CoopResponse response =
          new MinecraftCoopServerBridge(server)
              .apply(guest.getUUID(), new CoopTimeRequest(dayTime + NETHER_TIME_OFFSET));

      GameTestHelpers.assertTrue(
          helper,
          "The server refused the time request with " + response + "!",
          response instanceof CoopAcknowledgement);
      GameTestHelpers.assertEquals(
          helper,
          "A time request from the Nether left the overworld time unchanged!",
          dayTime + NETHER_TIME_OFFSET,
          overworld.getOverworldClockTime());
    } finally {
      overworld
          .clockManager()
          .setTotalTicks(overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD), dayTime);
      server.getPlayerList().remove(guest);
    }

    helper.succeed();
  }

  public static void operatorItemsAreRefusedToAGuest(GameTestHelper helper) {
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      MinecraftCoopServerBridge bridge =
          new MinecraftCoopServerBridge(helper.getLevel().getServer());

      assertRefusal(
          helper,
          bridge.apply(guest.getUUID(), new CoopGiveRequest(BEDROCK_ITEM_ID, 1)),
          ApiErrorCode.POLICY_DENIED);
      assertRefusal(
          helper,
          bridge.apply(guest.getUUID(), new CoopGiveRequest(COMMAND_BLOCK_ITEM_ID, 1)),
          ApiErrorCode.POLICY_DENIED);
      CoopResponse ordinaryItem =
          bridge.apply(guest.getUUID(), new CoopGiveRequest(STONE_ITEM_ID, 1));

      GameTestHelpers.assertTrue(
          helper,
          "The server refused an ordinary item with " + ordinaryItem + "!",
          ordinaryItem instanceof CoopAcknowledgement);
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
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(guest);
    }

    helper.succeed();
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

  private static CoopMessage lastMessage(GameTestHelper helper, List<CoopMessage> sent) {
    GameTestHelpers.assertFalse(helper, "The server answered nothing!", sent.isEmpty());

    return sent.get(sent.size() - 1);
  }
}
