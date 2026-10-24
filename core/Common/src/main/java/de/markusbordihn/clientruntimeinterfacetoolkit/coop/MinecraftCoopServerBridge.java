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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.IdentifierException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;

public final class MinecraftCoopServerBridge implements CoopServerBridge {

  private static final Set<Item> OPERATOR_ITEMS =
      Set.of(Items.DEBUG_STICK, Items.COMMAND_BLOCK_MINECART, Items.STRUCTURE_VOID);
  // Riders would skip the type check and the fixture tag, and a given UUID could clash.
  private static final Set<String> REFUSED_NBT_KEYS = Set.of("Passengers", "UUID");

  private final MinecraftServer server;

  public MinecraftCoopServerBridge(MinecraftServer server) {
    this.server = Objects.requireNonNull(server, "server");
  }

  private static CoopResponse snapshot(ServerPlayer player, ServerLevel level) {
    return new ServerPlayerSnapshot(
        level.dimension().identifier().toString(),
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

  private static <T> Optional<T> byId(String id, Function<Identifier, Optional<T>> lookup) {
    Identifier identifier = Identifier.tryParse(id);
    return identifier == null ? Optional.empty() : lookup.apply(identifier);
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

    ChunkPos minChunk = ChunkPos.containing(new BlockPos(box.minX(), box.minY(), box.minZ()));
    ChunkPos maxChunk = ChunkPos.containing(new BlockPos(box.maxX(), box.maxY(), box.maxZ()));
    long chunkCount = (long) (maxChunk.x() - minChunk.x() + 1) * (maxChunk.z() - minChunk.z() + 1);
    if (chunkCount <= CoopProtocol.MAX_LOADED_CHUNKS_PER_REQUEST) {
      ChunkPos.rangeClosed(minChunk, maxChunk)
          .forEach(
              chunkPos -> {
                // TicketType is a frozen registry since 1.21.5, so a vanilla type is used.
                level.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunkPos, 1);
                level.getChunk(chunkPos.x(), chunkPos.z());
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
    return entity.entityTags().contains(CoopSpawnRequest.FIXTURE_TAG);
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
        .clearOrCountMatchingItems(
            stack -> true, false, -1, player.inventoryMenu.getCraftSlots());
    player.containerMenu.broadcastChanges();
    player.inventoryMenu.slotsChanged(player.getInventory());
    return new CoopAcknowledgement(level.getGameTime());
  }

  private static CoopResponse setGameMode(
      ServerPlayer player, ServerLevel level, CoopGameModeRequest request) {
    player.setGameMode(GameType.byName(request.gameMode().wireName(), GameType.SURVIVAL));
    return new CoopAcknowledgement(level.getGameTime());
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
    return serverPlayer != null && this.server.isSingleplayerOwner(serverPlayer.nameAndId());
  }

  @Override
  public CoopResponse apply(UUID player, CoopRequest request) {
    ServerPlayer serverPlayer = this.server.getPlayerList().getPlayer(player);
    if (serverPlayer == null) {
      return refusal(ApiErrorCode.CAPABILITY_UNAVAILABLE, "The player left this server.");
    }

    ServerLevel level = serverPlayer.level();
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
    GameRules gameRules = this.server.getGameRules();
    Set<GameRule<?>> availableRules = gameRules.availableRules().collect(Collectors.toSet());
    Map<String, GameRuleChange<?>> changes = new LinkedHashMap<>();
    for (Map.Entry<String, String> gameRule : request.gameRules().entrySet()) {
      Identifier ruleId = Identifier.tryParse(gameRule.getKey());
      GameRule<?> rule = ruleId == null ? null : BuiltInRegistries.GAME_RULE.getValue(ruleId);
      if (rule == null || !availableRules.contains(rule)) {
        return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown game rule " + gameRule.getKey() + ".");
      }

      Optional<? extends GameRuleChange<?>> change = GameRuleChange.parse(rule, gameRule.getValue());
      if (change.isEmpty()) {
        return refusal(
            ApiErrorCode.INVALID_PARAMS,
            "Game rule " + gameRule.getKey() + " must be " + expectationOf(rule) + ".");
      }

      changes.put(gameRule.getKey(), change.get());
    }

    Map<String, String> previousGameRules = new LinkedHashMap<>();
    for (Map.Entry<String, GameRuleChange<?>> change : changes.entrySet()) {
      previousGameRules.put(change.getKey(), change.getValue().apply(gameRules, this.server));
    }

    return new CoopGameRulesAcknowledgement(
        this.server.overworld().getGameTime(), previousGameRules);
  }

  private static String expectationOf(GameRule<?> rule) {
    return rule.gameRuleType() == GameRuleType.BOOL
        ? "true or false"
        : "a whole number in its allowed range";
  }

  private record GameRuleChange<T>(GameRule<T> rule, T value) {

    private static <T> Optional<GameRuleChange<T>> parse(GameRule<T> rule, String value) {
      return rule.deserialize(value).result().map(parsed -> new GameRuleChange<>(rule, parsed));
    }

    private String apply(GameRules gameRules, MinecraftServer server) {
      String previousValue = this.rule.serialize(gameRules.get(this.rule));
      gameRules.set(this.rule, this.value, server);
      return previousValue;
    }
  }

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
    ItemInput parsed;
    try {
      StringReader reader = new StringReader(request.itemId());
      parsed = new ItemParser(this.server.registryAccess()).parse(reader);
      if (reader.canRead()) {
        return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown item " + request.itemId() + ".");
      }
    } catch (CommandSyntaxException e) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown item " + request.itemId() + ".");
    }

    Item item = parsed.item().value();
    if ((isOperatorItem(item) || !parsed.components().isEmpty())
        && !this.mayUseOperatorContent(player)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Item " + request.itemId() + " is reserved for operators.");
    }

    ItemStack stack = new ItemStack(item, request.count());
    stack.applyComponents(parsed.components());

    if (request.slot() != CoopGiveRequest.ANY_SLOT) {
      player.getInventory().setItem(request.slot(), stack);
    } else if (!player.getInventory().add(stack) && !stack.isEmpty()) {
      player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    return new CoopAcknowledgement(level.getGameTime());
  }

  private CoopResponse setDayTime(CoopTimeRequest request) {
    ServerLevel overworld = this.server.overworld();
    long previousDayTime = overworld.getOverworldClockTime();
    overworld
        .clockManager()
        .setTotalTicks(
            overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD), request.dayTime());
    return new CoopTimeAcknowledgement(overworld.getGameTime(), previousDayTime);
  }

  private CoopResponse fill(ServerPlayer player, ServerLevel level, CoopFillRequest request) {
    BlockState state;
    try {
      state =
          BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, request.block(), false)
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

    // As vanilla FillCommand: containers drop nothing, neighbours update last.
    Iterable<BlockPos> positions =
        BlockPos.betweenClosed(
            box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    for (BlockPos position : positions) {
      level.setBlock(
          position, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
    }
    for (BlockPos position : positions) {
      level.updateNeighborsAt(position, state.getBlock());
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

    if (type.get() == EntityTypes.PLAYER || !type.get().canSummon()) {
      return notSummonable(request);
    }

    CompoundTag nbt = new CompoundTag();
    if (!request.nbt().isEmpty()) {
      if (!this.mayUseOperatorContent(player)) {
        return refusal(ApiErrorCode.POLICY_DENIED, "Entity NBT is reserved for operators.");
      }

      try {
        nbt = TagParser.parseCompoundFully(request.nbt());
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

    if (type.get().onlyOpCanSetNbt() && !this.mayUseOperatorContent(player)) {
      return refusal(
          ApiErrorCode.POLICY_DENIED,
          "Entity type " + request.entityType() + " is reserved for operators.");
    }

    // As /summon: finalizeSpawn is skipped, so no random equipment, variant or rider.
    Entity entity =
        EntityType.loadEntityRecursive(
            type.get(), nbt, level, EntitySpawnReason.COMMAND, EntityProcessor.NOP);
    if (entity == null) {
      return notSummonable(request);
    }

    entity.snapTo(request.x(), request.y(), request.z(), request.yaw(), request.pitch());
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
        byId(request.structure(), this.server.getStructureTemplateManager()::get);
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
    if (!this.server.isSingleplayerOwner(player.nameAndId())) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Only the host of a singleplayer world can save structures.");
    }

    Identifier id = Identifier.tryParse(request.structure());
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

    StructureTemplateManager structureManager = this.server.getStructureTemplateManager();
    try {
      structureManager
          .getOrCreate(id)
          .fillFromWorld(
              level,
              new BlockPos(box.minX(), box.minY(), box.minZ()),
              new Vec3i(box.getXSpan(), box.getYSpan(), box.getZSpan()),
              false,
              List.of(Blocks.STRUCTURE_VOID));
      if (!structureManager.save(id)) {
        return refusal(ApiErrorCode.INTERNAL, "Unable to write structure " + id + ".");
      }
    } catch (IdentifierException e) {
      return refusal(ApiErrorCode.INVALID_PARAMS, e.getMessage());
    }

    return structureAcknowledgement(level, box);
  }

  private boolean mayUseOperatorContent(ServerPlayer player) {
    return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
        || this.server.isSingleplayerOwner(player.nameAndId());
  }
}
