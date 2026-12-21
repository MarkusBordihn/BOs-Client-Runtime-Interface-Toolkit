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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import com.mojang.authlib.properties.Property;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EffectSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.MovementSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerPose;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ShoulderEntitiesSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarCapture;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryCapture;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetCapture;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldCapture;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class LocalStateCapture {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final String TEXTURES_PROPERTY = "textures";
  private static final int WARMUP_TICKS = 100;
  private static final int MEASURED_TICKS = 100;
  private static final float FULLY_VISIBLE = 1.0F;
  private static final InventoryCapture inventoryCapture = new InventoryCapture();

  private static final long[] measuredNanos = new long[MEASURED_TICKS];

  private static int capturedTicks;
  private static IntegratedServer levelIdServer;
  private static String levelId;

  private LocalStateCapture() {}

  public static RuntimeSnapshot captureSnapshot(CaptureDemand demand) {
    long startedAt = System.nanoTime();
    RuntimeSnapshot snapshot = capture(demand);
    logCaptureCost(System.nanoTime() - startedAt);
    return snapshot;
  }

  public static ProfileSource captureProfileSource() {
    Minecraft minecraft = Minecraft.getInstance();
    User user = minecraft.getUser();
    if (user == null) {
      return null;
    }

    return new ProfileSource(user.getName(), user.getProfileId(), texturesProperty(user));
  }

  private static RuntimeSnapshot capture(CaptureDemand demand) {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    ClientLevel level = minecraft.level;
    ClientPacketListener connection = minecraft.getConnection();
    // ServerGamePacketListenerImpl drops input until ClientPacketListener.hasClientLoaded holds.
    if (player == null || level == null || connection == null || !connection.hasClientLoaded()) {
      return RuntimeSnapshot.captured(
              ClientConnectionMode.current(),
              null,
              null,
              null,
              ScreenStateCapture.captureScreen(minecraft),
              ScreenStateCapture.captureWindow(minecraft),
              ScreenStateCapture.captureCursor(minecraft))
          .withPresentation(ScreenStateCapture.capturePresentation(minecraft));
    }

    return RuntimeSnapshot.captured(
            ClientConnectionMode.current(),
            level.getGameTime(),
            capturePlayer(player, level, minecraft.gameMode, minecraft.getSingleplayerServer()),
            HotbarCapture.capture(player.getInventory()),
            ScreenStateCapture.captureScreen(minecraft),
            ScreenStateCapture.captureWindow(minecraft),
            ScreenStateCapture.captureCursor(minecraft))
        .withPresentation(ScreenStateCapture.capturePresentation(minecraft))
        .withWorldState(
            captureInventory(demand, player),
            TargetCapture.capture(
                level,
                minecraft.hitResult,
                player.getEyePosition(),
                minecraft.gameMode == null
                    ? TargetSnapshot.Block.NOT_DESTROYING
                    : minecraft.gameMode.getDestroyStage()),
            WorldCapture.capture(
                level, levelIdOf(minecraft), chunksRendered(minecraft, level, player)));
  }

  // LevelRenderer.hasRenderedAllSections only checks for an empty build queue, which already holds
  // after a teleport before the new chunks arrive, and entities in an unbuilt section stay hidden.
  private static boolean chunksRendered(
      Minecraft minecraft, ClientLevel level, LocalPlayer player) {
    LevelRenderer levelRenderer = minecraft.levelRenderer;
    if (!levelRenderer.hasRenderedAllSections()) {
      return false;
    }

    BlockPos playerPosition = player.blockPosition();
    if (level.isOutsideBuildHeight(playerPosition)) {
      return true;
    }

    ViewArea viewArea = levelRenderer.viewArea();
    if (viewArea == null) {
      return false;
    }

    SectionRenderDispatcher.RenderSection playerSection =
        viewArea.getRenderSectionAt(playerPosition);
    long fadeInMillis = Util.toMillis(minecraft.options.chunkSectionFadeInTime().get());
    return playerSection != null
        && playerSection.getSectionMesh() != CompiledSectionMesh.UNCOMPILED
        && playerSection.getVisibility(Util.getMillis(), fadeInMillis) >= FULLY_VISIBLE;
  }

  private static String levelIdOf(Minecraft minecraft) {
    IntegratedServer server = minecraft.getSingleplayerServer();
    if (server == null) {
      levelIdServer = null;
      return null;
    }

    if (server != levelIdServer) {
      levelIdServer = server;
      levelId = server.getWorldPath(LevelResource.ROOT).normalize().getFileName().toString();
    }
    return levelId;
  }

  private static InventorySnapshot captureInventory(CaptureDemand demand, LocalPlayer player) {
    if (!demand.inventory()) {
      return null;
    }

    return inventoryCapture.capture(player.getInventory(), player.containerMenu.getCarried());
  }

  private static PlayerSnapshot capturePlayer(
      LocalPlayer player,
      ClientLevel level,
      MultiPlayerGameMode gameMode,
      IntegratedServer server) {
    Vec3 deltaMovement = player.getDeltaMovement();
    return new PlayerSnapshot(
        new PositionSnapshot(player.getX(), player.getY(), player.getZ()),
        new RotationSnapshot(player.getYRot(), player.getXRot()),
        new VitalsSnapshot(
            player.getHealth(),
            player.getMaxHealth(),
            player.getAbsorptionAmount(),
            player.getFoodData().getFoodLevel(),
            player.getArmorValue(),
            player.getAirSupply(),
            player.getMaxAirSupply()),
        new MovementSnapshot(
            MovementSnapshot.isMoving(deltaMovement.x, deltaMovement.y, deltaMovement.z),
            player.isSprinting(),
            player.isShiftKeyDown(),
            player.isSwimming(),
            player.onGround(),
            player.getAbilities().flying,
            player.isInWater(),
            player.onClimbable(),
            pose(player.getPose())),
        level.dimension().identifier().toString(),
        gameMode(gameMode),
        player.isOnFire(),
        effectsOf(player),
        captureShoulderEntities(player, server));
  }

  // Minecraft 1.21.11 sends the client only the variant of a shoulder parrot, no other entity.
  private static ShoulderEntitiesSnapshot captureShoulderEntities(
      LocalPlayer player, IntegratedServer server) {
    if (server != null) {
      ServerPlayer serverPlayer = server.getPlayerList().getPlayer(player.getUUID());
      if (serverPlayer != null) {
        return new ShoulderEntitiesSnapshot(
            shoulderEntityType(serverPlayer.getShoulderEntityLeft()),
            shoulderEntityType(serverPlayer.getShoulderEntityRight()));
      }
    }

    return new ShoulderEntitiesSnapshot(
        shoulderEntityType(player.getShoulderParrotLeft()),
        shoulderEntityType(player.getShoulderParrotRight()));
  }

  private static List<EffectSnapshot> effectsOf(LocalPlayer player) {
    if (player.getActiveEffects().isEmpty()) {
      return List.of();
    }

    return player.getActiveEffects().stream()
        .map(
            effect ->
                new EffectSnapshot(
                    BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value()).toString(),
                    effect.getAmplifier(),
                    effect.getDuration()))
        .sorted(Comparator.comparing(EffectSnapshot::id))
        .toList();
  }

  private static String shoulderEntityType(CompoundTag shoulderEntity) {
    String type = shoulderEntity.getStringOr(Entity.TAG_ID, "");
    return type.isEmpty() ? null : type;
  }

  private static String shoulderEntityType(Optional<Parrot.Variant> shoulderParrot) {
    return shoulderParrot.isPresent()
        ? BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.PARROT).toString()
        : null;
  }

  private static PlayerPose pose(Pose pose) {
    return switch (pose) {
      case CROUCHING -> PlayerPose.CROUCHING;
      case SWIMMING -> PlayerPose.SWIMMING;
      case FALL_FLYING -> PlayerPose.FALL_FLYING;
      case SPIN_ATTACK -> PlayerPose.SPIN_ATTACK;
      case SLEEPING -> PlayerPose.SLEEPING;
      case DYING -> PlayerPose.DYING;
      default -> PlayerPose.STANDING;
    };
  }

  private static GameMode gameMode(MultiPlayerGameMode gameMode) {
    if (gameMode == null) {
      return null;
    }

    return switch (gameMode.getPlayerMode()) {
      case SURVIVAL -> GameMode.SURVIVAL;
      case CREATIVE -> GameMode.CREATIVE;
      case ADVENTURE -> GameMode.ADVENTURE;
      case SPECTATOR -> GameMode.SPECTATOR;
    };
  }

  private static String texturesProperty(User user) {
    ClientPacketListener connection = Minecraft.getInstance().getConnection();
    if (connection == null) {
      return null;
    }

    UUID profileId = user.getProfileId();
    if (profileId == null) {
      return null;
    }

    PlayerInfo playerInfo = connection.getPlayerInfo(profileId);
    if (playerInfo == null) {
      return null;
    }

    Collection<Property> textures = playerInfo.getProfile().properties().get(TEXTURES_PROPERTY);
    if (textures.isEmpty()) {
      return null;
    }

    return textures.iterator().next().value();
  }

  // The first captures of a demanded section load and compile its capture classes, which costs
  // milliseconds once. Counting them would report the warm up rather than the per tick cost.
  private static void logCaptureCost(long durationNanos) {
    if (capturedTicks >= WARMUP_TICKS + MEASURED_TICKS) {
      return;
    }

    capturedTicks++;
    log.debug("Captured the local player state in {} ns.", durationNanos);
    if (capturedTicks <= WARMUP_TICKS) {
      return;
    }

    measuredNanos[capturedTicks - WARMUP_TICKS - 1] = durationNanos;

    if (capturedTicks == WARMUP_TICKS + MEASURED_TICKS) {
      long[] sorted = measuredNanos.clone();
      Arrays.sort(sorted);
      long total = 0;
      for (long sample : sorted) {
        total += sample;
      }

      log.info(
          "Captured the local player state over {} ticks after {} warm up ticks, {} ns as median,"
              + " {} ns on average and {} ns at worst.",
          MEASURED_TICKS,
          WARMUP_TICKS,
          sorted[MEASURED_TICKS / 2],
          total / MEASURED_TICKS,
          sorted[MEASURED_TICKS - 1]);
    }
  }
}
