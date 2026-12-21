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
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.BlockBreakPermission;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPayloadCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocolException;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopServerCoordinator;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.MinecraftCoopServerBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.BlockBreakRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopBlockBreakAnswer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopBlockBreakCheckRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopChangeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDataAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDataRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDifficultyRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardDisplayRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardObjectiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardScoreRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardTeamRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardDisplaySlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardObjectiveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardTeamAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.TeamColor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.ServerOpList;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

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
  private static final String DAMAGED_FISHING_ROD_ITEM_ID = "minecraft:fishing_rod[damage=3]";
  private static final String TRAILING_TEXT_ITEM_ID = "minecraft:stone and more";
  private static final String PIG_ENTITY_ID = "minecraft:pig";
  private static final String SHEEP_ENTITY_ID = "minecraft:sheep";
  private static final String SHORN_RED_SHEEP_NBT =
      "{Color:14b,Sheared:1b,NoAI:1b,Pos:[0d,300d,0d],Rotation:[45f,0f]}";
  private static final float SPAWN_YAW = 90.0f;
  private static final float SPAWN_PITCH = 20.0f;
  private static final String AIR_BLOCK_ID = "minecraft:air";
  private static final String STONE_BLOCK_ID = "minecraft:stone";
  private static final int UNLOADED_AREA_DISTANCE = 100_000;
  private static final int UNLOADABLE_FILL_LENGTH =
      (CoopProtocol.MAX_LOADED_CHUNKS_PER_REQUEST + 1) * 16;
  private static final String PLAYER_ENTITY_ID = "minecraft:player";
  private static final String UNKNOWN_ENTITY_ID = "minecraft:no_such_entity";
  private static final String GAMETEST_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "gametest.3x3x3";
  private static final String UNKNOWN_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "no_such_template";
  private static final String SAVED_STRUCTURE_ID = Constants.MOD_ID_PREFIX + "guest_save";
  private static final BlockPos FIXTURE_POSITION = new BlockPos(1, 2, 1);
  private static final BlockPos FARMLAND_POSITION = new BlockPos(1, 1, 1);
  private static final BlockPos LEFTOVER_POSITION = new BlockPos(2, 1, 2);
  private static final long NETHER_TIME_OFFSET = 6000L;
  private static final long THIRD_DAY_TIME = 3L * 24000L;
  private static final long MIDNIGHT_DAY_TIME = 18000L;
  private static final String SPAWN_PHANTOMS_RULE = ruleIdOf(GameRules.SPAWN_PHANTOMS);
  private static final String RESPAWN_RADIUS_RULE = ruleIdOf(GameRules.RESPAWN_RADIUS);
  private static final String UNKNOWN_RULE = "no_such_game_rule";
  private static final Vec3 TELEPORT_OFFSET = new Vec3(2.5d, 0.0d, -1.5d);
  private static final String OBJECTIVE_NAME = "toolkit_points";
  private static final String UNKNOWN_OBJECTIVE_NAME = "toolkit_unknown";
  private static final String FAKE_PLAYER_NAME = "#toolkit";
  private static final String TEAM_NAME = "toolkit_red";
  private static final String ALLAY_ENTITY_ID = "minecraft:allay";
  // Game tests of a batch run side by side a few blocks apart, a wider radius reaches a neighbour.
  private static final int FIXTURE_RADIUS = 2;
  private static final String KEEP_TAG = "toolkit_keep";
  private static final int EFFECT_TICKS = 200;
  private static final int EXPERIENCE_LEVEL = 5;
  private static final String FROG_ENTITY_ID = "minecraft:frog";
  private static final String GOAT_ENTITY_ID = "minecraft:goat";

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
        new MinecraftCoopServerBridge(
                helper.getLevel().getServer(), BlockBreakPermission.WITHOUT_LOADER_EVENT)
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
        });

    helper.succeed();
  }

  public static void blockBreakCheckNamesWhatKeepsABlock(GameTestHelper helper) {
    BlockPos stone = helper.absolutePos(new BlockPos(0, 1, 1));
    BlockPos bedrock = helper.absolutePos(new BlockPos(1, 1, 1));
    BlockPos air = helper.absolutePos(new BlockPos(2, 1, 1));
    helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
    helper.getLevel().setBlockAndUpdate(bedrock, Blocks.BEDROCK.defaultBlockState());
    helper.getLevel().setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());

    withGuest(
        helper,
        (bridge, guest) -> {
          guest.setGameMode(GameType.SURVIVAL);
          assertBlockBreak(helper, bridge, guest, stone, null);
          assertBlockBreak(helper, bridge, guest, bedrock, BlockBreakRefusal.UNBREAKABLE_BLOCK);
          assertBlockBreak(helper, bridge, guest, air, BlockBreakRefusal.NO_BLOCK);

          guest.setGameMode(GameType.CREATIVE);
          assertBlockBreak(helper, bridge, guest, bedrock, null);

          guest.setGameMode(GameType.ADVENTURE);
          assertBlockBreak(helper, bridge, guest, stone, BlockBreakRefusal.GAME_MODE);
        });

    BlockState protectedState = Blocks.STONE.defaultBlockState();
    withGuest(
        helper,
        (level, player, position, state) -> !position.equals(stone) || state != protectedState,
        (bridge, guest) -> {
          guest.setGameMode(GameType.SURVIVAL);
          assertBlockBreak(helper, bridge, guest, stone, BlockBreakRefusal.REFUSED_BY_SERVER);
        });

    GameTestHelpers.assertEquals(
        helper,
        "The block break check broke the block!",
        protectedState,
        helper.getLevel().getBlockState(stone));
    helper.succeed();
  }

  private static void assertBlockBreak(
      GameTestHelper helper,
      MinecraftCoopServerBridge bridge,
      ServerPlayer guest,
      BlockPos position,
      BlockBreakRefusal expectedRefusal) {
    CoopBlockBreakAnswer answer =
        assertResponse(
            helper,
            bridge.apply(
                guest.getUUID(),
                new CoopBlockBreakCheckRequest(
                    new BlockPositionSnapshot(position.getX(), position.getY(), position.getZ()))),
            CoopBlockBreakAnswer.class);
    GameTestHelpers.assertEquals(
        helper,
        "The block break check at " + position + " gave the wrong reason!",
        expectedRefusal,
        answer.refusal());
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
    long dayTime = overworld.getOverworldClockTime();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            guest.teleportTo(
                server.getLevel(Level.NETHER),
                guest.getX(),
                64.0d,
                guest.getZ(),
                Set.of(),
                0,
                0,
                false);

            assertResponse(
                helper,
                bridge.apply(guest.getUUID(), new CoopTimeRequest(dayTime + NETHER_TIME_OFFSET)),
                CoopTimeAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper,
                "A time request from the Nether left the overworld time unchanged!",
                dayTime + NETHER_TIME_OFFSET,
                overworld.getOverworldClockTime());
          });
    } finally {
      overworld
          .clockManager()
          .setTotalTicks(overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD), dayTime);
    }

    helper.succeed();
  }

  public static void timeRequestBeyondADayKeepsTheDayCount(GameTestHelper helper) {
    ServerLevel overworld = helper.getLevel().getServer().overworld();
    long dayTime = overworld.getOverworldClockTime();
    long fourthMidnight = THIRD_DAY_TIME + MIDNIGHT_DAY_TIME;
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            CoopTimeAcknowledgement acknowledgement =
                assertResponse(
                    helper,
                    bridge.apply(guest.getUUID(), new CoopTimeRequest(fourthMidnight)),
                    CoopTimeAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper,
                "A day time beyond one day lost its day count!",
                fourthMidnight,
                overworld.getOverworldClockTime());
            GameTestHelpers.assertEquals(
                helper,
                "The time request reported the wrong previous day time!",
                dayTime,
                acknowledgement.previousDayTime());

            bridge.apply(
                guest.getUUID(), new CoopTimeRequest(acknowledgement.previousDayTime()));
            GameTestHelpers.assertEquals(
                helper,
                "Sending the previous day time back did not restore it!",
                dayTime,
                overworld.getOverworldClockTime());
          });
    } finally {
      overworld
          .clockManager()
          .setTotalTicks(overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD), dayTime);
    }

    helper.succeed();
  }

  public static void gameRulesApplyAndReportThePreviousValues(GameTestHelper helper) {
    GameRules gameRules = helper.getLevel().getServer().getGameRules();
    boolean spawnPhantoms = gameRules.get(GameRules.SPAWN_PHANTOMS);
    int respawnRadius = gameRules.get(GameRules.RESPAWN_RADIUS);
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            CoopGameRulesAcknowledgement acknowledgement =
                assertResponse(
                    helper,
                    bridge.apply(
                        guest.getUUID(),
                        new CoopGameRulesRequest(
                            Map.of(
                                SPAWN_PHANTOMS_RULE,
                                Boolean.toString(!spawnPhantoms),
                                RESPAWN_RADIUS_RULE,
                                Integer.toString(respawnRadius + 1)))),
                    CoopGameRulesAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper,
                "The server reported the wrong previous game rules!",
                Map.of(
                    SPAWN_PHANTOMS_RULE,
                    Boolean.toString(spawnPhantoms),
                    RESPAWN_RADIUS_RULE,
                    Integer.toString(respawnRadius)),
                acknowledgement.previousGameRules());
            GameTestHelpers.assertEquals(
                helper,
                "The boolean game rule kept its value!",
                !spawnPhantoms,
                gameRules.get(GameRules.SPAWN_PHANTOMS));
            GameTestHelpers.assertEquals(
                helper,
                "The integer game rule kept its value!",
                respawnRadius + 1,
                gameRules.get(GameRules.RESPAWN_RADIUS));
          });
    } finally {
      MinecraftServer server = helper.getLevel().getServer();
      gameRules.set(GameRules.SPAWN_PHANTOMS, spawnPhantoms, server);
      gameRules.set(GameRules.RESPAWN_RADIUS, respawnRadius, server);
    }

    helper.succeed();
  }

  public static void invalidGameRuleRefusesTheWholeRequest(GameTestHelper helper) {
    GameRules gameRules = helper.getLevel().getServer().getGameRules();
    boolean spawnPhantoms = gameRules.get(GameRules.SPAWN_PHANTOMS);
    String flippedSpawnPhantoms = Boolean.toString(!spawnPhantoms);
    withGuest(
        helper,
        (bridge, guest) -> {
          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopGameRulesRequest(
                      Map.of(SPAWN_PHANTOMS_RULE, flippedSpawnPhantoms, UNKNOWN_RULE, "true"))),
              ApiErrorCode.INVALID_PARAMS);
          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopGameRulesRequest(
                      Map.of(SPAWN_PHANTOMS_RULE, flippedSpawnPhantoms, RESPAWN_RADIUS_RULE, "1.5"))),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertEquals(
              helper,
              "A refused game rule request still changed a valid rule!",
              spawnPhantoms,
              gameRules.get(GameRules.SPAWN_PHANTOMS));
        });

    helper.succeed();
  }

  public static void gameModeRequestSwitchesThePlayer(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          assertResponse(
              helper,
              bridge.apply(guest.getUUID(), new CoopGameModeRequest(GameMode.ADVENTURE)),
              CoopAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper,
              "The player kept its game mode!",
              GameType.ADVENTURE,
              guest.gameMode.getGameModeForPlayer());
        });

    helper.succeed();
  }

  public static void difficultyRequestSetsTheServerDifficulty(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    Difficulty previousDifficulty = server.getWorldData().getDifficulty();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            for (Difficulty difficulty : List.of(Difficulty.HARD, Difficulty.EASY)) {
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      new CoopDifficultyRequest(
                          de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty
                              .valueOf(difficulty.name()))),
                  CoopAcknowledgement.class);
              GameTestHelpers.assertEquals(
                  helper,
                  "The server kept its difficulty!",
                  difficulty,
                  server.getWorldData().getDifficulty());
            }
          });
    } finally {
      server.setDifficulty(previousDifficulty, true);
    }

    helper.succeed();
  }

  public static void dataCommandReportsResultAndFeedbackToAnOperator(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, guest) -> {
          CoopDataAcknowledgement acknowledgement =
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      new CoopDataRequest("get entity " + guest.getStringUUID() + " Health")),
                  CoopDataAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper,
              "The data command reported the wrong result!",
              (int) guest.getHealth(),
              acknowledgement.result());
          GameTestHelpers.assertFalse(
              helper,
              "The data command reported no feedback!",
              acknowledgement.feedback().isEmpty());
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopDataRequest("get nothing")),
              ApiErrorCode.INVALID_PARAMS);
          CoopDataAcknowledgement failed =
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      new CoopDataRequest("get storage minecraft:toolkit_empty missing")),
                  CoopDataAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "A failed data command reported a result!", 0, failed.result());
          GameTestHelpers.assertFalse(
              helper,
              "A failed data command reported no message!",
              failed.feedback().isEmpty());
        });

    helper.succeed();
  }

  public static void dataCommandIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) ->
            assertRefusal(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopDataRequest("get entity " + guest.getStringUUID() + " Health")),
                ApiErrorCode.POLICY_DENIED));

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

  public static void itemComponentsAreRefusedToAGuest(GameTestHelper helper) {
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
          guest.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));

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
          Entity bystander = helper.spawn(EntityTypes.PIG, FIXTURE_POSITION);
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
              fixture != null && fixture.entityTags().contains(CoopSpawnRequest.FIXTURE_TAG));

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

  public static void entityNbtAndRotationApplyForAnOperator(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, operator) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          CoopSpawnRequest spawnSheep =
              new CoopSpawnRequest(
                  SHEEP_ENTITY_ID,
                  position.x,
                  position.y,
                  position.z,
                  SPAWN_YAW,
                  SPAWN_PITCH,
                  SHORN_RED_SHEEP_NBT,
                  false);

          CoopEntityAcknowledgement spawned =
              assertResponse(
                  helper,
                  bridge.apply(operator.getUUID(), spawnSheep),
                  CoopEntityAcknowledgement.class);
          Entity entity = helper.getLevel().getEntity(spawned.entity());
          GameTestHelpers.assertTrue(
              helper, "The spawned entity is no sheep!", entity instanceof Sheep);
          Sheep sheep = (Sheep) entity;
          GameTestHelpers.assertEquals(
              helper, "The NBT color was not applied!", DyeColor.RED, sheep.getColor());
          GameTestHelpers.assertTrue(helper, "The sheep is not shorn!", sheep.isSheared());
          GameTestHelpers.assertTrue(helper, "NoAI from the NBT was dropped!", sheep.isNoAi());
          GameTestHelpers.assertEquals(
              helper, "The NBT moved the sheep!", position, sheep.position());
          GameTestHelpers.assertEquals(
              helper, "The body faces the wrong way!", SPAWN_YAW, sheep.getYRot());
          GameTestHelpers.assertEquals(
              helper, "The head faces the wrong way!", SPAWN_YAW, sheep.getYHeadRot());
          GameTestHelpers.assertEquals(
              helper, "The sheep looks at the wrong pitch!", SPAWN_PITCH, sheep.getXRot());
          GameTestHelpers.assertTrue(
              helper,
              "The NBT dropped the fixture tag!",
              sheep.entityTags().contains(CoopSpawnRequest.FIXTURE_TAG));
          sheep.discard();
        });

    helper.succeed();
  }

  public static void entityNbtIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), sheepWithNbt(helper, SHORN_RED_SHEEP_NBT)),
              ApiErrorCode.POLICY_DENIED);
          assertNoSheepSpawned(helper);
        });

    helper.succeed();
  }

  public static void ridersUuidAndMalformedEntityNbtAreRefused(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, operator) -> {
          for (String nbt :
              List.of(
                  "{Passengers:[{id:\"minecraft:pig\"}]}", "{UUID:[I;1,2,3,4]}", "{Color:")) {
            assertRefusal(
                helper,
                bridge.apply(operator.getUUID(), sheepWithNbt(helper, nbt)),
                ApiErrorCode.INVALID_PARAMS);
          }
          assertNoSheepSpawned(helper);
        });

    helper.succeed();
  }

  public static void structureIsPlacedByIdAndUnknownOnesAreRefused(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          BlockPos origin = helper.absolutePos(BlockPos.ZERO);
          BlockPositionSnapshot position = snapshotOf(origin);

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
              snapshotOf(origin.offset(2, 2, 2)),
              acknowledgement.to());
        });

    helper.succeed();
  }

  public static void unloadedAreaIsLoadedUpToTheChunkLimit(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          ServerLevel level = helper.getLevel();
          BlockPos structureOrigin =
              helper.absolutePos(BlockPos.ZERO).offset(UNLOADED_AREA_DISTANCE, 0, 0);
          BlockPos fillPosition = structureOrigin.offset(0, 0, UNLOADED_AREA_DISTANCE);
          BlockPos wideFillStart = fillPosition.offset(0, 0, UNLOADED_AREA_DISTANCE);
          GameTestHelpers.assertFalse(
              helper,
              "The far away test area was loaded already!",
              level.hasChunkAt(structureOrigin)
                  || level.hasChunkAt(fillPosition)
                  || level.hasChunkAt(wideFillStart));

          assertResponse(
              helper,
              bridge.apply(
                  guest.getUUID(), structure(GAMETEST_STRUCTURE_ID, snapshotOf(structureOrigin))),
              CoopStructureAcknowledgement.class);
          assertResponse(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopFillRequest(
                      snapshotOf(fillPosition), snapshotOf(fillPosition), STONE_BLOCK_ID)),
              CoopAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper,
              "The fill skipped the block in the unloaded area!",
              Blocks.STONE,
              level.getBlockState(fillPosition).getBlock());
          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopFillRequest(
                      snapshotOf(wideFillStart),
                      snapshotOf(wideFillStart.offset(UNLOADABLE_FILL_LENGTH, 0, 0)),
                      STONE_BLOCK_ID)),
              ApiErrorCode.INVALID_PARAMS);
        });

    helper.succeed();
  }

  public static void fillRemovesTheCropsItDropped(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          helper.setBlock(FARMLAND_POSITION, Blocks.FARMLAND);
          helper.setBlock(
              FARMLAND_POSITION.above(),
              Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
          BlockPos from = helper.absolutePos(new BlockPos(0, 1, 0));
          BlockPos to = helper.absolutePos(new BlockPos(2, 2, 2));

          assertResponse(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopFillRequest(snapshotOf(from), snapshotOf(to), AIR_BLOCK_ID)),
              CoopAcknowledgement.class);
          assertNoDroppedItems(helper, BoundingBox.fromCorners(from, to));
        });

    helper.succeed();
  }

  public static void structureRemovesLeftoverEntitiesButKeepsFixtures(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          helper.spawnItem(
              Items.WHEAT, LEFTOVER_POSITION.getX() + 0.5f, 1.0f, LEFTOVER_POSITION.getZ() + 0.5f);
          Entity bystander = helper.spawn(EntityTypes.PIG, LEFTOVER_POSITION);
          Vec3 fixturePosition = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          guest.snapTo(fixturePosition);
          CoopEntityAcknowledgement spawned =
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      new CoopSpawnRequest(
                          PIG_ENTITY_ID,
                          fixturePosition.x,
                          fixturePosition.y,
                          fixturePosition.z,
                          true)),
                  CoopEntityAcknowledgement.class);
          Entity fixture = helper.getLevel().getEntity(spawned.entity());
          BlockPos origin = helper.absolutePos(BlockPos.ZERO);

          try {
            CoopStructureAcknowledgement placed =
                assertResponse(
                    helper,
                    bridge.apply(
                        guest.getUUID(), structure(GAMETEST_STRUCTURE_ID, snapshotOf(origin))),
                    CoopStructureAcknowledgement.class);
            assertNoDroppedItems(
                helper,
                BoundingBox.fromCorners(blockPosOf(placed.from()), blockPosOf(placed.to())));
            GameTestHelpers.assertTrue(
                helper, "The placed structure kept a stray pig!", bystander.isRemoved());
            GameTestHelpers.assertFalse(
                helper,
                "The placed structure removed a spawned fixture!",
                fixture == null || fixture.isRemoved());
            GameTestHelpers.assertFalse(
                helper, "The placed structure removed a player!", guest.isRemoved());
          } finally {
            if (fixture != null) {
              fixture.discard();
            }
          }
        });

    helper.succeed();
  }

  public static void structureSaveIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          BlockPos origin = helper.absolutePos(BlockPos.ZERO);
          BlockPositionSnapshot from = snapshotOf(origin);
          BlockPositionSnapshot to = snapshotOf(origin.offset(2, 2, 2));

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
                  .getStructureTemplateManager()
                  .get(Identifier.parse(SAVED_STRUCTURE_ID))
                  .isEmpty());
        });

    helper.succeed();
  }

  public static void scoreboardObjectiveIsShownAndScored(GameTestHelper helper) {
    Scoreboard scoreboard = helper.getLevel().getServer().getScoreboard();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopScoreboardObjectiveRequest(
                        ScoreboardObjectiveAction.ADD,
                        OBJECTIVE_NAME,
                        CoopScoreboardObjectiveRequest.DEFAULT_CRITERION,
                        "Points",
                        null)),
                true);
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopScoreboardObjectiveRequest(
                        ScoreboardObjectiveAction.MODIFY,
                        OBJECTIVE_NAME,
                        CoopScoreboardObjectiveRequest.DEFAULT_CRITERION,
                        "Score",
                        null)),
                true);
            Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
            GameTestHelpers.assertEquals(
                helper,
                "The objective kept its display name!",
                "Score",
                objective.getDisplayName().getString());

            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopScoreboardDisplayRequest(
                        ScoreboardDisplaySlot.SIDEBAR, null, OBJECTIVE_NAME)),
                true);
            GameTestHelpers.assertEquals(
                helper,
                "The sidebar shows another objective!",
                objective,
                scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR));

            bridge.apply(
                guest.getUUID(),
                new CoopScoreboardScoreRequest(
                    ScoreboardScoreAction.SET, OBJECTIVE_NAME, null, 5));
            CoopScoreAcknowledgement added =
                assertResponse(
                    helper,
                    bridge.apply(
                        guest.getUUID(),
                        new CoopScoreboardScoreRequest(
                            ScoreboardScoreAction.ADD, OBJECTIVE_NAME, FAKE_PLAYER_NAME, 2)),
                    CoopScoreAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper, "A fake player started with a score!", 2, added.score());
            GameTestHelpers.assertEquals(
                helper,
                "The player holds the wrong score!",
                5,
                scoreboard.getOrCreatePlayerScore(guest, objective).get());

            assertResponse(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopScoreboardScoreRequest(
                        ScoreboardScoreAction.RESET, null, FAKE_PLAYER_NAME, 0)),
                CoopScoreAcknowledgement.class);
            GameTestHelpers.assertFalse(
                helper,
                "A reset score is still there!",
                scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(FAKE_PLAYER_NAME), objective)
                    != null);
            assertRefusal(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopScoreboardDisplayRequest(
                        ScoreboardDisplaySlot.SIDEBAR, null, UNKNOWN_OBJECTIVE_NAME)),
                ApiErrorCode.INVALID_PARAMS);
          });
    } finally {
      Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
      if (objective != null) {
        scoreboard.removeObjective(objective);
      }
    }

    helper.succeed();
  }

  public static void scoreboardTeamIsJoinedAndLeft(GameTestHelper helper) {
    Scoreboard scoreboard = helper.getLevel().getServer().getScoreboard();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    teamRequest(ScoreboardTeamAction.ADD, List.of(), TeamColor.RED)),
                true);
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(), teamRequest(ScoreboardTeamAction.JOIN, List.of(), null)),
                true);
            PlayerTeam team = scoreboard.getPlayerTeam(TEAM_NAME);
            GameTestHelpers.assertEquals(
                helper,
                "The team has the wrong color!",
                Optional.of(net.minecraft.world.scores.TeamColor.RED),
                team.getColor());
            GameTestHelpers.assertEquals(
                helper,
                "The player did not join the team!",
                team,
                scoreboard.getPlayersTeam(guest.getScoreboardName()));
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(), teamRequest(ScoreboardTeamAction.JOIN, List.of(), null)),
                false);

            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(), teamRequest(ScoreboardTeamAction.LEAVE, List.of(), null)),
                true);
            GameTestHelpers.assertTrue(
                helper,
                "The player is still in a team!",
                scoreboard.getPlayersTeam(guest.getScoreboardName()) == null);
            assertChanged(
                helper,
                bridge.apply(
                    guest.getUUID(), teamRequest(ScoreboardTeamAction.REMOVE, List.of(), null)),
                true);
            GameTestHelpers.assertTrue(
                helper,
                "The removed team is still there!",
                scoreboard.getPlayerTeam(TEAM_NAME) == null);
          });
    } finally {
      PlayerTeam team = scoreboard.getPlayerTeam(TEAM_NAME);
      if (team != null) {
        scoreboard.removePlayerTeam(team);
      }
    }

    helper.succeed();
  }

  public static void weatherRequestSetsAndReportsThePreviousWeather(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    WeatherData weatherData = server.getWeatherData();
    boolean raining = weatherData.isRaining();
    boolean thundering = weatherData.isThundering();
    try {
      withGuest(
          helper,
          (bridge, guest) -> {
            bridge.apply(
                guest.getUUID(),
                new CoopWeatherRequest(
                    WeatherKind.RAIN, CoopWeatherRequest.DEFAULT_DURATION_TICKS));
            GameTestHelpers.assertTrue(
                helper, "The rain request left the weather clear!", weatherData.isRaining());

            CoopWeatherAcknowledgement acknowledgement =
                assertResponse(
                    helper,
                    bridge.apply(
                        guest.getUUID(),
                        new CoopWeatherRequest(
                            WeatherKind.CLEAR, CoopWeatherRequest.DEFAULT_DURATION_TICKS)),
                    CoopWeatherAcknowledgement.class);
            GameTestHelpers.assertEquals(
                helper,
                "The weather request reported the wrong previous weather!",
                WeatherKind.RAIN,
                acknowledgement.previousWeather());
            GameTestHelpers.assertFalse(
                helper, "The clear request left the rain!", weatherData.isRaining());
          });
    } finally {
      server.setWeatherParameters(0, CoopWeatherRequest.DEFAULT_DURATION_TICKS, raining, thundering);
    }

    helper.succeed();
  }

  public static void entityClearRemovesOnlyTheGivenTypeNearby(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, guest) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          guest.teleportTo(
              helper.getLevel(), position.x, position.y, position.z, Set.of(), 0, 0, false);
          List<Allay> allays =
              List.of(
                  helper.spawn(EntityTypes.ALLAY, FIXTURE_POSITION),
                  helper.spawn(EntityTypes.ALLAY, FIXTURE_POSITION));
          Sheep bystander = helper.spawn(EntityTypes.SHEEP, FIXTURE_POSITION);

          CoopEntityClearAcknowledgement acknowledgement =
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      new CoopEntityClearRequest(ALLAY_ENTITY_ID, FIXTURE_RADIUS)),
                  CoopEntityClearAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "The clear removed the wrong number!", 2, acknowledgement.removed());
          GameTestHelpers.assertTrue(
              helper,
              "A cleared entity is still in the world!",
              allays.stream().allMatch(Entity::isRemoved));
          GameTestHelpers.assertFalse(
              helper, "The clear removed another entity type!", bystander.isRemoved());
          assertRefusal(
              helper,
              bridge.apply(
                  guest.getUUID(),
                  new CoopEntityClearRequest(PLAYER_ENTITY_ID, FIXTURE_RADIUS)),
              ApiErrorCode.POLICY_DENIED);
          GameTestHelpers.assertFalse(
              helper, "The clear removed the player!", guest.isRemoved());
        });

    helper.succeed();
  }

  public static void entityClearIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) ->
            assertRefusal(
                helper,
                bridge.apply(
                    guest.getUUID(),
                    new CoopEntityClearRequest(ALLAY_ENTITY_ID, FIXTURE_RADIUS)),
                ApiErrorCode.POLICY_DENIED));

    helper.succeed();
  }

  public static void sceneResetClearsTheSceneAndRestoresThePlayer(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, guest) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          guest.teleportTo(
              helper.getLevel(), position.x, position.y, position.z, Set.of(), 0, 0, false);
          Allay clutter = helper.spawn(EntityTypes.ALLAY, FIXTURE_POSITION);
          Allay kept = helper.spawn(EntityTypes.ALLAY, FIXTURE_POSITION);
          kept.addTag(KEEP_TAG);
          Sheep bystander = helper.spawn(EntityTypes.SHEEP, FIXTURE_POSITION);
          ItemEntity droppedItem =
              new ItemEntity(
                  helper.getLevel(),
                  position.x + 1.0d,
                  position.y,
                  position.z,
                  new ItemStack(Items.STONE));
          helper.getLevel().addFreshEntity(droppedItem);
          guest.getInventory().add(new ItemStack(Items.STONE, 5));
          guest.addEffect(new MobEffectInstance(MobEffects.GLOWING, EFFECT_TICKS));
          guest.setRemainingFireTicks(EFFECT_TICKS);
          guest.setHealth(1.0f);
          guest.getFoodData().setFoodLevel(1);
          guest.setExperienceLevels(EXPERIENCE_LEVEL);

          CoopSceneResetAcknowledgement acknowledgement =
              assertResponse(
                  helper,
                  bridge.apply(
                      guest.getUUID(),
                      sceneReset(List.of(ALLAY_ENTITY_ID), List.of(KEEP_TAG))),
                  CoopSceneResetAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper,
              "The reset removed the wrong entities!",
              1,
              acknowledgement.removedEntities());
          GameTestHelpers.assertEquals(
              helper, "The reset removed the wrong items!", 1, acknowledgement.removedItems());
          GameTestHelpers.assertTrue(
              helper, "The reset kept a listed entity!", clutter.isRemoved());
          GameTestHelpers.assertTrue(
              helper, "The reset kept a dropped item!", droppedItem.isRemoved());
          GameTestHelpers.assertFalse(
              helper, "The reset removed a tagged entity!", kept.isRemoved());
          GameTestHelpers.assertFalse(
              helper, "The reset removed an unlisted entity type!", bystander.isRemoved());
          GameTestHelpers.assertTrue(
              helper, "The reset kept the inventory!", guest.getInventory().isEmpty());
          GameTestHelpers.assertTrue(
              helper, "The reset kept the effects!", guest.getActiveEffects().isEmpty());
          GameTestHelpers.assertFalse(helper, "The reset kept the fire!", guest.isOnFire());
          GameTestHelpers.assertEquals(
              helper, "The reset kept the damage!", guest.getMaxHealth(), guest.getHealth());
          GameTestHelpers.assertEquals(
              helper, "The reset kept the hunger!", 20, guest.getFoodData().getFoodLevel());
          GameTestHelpers.assertEquals(
              helper,
              "The reset cleared experience without being asked!",
              EXPERIENCE_LEVEL,
              guest.experienceLevel);

          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), sceneReset(List.of(PLAYER_ENTITY_ID), List.of())),
              ApiErrorCode.POLICY_DENIED);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), sceneReset(List.of(UNKNOWN_ENTITY_ID), List.of())),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertFalse(
              helper, "The reset removed the player!", guest.isRemoved());
        });

    helper.succeed();
  }

  public static void sceneResetIsRefusedToAGuest(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) ->
            assertRefusal(
                helper,
                bridge.apply(guest.getUUID(), sceneReset(List.of(), List.of())),
                ApiErrorCode.POLICY_DENIED));

    helper.succeed();
  }

  public static void commandRunsSilentlyAndReportsItsResult(GameTestHelper helper) {
    withOperator(
        helper,
        (bridge, guest) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          guest.teleportTo(
              helper.getLevel(), position.x, position.y, position.z, Set.of(), 0, 0, false);
          List<Entity> frogs =
              List.of(
                  helper.spawn(EntityTypes.FROG, FIXTURE_POSITION),
                  helper.spawn(EntityTypes.FROG, FIXTURE_POSITION));
          Sheep bystander = helper.spawn(EntityTypes.SHEEP, FIXTURE_POSITION);

          CoopDataAcknowledgement killed =
              assertResponse(
                  helper,
                  bridge.apply(guest.getUUID(), new CoopCommandRequest(killNearby(FROG_ENTITY_ID))),
                  CoopDataAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "The command reported the wrong result!", 2, killed.result());
          GameTestHelpers.assertTrue(
              helper,
              "The command left an entity alive!",
              frogs.stream().noneMatch(Entity::isAlive));
          GameTestHelpers.assertTrue(
              helper, "The command killed another entity type!", bystander.isAlive());

          CoopDataAcknowledgement nothingFound =
              assertResponse(
                  helper,
                  bridge.apply(guest.getUUID(), new CoopCommandRequest(killNearby(FROG_ENTITY_ID))),
                  CoopDataAcknowledgement.class);
          GameTestHelpers.assertEquals(
              helper, "A failed command reported a result!", 0, nothingFound.result());
          GameTestHelpers.assertFalse(
              helper, "A failed command reported no feedback!", nothingFound.feedback().isEmpty());

          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopCommandRequest("kill @e[type=")),
              ApiErrorCode.INVALID_PARAMS);
          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopCommandRequest("time set")),
              ApiErrorCode.INVALID_PARAMS);
        });

    helper.succeed();
  }

  public static void commandRunsWithTheGuestsOwnRights(GameTestHelper helper) {
    withGuest(
        helper,
        (bridge, guest) -> {
          Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
          guest.teleportTo(
              helper.getLevel(), position.x, position.y, position.z, Set.of(), 0, 0, false);
          Entity goat = helper.spawn(EntityTypes.GOAT, FIXTURE_POSITION);

          assertRefusal(
              helper,
              bridge.apply(guest.getUUID(), new CoopCommandRequest(killNearby(GOAT_ENTITY_ID))),
              ApiErrorCode.INVALID_PARAMS);
          GameTestHelpers.assertTrue(
              helper, "A guest command needing operator rights ran!", goat.isAlive());
        });

    helper.succeed();
  }

  private static String killNearby(String entityType) {
    return "kill @e[type=" + entityType + ",distance=.." + FIXTURE_RADIUS + "]";
  }

  private static CoopSceneResetRequest sceneReset(
      List<String> entityTypes, List<String> keepTags) {
    return new CoopSceneResetRequest(
        FIXTURE_RADIUS,
        true,
        entityTypes,
        keepTags,
        true,
        true,
        true,
        true,
        true,
        true,
        false);
  }

  private static void withGuest(
      GameTestHelper helper, BiConsumer<MinecraftCoopServerBridge, ServerPlayer> test) {
    withGuest(helper, BlockBreakPermission.WITHOUT_LOADER_EVENT, test);
  }

  private static void withGuest(
      GameTestHelper helper,
      BlockBreakPermission blockBreakPermission,
      BiConsumer<MinecraftCoopServerBridge, ServerPlayer> test) {
    MinecraftServer server = helper.getLevel().getServer();
    ServerPlayer guest = helper.makeMockServerPlayerInLevel();
    try {
      test.accept(new MinecraftCoopServerBridge(server, blockBreakPermission), guest);
    } finally {
      server.getPlayerList().remove(guest);
    }
  }

  private static void withOperator(
      GameTestHelper helper, BiConsumer<MinecraftCoopServerBridge, ServerPlayer> test) {
    withGuest(
        helper,
        (bridge, guest) -> {
          ServerOpList operators = helper.getLevel().getServer().getPlayerList().getOps();
          operators.add(
              new ServerOpListEntry(guest.nameAndId(), LevelBasedPermissionSet.GAMEMASTER, false));
          try {
            test.accept(bridge, guest);
          } finally {
            operators.remove(guest.nameAndId());
          }
        });
  }

  private static CoopSpawnRequest sheepWithNbt(GameTestHelper helper, String nbt) {
    Vec3 position = helper.absoluteVec(Vec3.atBottomCenterOf(FIXTURE_POSITION));
    return new CoopSpawnRequest(
        SHEEP_ENTITY_ID, position.x, position.y, position.z, 0.0f, 0.0f, nbt, false);
  }

  private static void assertNoSheepSpawned(GameTestHelper helper) {
    GameTestHelpers.assertEquals(
        helper,
        "A refused spawn still added a sheep!",
        List.of(),
        helper
            .getLevel()
            .getEntitiesOfClass(Sheep.class, new AABB(helper.absolutePos(FIXTURE_POSITION))));
  }

  private static BlockPositionSnapshot snapshotOf(BlockPos position) {
    return new BlockPositionSnapshot(position.getX(), position.getY(), position.getZ());
  }

  private static BlockPos blockPosOf(BlockPositionSnapshot position) {
    return new BlockPos(position.x(), position.y(), position.z());
  }

  private static void assertNoDroppedItems(GameTestHelper helper, BoundingBox box) {
    GameTestHelpers.assertEquals(
        helper,
        "Dropped items are left in the replaced box!",
        List.of(),
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.of(box)));
  }

  private static CoopStructureRequest structure(String structure, BlockPositionSnapshot position) {
    return new CoopStructureRequest(
        structure, position, StructureRotation.NONE, StructureMirror.NONE);
  }

  private static CoopScoreboardTeamRequest teamRequest(
      ScoreboardTeamAction action, List<String> members, TeamColor color) {
    return new CoopScoreboardTeamRequest(
        action, TEAM_NAME, members, null, color, null, null, null, null);
  }

  private static void assertChanged(GameTestHelper helper, CoopResponse response, boolean changed) {
    GameTestHelpers.assertEquals(
        helper,
        "The request reported the wrong change!",
        changed,
        assertResponse(helper, response, CoopChangeAcknowledgement.class).changed());
  }

  private static CooperationConfig config(boolean worldSetup) {
    return new CooperationConfig(true, List.of(PLAYER), List.of(), worldSetup, true);
  }

  private static CoopServerCoordinator coordinator(
      GameTestHelper helper, List<CoopMessage> sent, CooperationConfig config) {
    return new CoopServerCoordinator(
        config,
        new MinecraftCoopServerBridge(
            helper.getLevel().getServer(), BlockBreakPermission.WITHOUT_LOADER_EVENT),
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

  private static String ruleIdOf(GameRule<?> rule) {
    return BuiltInRegistries.GAME_RULE.getKey(rule).toString();
  }
}
