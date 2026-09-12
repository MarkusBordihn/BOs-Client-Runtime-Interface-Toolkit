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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.MovementSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarCapture;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class LocalStateCapture {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final String TEXTURES_PROPERTY = "textures";
  private static final int MEASURED_TICKS = 100;

  private static int measuredTicks;
  private static long measuredNanos;
  private static long slowestNanos;

  private LocalStateCapture() {}

  public static RuntimeSnapshot captureSnapshot() {
    long startedAt = System.nanoTime();
    RuntimeSnapshot snapshot = capture();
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

  private static RuntimeSnapshot capture() {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    ClientLevel level = minecraft.level;
    if (player == null || level == null) {
      return RuntimeSnapshot.captured(
          ClientConnectionMode.current(),
          null,
          null,
          null,
          ScreenStateCapture.captureScreen(minecraft),
          ScreenStateCapture.captureWindow(minecraft),
          ScreenStateCapture.captureCursor(minecraft));
    }

    return RuntimeSnapshot.captured(
        ClientConnectionMode.current(),
        level.getGameTime(),
        capturePlayer(player, level, minecraft.gameMode),
        HotbarCapture.capture(player.getInventory()),
        ScreenStateCapture.captureScreen(minecraft),
        ScreenStateCapture.captureWindow(minecraft),
        ScreenStateCapture.captureCursor(minecraft));
  }

  private static PlayerSnapshot capturePlayer(
      LocalPlayer player, ClientLevel level, MultiPlayerGameMode gameMode) {
    Vec3 deltaMovement = player.getDeltaMovement();
    return new PlayerSnapshot(
        new PositionSnapshot(player.getX(), player.getY(), player.getZ()),
        new RotationSnapshot(player.getYRot(), player.getXRot()),
        new VitalsSnapshot(
            player.getHealth(),
            player.getMaxHealth(),
            player.getAbsorptionAmount(),
            player.getFoodData().getFoodLevel(),
            player.getArmorValue()),
        new MovementSnapshot(
            MovementSnapshot.isMoving(deltaMovement.x, deltaMovement.y, deltaMovement.z),
            player.isSprinting(),
            player.isShiftKeyDown(),
            player.isSwimming(),
            player.onGround()),
        level.dimension().location().toString(),
        gameMode(gameMode));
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

    Collection<Property> textures = playerInfo.getProfile().getProperties().get(TEXTURES_PROPERTY);
    if (textures.isEmpty()) {
      return null;
    }

    return textures.iterator().next().getValue();
  }

  private static void logCaptureCost(long durationNanos) {
    if (measuredTicks >= MEASURED_TICKS) {
      return;
    }

    measuredTicks++;
    measuredNanos += durationNanos;
    slowestNanos = Math.max(slowestNanos, durationNanos);
    log.debug("Captured the local player state in {} ns.", durationNanos);

    if (measuredTicks == MEASURED_TICKS) {
      log.info(
          "Captured the local player state over {} ticks, {} ns on average and {} ns at worst.",
          MEASURED_TICKS,
          measuredNanos / MEASURED_TICKS,
          slowestNanos);
    }
  }
}
