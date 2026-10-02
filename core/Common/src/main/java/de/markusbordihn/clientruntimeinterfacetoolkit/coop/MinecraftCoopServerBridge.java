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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;

public final class MinecraftCoopServerBridge implements CoopServerBridge {

  private static final Set<Item> OPERATOR_ITEMS =
      Set.of(Items.DEBUG_STICK, Items.COMMAND_BLOCK_MINECART, Items.STRUCTURE_VOID);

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
            && blockItem
                    .getBlock()
                    .defaultBlockState()
                    .getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                < 0);
  }

  private static CoopRefusal refusal(ApiErrorCode code, String message) {
    return new CoopRefusal(code.name(), message);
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

    ServerLevel level = this.server.getLevel(serverPlayer.level().dimension());
    if (level == null) {
      return refusal(ApiErrorCode.CAPABILITY_UNAVAILABLE, "The player is between dimensions.");
    }

    if (request instanceof CoopTeleportRequest teleport) {
      return this.teleport(serverPlayer, level, teleport);
    }
    if (request instanceof CoopGiveRequest give) {
      return this.give(serverPlayer, level, give);
    }
    if (request instanceof CoopTimeRequest time) {
      return this.setDayTime(time);
    }

    return snapshot(serverPlayer, level);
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
    Identifier itemId = Identifier.tryParse(request.itemId());
    Optional<Item> item =
        itemId == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(itemId);
    if (item.isEmpty()) {
      return refusal(ApiErrorCode.INVALID_PARAMS, "Unknown item " + request.itemId() + ".");
    }
    if (isOperatorItem(item.get())
        && !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
        && !this.server.isSingleplayerOwner(player.nameAndId())) {
      return refusal(
          ApiErrorCode.POLICY_DENIED, "Item " + request.itemId() + " is reserved for operators.");
    }

    ItemStack stack = new ItemStack(item.get(), request.count());
    if (!player.getInventory().add(stack) && !stack.isEmpty()) {
      player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    return new CoopAcknowledgement(level.getGameTime());
  }

  private CoopResponse setDayTime(CoopTimeRequest request) {
    ServerLevel overworld = this.server.overworld();
    overworld
        .clockManager()
        .setTotalTicks(
            overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD), request.dayTime());
    return new CoopAcknowledgement(overworld.getGameTime());
  }
}
