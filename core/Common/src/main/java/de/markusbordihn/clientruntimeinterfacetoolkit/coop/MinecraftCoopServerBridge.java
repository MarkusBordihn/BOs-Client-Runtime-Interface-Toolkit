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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ResourceLocationException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;

public final class MinecraftCoopServerBridge implements CoopServerBridge {

  private static final int OPERATOR_PERMISSION_LEVEL = 2;
  private static final Set<Item> OPERATOR_ITEMS =
      Set.of(Items.DEBUG_STICK, Items.COMMAND_BLOCK_MINECART, Items.STRUCTURE_VOID);
  // Riders would skip the type check and the fixture tag, and a given UUID could clash.
  private static final Set<String> REFUSED_NBT_KEYS = Set.of("Passengers", "UUID");
  private static final int AREA_LOADING_TICKS = 40;
  private static final TicketType<ChunkPos> AREA_LOADING_TICKET =
      TicketType.create(
          Constants.MOD_ID + "_area_loading",
          Comparator.comparingLong(ChunkPos::toLong),
          AREA_LOADING_TICKS);

  private final MinecraftServer server;

  public MinecraftCoopServerBridge(MinecraftServer server) {
    this.server = Objects.requireNonNull(server, "server");
  }

  private static CoopResponse snapshot(ServerPlayer player, ServerLevel level) {
    return new ServerPlayerSnapshot(
        level.dimension().location().toString(),
        player.getX(),
        player.getY(),
        player.getZ(),
        player.getYRot(),
        player.getXRot(),
        player.onGround(),
        player.getHealth(),
        player.getFoodData().getFoodLevel(),
        player.experienceLevel,
        player.gameMode.getGameModeForPlayer().getName(),
        level.getGameTime());
  }

  private static boolean isOperatorItem(Item item) {
    return OPERATOR_ITEMS.contains(item)
        || (item instanceof BlockItem blockItem
            && isOperatorBlock(blockItem.getBlock().defaultBlockState()));
  }

  private static boolean isOperatorBlock(BlockState state) {
    return state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0;
  }

  private static BlockPos blockPosition(BlockPositionSnapshot position) {
    return new BlockPos(position.x(), position.y(), position.z());
  }

  private static <T> Optional<T> byId(String id, Function<ResourceLocation, Optional<T>> lookup) {
    ResourceLocation location = ResourceLocation.tryParse(id);
    return location == null ? Optional.empty() : lookup.apply(location);
  }

  private static CoopRefusal areaRefusal(ServerLevel level, BoundingBox box) {
    CoopRefusal boundsRefusal = boundsRefusal(level, box);
    if (boundsRefusal != null) {
      return boundsRefusal;
    }

    if (!level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "The area is not loaded.");
    }

    return null;
  }

  private static CoopRefusal loadedAreaRefusal(ServerLevel level, BoundingBox box) {
    CoopRefusal boundsRefusal = boundsRefusal(level, box);
    if (boundsRefusal != null) {
      return boundsRefusal;
    }

    ChunkPos minChunk = new ChunkPos(new BlockPos(box.minX(), box.minY(), box.minZ()));
    ChunkPos maxChunk = new ChunkPos(new BlockPos(box.maxX(), box.maxY(), box.maxZ()));
    long chunkCount = (long) (maxChunk.x - minChunk.x + 1) * (maxChunk.z - minChunk.z + 1);
    if (chunkCount <= CoopProtocol.MAX_LOADED_CHUNKS_PER_REQUEST) {
      ChunkPos.rangeClosed(minChunk, maxChunk)
          .forEach(
              chunkPos -> {
                level.getChunkSource().addRegionTicket(AREA_LOADING_TICKET, chunkPos, 1, chunkPos);
                level.getChunk(chunkPos.x, chunkPos.z);
              });
    }

    return areaRefusal(level, box);
  }

  private static CoopRefusal boundsRefusal(ServerLevel level, BoundingBox box) {
    if (level.isOutsideBuildHeight(box.minY()) || level.isOutsideBuildHeight(box.maxY())) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "The area lies outside the build height.");
    }

    WorldBorder border = level.getWorldBorder();
    if (!border.isWithinBounds(new BlockPos(box.minX(), box.minY(), box.minZ()))
        || !border.isWithinBounds(new BlockPos(box.maxX(), box.maxY(), box.maxZ()))) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "The area lies outside the world border.");
    }

    return null;
  }

  private static boolean containsOperatorBlock(
      StructureTemplate template, BlockPos origin, StructurePlaceSettings settings) {
    for (Block block : BuiltInRegistries.BLOCK) {
      if (isOperatorBlock(block.defaultBlockState())
          && !template.filterBlocks(origin, settings, block, false).isEmpty()) {
        return true;
      }
    }

    return false;
  }

  private static boolean isFixture(Entity entity) {
    return entity.getTags().contains(CoopSpawnRequest.FIXTURE_TAG);
  }

  private static int fixtureCount(ServerLevel level) {
    int count = 0;
    for (Entity entity : level.getAllEntities()) {
      if (isFixture(entity)) {
        count++;
      }
    }

    return count;
  }

  // Block#updateOrDestroy drops crops losing their support while the box is replaced, not before.
  private static void removeEntitiesLeftAfterPlacement(ServerLevel level, BoundingBox box) {
    for (Entity entity :
        level.getEntitiesOfClass(
            Entity.class,
            AABB.of(box),
            candidate -> !(candidate instanceof Player) && !isFixture(candidate))) {
      entity.discard();
    }
  }

  private static CoopRefusal notSummonable(CoopSpawnRequest request) {
    return refusal(
        ApiErrorCode.INVALID_PARAMS, "Entity type " + request.entityType() + " is not summonable.");
  }

  private static CoopRefusal refusal(ApiErrorCode code, String message) {
    return new CoopRefusal(code.name(), message);
  }

  private static CoopResponse clearInventory(ServerPlayer player, ServerLevel level) {
    player
        .getInventory()
        .clearOrCountMatchingItems(stack -> true, -1, player.inventoryMenu.getCraftSlots());
    player.containerMenu.broadcastChanges();
    player.inventoryMenu.slotsChanged(player.getInventory());
    return new CoopAcknowledgement(level.getGameTime());
  }

  private static CoopResponse setGameMode(
      ServerPlayer player, ServerLevel level, CoopGameModeRequest request) {
    player.setGameMode(GameType.byName(request.gameMode().wireName(), GameType.SURVIVAL));
    return new CoopAcknowledgement(level.getGameTime());
  }

  private static boolean isInteger(String value) {
    try {
      Integer.parseInt(value);
      return true;
    } catch (NumberFormatException e) {
      return false;
    }
  }

  private static CoopStructureAcknowledgement structureAcknowledgement(
      ServerLevel level, BoundingBox box) {
    return new CoopStructureAcknowledgement(
        level.getGameTime(),
        new BlockPositionSnapshot(box.minX(), box.minY(), box.minZ()),
        new BlockPositionSnapshot(box.maxX(), box.maxY(), box.maxZ()));
  }

  @Override
  public boolean onlineMode() {
    return this.server.usesAuthentication();
  }

  @Override
  public boolean isHost(UUID player) {
    ServerPlayer serverPlayer = this.server.getPlayerList().getPlayer(player);
    return serverPlayer != null && this.server.isSingleplayerOwner(serverPlayer.getGameProfile());
  }

  @Override
  public CoopResponse apply(UUID player, CoopRequest request) {
    ServerPlayer serverPlayer = this.server.getPlayerList().getPlayer(player);
    if (serverPlayer == null) {
      return refusal(ApiErrorCode.CAPABILITY_UNAVAILABLE, "The player left this server.");
    }

    ServerLevel level = serverPlayer.serverLevel();
    return switch (request.type()) {
      case TELEPORT -> this.teleport(serverPlayer, level, (CoopTeleportRequest) request);
      case GIVE -> this.give(serverPlayer, level, (CoopGiveRequest) request);
      case TIME -> this.setDayTime((CoopTimeRequest) request);
      case PLAYER_STATE -> snapshot(serverPlayer, level);
      case FILL -> this.fill(serverPlayer, level, (CoopFillRequest) request);
      case SPAWN -> this.spawn(serverPlayer, level, (CoopSpawnRequest) request);
      case REMOVE -> this.remove((CoopRemoveRequest) request);
      case STRUCTURE -> this.placeStructure(serverPlayer, level, (CoopStructureRequest) request);
      case STRUCTURE_SAVE ->
          this.saveStructure(serverPlayer, level, (CoopStructureSaveRequest) request);
      case INVENTORY_CLEAR -> clearInventory(serverPlayer, level);
      case GAME_RULES -> this.setGameRules((CoopGameRulesRequest) request);
      case GAME_MODE -> setGameMode(serverPlayer, level, (CoopGameModeRequest) request);
    };
  }

  private CoopResponse setGameRules(CoopGameRulesRequest request) {
    Map<String, GameRuleSetter> setters = this.gameRuleSetters();
    for (Map.Entry<String, String> gameRule : request.gameRules().entrySet()) {
      GameRuleSetter setter = setters.get(gameRule.getKey());
      if (setter == null) {
        return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown game rule " + gameRule.getKey() + ".");
      }

      if (!setter.accepts().test(gameRule.getValue())) {
        return refusal(
            ApiErrorCode.INVALID_PARAMS,
            "Game rule " + gameRule.getKey() + " must be " + setter.expectation() + ".");
      }
    }

    Map<String, String> previousGameRules = new LinkedHashMap<>();
    for (Map.Entry<String, String> gameRule : request.gameRules().entrySet()) {
      GameRuleSetter setter = setters.get(gameRule.getKey());
      previousGameRules.put(gameRule.getKey(), setter.current().get());
      setter.apply().accept(gameRule.getValue());
    }

    return new CoopGameRulesAcknowledgement(
        this.server.overworld().getGameTime(), previousGameRules);
  }

  private Map<String, GameRuleSetter> gameRuleSetters() {
    MinecraftServer minecraftServer = this.server;
    GameRules gameRules = minecraftServer.getGameRules();
    Map<String, GameRuleSetter> setters = new HashMap<>();
    GameRules.visitGameRuleTypes(
        new GameRules.GameRuleTypeVisitor() {
          @Override
          public void visitBoolean(
              GameRules.Key<GameRules.BooleanValue> key,
              GameRules.Type<GameRules.BooleanValue> type) {
            GameRules.BooleanValue rule = gameRules.getRule(key);
            setters.put(
                key.getId(),
                new GameRuleSetter(
                    "true or false",
                    value -> value.equals("true") || value.equals("false"),
                    rule::serialize,
                    value -> rule.set(Boolean.parseBoolean(value), minecraftServer)));
          }

          @Override
          public void visitInteger(
              GameRules.Key<GameRules.IntegerValue> key,
              GameRules.Type<GameRules.IntegerValue> type) {
            GameRules.IntegerValue rule = gameRules.getRule(key);
            setters.put(
                key.getId(),
                new GameRuleSetter(
                    "a whole number",
                    MinecraftCoopServerBridge::isInteger,
                    rule::serialize,
                    value -> rule.set(Integer.parseInt(value), minecraftServer)));
          }
        });
    return setters;
  }

  private record GameRuleSetter(
      String expectation,
      Predicate<String> accepts,
      Supplier<String> current,
      Consumer<String> apply) {}

  private CoopResponse teleport(
      ServerPlayer player, ServerLevel level, CoopTeleportRequest request) {
    if (!level.getWorldBorder().isWithinBounds(request.x(), request.z())) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "The target lies outside the world border.");
    }

    player.connection.teleport(
        request.x(), request.y(), request.z(), player.getYRot(), player.getXRot());
    return new CoopAcknowledgement(level.getGameTime());
  }

  private CoopResponse give(ServerPlayer player, ServerLevel level, CoopGiveRequest request) {
    ItemParser.ItemResult parsed;
    try {
      StringReader reader = new StringReader(request.itemId());
      parsed = ItemParser.parseForItem(BuiltInRegistries.ITEM.asLookup(), reader);
      if (reader.canRead()) {
        return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown item " + request.itemId() + ".");
      }
    } catch (CommandSyntaxException e) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown item " + request.itemId() + ".");
    }

    Item item = parsed.item().value();
    if ((isOperatorItem(item) || parsed.nbt() != null) && !this.mayUseOperatorContent(player)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Item " + request.itemId() + " is reserved for operators.");
    }

    ItemStack stack = new ItemStack(item, request.count());
    if (parsed.nbt() != null) {
      stack.setTag(parsed.nbt().copy());
    }

    if (request.slot() != CoopGiveRequest.ANY_SLOT) {
      player.getInventory().setItem(request.slot(), stack);
    } else if (!player.getInventory().add(stack) && !stack.isEmpty()) {
      player.drop(stack, false);
    }

    return new CoopAcknowledgement(level.getGameTime());
  }

  // DerivedLevelData.setDayTime of the Nether and the End is a no-op.
  private CoopResponse setDayTime(CoopTimeRequest request) {
    ServerLevel overworld = this.server.overworld();
    long previousDayTime = overworld.getDayTime();
    overworld.setDayTime(request.dayTime());
    this.server.forceTimeSynchronization();
    return new CoopTimeAcknowledgement(overworld.getGameTime(), previousDayTime);
  }

  private CoopResponse fill(ServerPlayer player, ServerLevel level, CoopFillRequest request) {
    BlockState state;
    try {
      state =
          BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), request.block(), false)
              .blockState();
    } catch (CommandSyntaxException e) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown block " + request.block() + ".");
    }

    if (isOperatorBlock(state) && !this.mayUseOperatorContent(player)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Block " + request.block() + " is reserved for operators.");
    }

    BoundingBox box =
        BoundingBox.fromCorners(blockPosition(request.from()), blockPosition(request.to()));
    CoopRefusal areaRefusal = loadedAreaRefusal(level, box);
    if (areaRefusal != null) {
      return areaRefusal;
    }

    // As vanilla FillCommand: containers are cleared so they drop nothing, neighbours update last.
    Iterable<BlockPos> positions =
        BlockPos.betweenClosed(
            box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    for (BlockPos position : positions) {
      Clearable.tryClear(level.getBlockEntity(position));
      level.setBlock(position, state, Block.UPDATE_CLIENTS);
    }
    for (BlockPos position : positions) {
      level.blockUpdated(position, state.getBlock());
    }
    removeEntitiesLeftAfterPlacement(level, box);

    return new CoopAcknowledgement(level.getGameTime());
  }

  private CoopResponse spawn(ServerPlayer player, ServerLevel level, CoopSpawnRequest request) {
    Optional<EntityType<?>> type =
        byId(request.entityType(), BuiltInRegistries.ENTITY_TYPE::getOptional);
    if (type.isEmpty() || !type.get().isEnabled(level.enabledFeatures())) {
      return refusal(
          ApiErrorCode.INVALID_PARAMS, "Unknown entity type " + request.entityType() + ".");
    }

    if (type.get() == EntityType.PLAYER || !type.get().canSummon()) {
      return notSummonable(request);
    }

    CompoundTag nbt = new CompoundTag();
    if (!request.nbt().isEmpty()) {
      if (!this.mayUseOperatorContent(player)) {
        return refusal(ApiErrorCode.POLICY_DENIED, "Entity NBT is reserved for operators.");
      }

      try {
        nbt = TagParser.parseTag(request.nbt());
      } catch (CommandSyntaxException e) {
        return refusal(ApiErrorCode.INVALID_PARAMS, "Invalid entity NBT: " + e.getMessage());
      }

      for (String key : REFUSED_NBT_KEYS) {
        if (nbt.contains(key)) {
          return refusal(
              ApiErrorCode.INVALID_PARAMS, key + " cannot be set on a spawned entity.");
        }
      }
    }

    CoopRefusal areaRefusal =
        areaRefusal(
            level, new BoundingBox(BlockPos.containing(request.x(), request.y(), request.z())));
    if (areaRefusal != null) {
      return areaRefusal;
    }

    if (fixtureCount(level) >= CoopSpawnRequest.MAX_FIXTURES_PER_LEVEL) {
      return refusal(
          ApiErrorCode.POLICY_DENIED,
          "This level already holds "
              + CoopSpawnRequest.MAX_FIXTURES_PER_LEVEL
              + " spawned entities, remove some first.");
    }

    Entity entity = type.get().create(level);
    if (entity == null) {
      return notSummonable(request);
    }

    if (entity.onlyOpCanSetNbt() && !this.mayUseOperatorContent(player)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED,
          "Entity type " + request.entityType() + " is reserved for operators.");
    }

    // As /summon with NBT: finalizeSpawn is skipped, so no random equipment, variant or rider.
    if (!nbt.isEmpty()) {
      entity.load(entity.saveWithoutId(new CompoundTag()).merge(nbt));
    }
    entity.moveTo(request.x(), request.y(), request.z(), request.yaw(), request.pitch());
    entity.setYHeadRot(request.yaw());
    entity.setYBodyRot(request.yaw());
    entity.addTag(CoopSpawnRequest.FIXTURE_TAG);
    if (entity instanceof Mob mob) {
      mob.setNoAi(request.noAi() || mob.isNoAi());
      mob.setPersistenceRequired();
    }

    if (!level.tryAddFreshEntityWithPassengers(entity)) {
      return refusal(ApiErrorCode.INTERNAL, "The entity could not be added to the level.");
    }

    return new CoopEntityAcknowledgement(level.getGameTime(), entity.getUUID());
  }

  private CoopResponse remove(CoopRemoveRequest request) {
    for (ServerLevel level : this.server.getAllLevels()) {
      Entity entity = level.getEntity(request.entity());
      if (entity == null) {
        continue;
      }

      if (!isFixture(entity) || entity instanceof Player) {
        return refusal(
            ApiErrorCode.POLICY_DENIED,
            "Only entities spawned by control.entity.spawn can be removed.");
      }

      entity.discard();
      return new CoopAcknowledgement(level.getGameTime());
    }

    return new CoopAcknowledgement(this.server.overworld().getGameTime());
  }

  private CoopResponse placeStructure(
      ServerPlayer player, ServerLevel level, CoopStructureRequest request) {
    Optional<StructureTemplate> template =
        byId(request.structure(), this.server.getStructureManager()::get);
    if (template.isEmpty()) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown structure " + request.structure() + ".");
    }

    Vec3i size = template.get().getSize();
    if ((long) size.getX() * size.getY() * size.getZ() > CoopProtocol.MAX_BLOCKS_PER_REQUEST) {
      return refusal(
          ApiErrorCode.INVALID_PARAMS,
          "The structure must hold at most " + CoopProtocol.MAX_BLOCKS_PER_REQUEST + " blocks.");
    }

    StructurePlaceSettings settings =
        new StructurePlaceSettings()
            .setRotation(Rotation.valueOf(request.rotation().name()))
            .setMirror(Mirror.valueOf(request.mirror().name()))
            .setIgnoreEntities(true);
    BlockPos origin = blockPosition(request.position());
    BoundingBox box = template.get().getBoundingBox(settings, origin);
    CoopRefusal areaRefusal = loadedAreaRefusal(level, box);
    if (areaRefusal != null) {
      return areaRefusal;
    }

    if (!this.mayUseOperatorContent(player)
        && containsOperatorBlock(template.get(), origin, settings)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED,
          "Structure " + request.structure() + " holds blocks reserved for operators.");
    }

    if (!template
        .get()
        .placeInWorld(level, origin, origin, settings, level.getRandom(), Block.UPDATE_CLIENTS)) {
      return refusal(
          ApiErrorCode.INVALID_PARAMS, "Structure " + request.structure() + " holds no blocks.");
    }
    removeEntitiesLeftAfterPlacement(level, box);

    return structureAcknowledgement(level, box);
  }

  private CoopResponse saveStructure(
      ServerPlayer player, ServerLevel level, CoopStructureSaveRequest request) {
    if (!this.server.isSingleplayerOwner(player.getGameProfile())) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Only the host of a singleplayer world can save structures.");
    }

    ResourceLocation id = ResourceLocation.tryParse(request.structure());
    if (id == null) {
      return refusal(
          ApiErrorCode.INVALID_PARAMS, "Invalid structure id " + request.structure() + ".");
    }

    BoundingBox box =
        BoundingBox.fromCorners(blockPosition(request.from()), blockPosition(request.to()));
    CoopRefusal areaRefusal = areaRefusal(level, box);
    if (areaRefusal != null) {
      return areaRefusal;
    }

    StructureTemplateManager structureManager = this.server.getStructureManager();
    try {
      structureManager
          .getOrCreate(id)
          .fillFromWorld(
              level,
              new BlockPos(box.minX(), box.minY(), box.minZ()),
              new Vec3i(box.getXSpan(), box.getYSpan(), box.getZSpan()),
              false,
              Blocks.STRUCTURE_VOID);
      if (!structureManager.save(id)) {
        return refusal(ApiErrorCode.INTERNAL, "Unable to write structure " + id + ".");
      }
    } catch (ResourceLocationException e) {
      return refusal(ApiErrorCode.INVALID_PARAMS, e.getMessage());
    }

    return structureAcknowledgement(level, box);
  }

  private boolean mayUseOperatorContent(ServerPlayer player) {
    return player.hasPermissions(OPERATOR_PERMISSION_LEVEL)
        || this.server.isSingleplayerOwner(player.getGameProfile());
  }
}
