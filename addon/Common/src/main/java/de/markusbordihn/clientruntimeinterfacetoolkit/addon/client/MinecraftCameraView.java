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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.EntityHitResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MinecraftCameraView implements CameraView {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final AtomicReference<CameraPlacement> placement = new AtomicReference<>();
  private Marker viewpoint;
  private Entity replacedCameraEntity;
  private CameraType replacedCameraType;
  private float framePartialTick;
  private boolean swapped;

  private static boolean isLoaded(ClientLevel level, CameraPlacement placement) {
    return level
        .getChunkSource()
        .hasChunk(
            SectionPos.blockToSectionCoord(placement.eyeX()),
            SectionPos.blockToSectionCoord(placement.eyeZ()));
  }

  @Override
  public void detachOnClientThread(CameraPlacement placement) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level == null || minecraft.player == null) {
      throw new IllegalStateException("No world is loaded.");
    }

    if (!isLoaded(minecraft.level, placement)) {
      throw new InvalidParameterException("The position is outside the loaded chunks.");
    }

    this.placement.set(placement);
  }

  @Override
  public void release() {
    this.placement.set(null);
  }

  @Override
  public CameraPlacement placement() {
    return this.placement.get();
  }

  // Minecraft 1.21.11 dropped GameRenderer.setRenderHand, so each loader cancels the hand
  // rendering while this returns true.
  public boolean hidesHand() {
    return this.swapped;
  }

  @Override
  public void renderFrameStarting(float partialTick) {
    CameraPlacement current = this.placement.get();
    if (current == null) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    LocalPlayer player = minecraft.player;
    if (level == null
        || player == null
        || minecraft.getCameraEntity() != player
        || !isLoaded(level, current)) {
      if (this.placement.compareAndSet(current, null)) {
        log.info("Returned the view to the player, its world or chunk is gone.");
      }
      return;
    }

    Marker marker = this.viewpointIn(level);
    marker.snapTo(
        current.eyeX(),
        current.eyeY() - player.getEyeHeight(),
        current.eyeZ(),
        current.yawDegrees(),
        current.pitchDegrees());

    this.replacedCameraType = minecraft.options.getCameraType();
    minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    this.replacedCameraEntity = minecraft.getCameraEntity();
    minecraft.setCameraEntity(marker);
    this.framePartialTick = partialTick;
    this.swapped = true;
  }

  @Override
  public void renderFrameEnded() {
    if (!this.swapped) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    minecraft.setCameraEntity(this.replacedCameraEntity);
    minecraft.options.setCameraType(this.replacedCameraType);
    this.pickFromPlayer(minecraft);
    this.replacedCameraEntity = null;
    this.replacedCameraType = null;
    this.swapped = false;
  }

  // 26.1 made Minecraft.pick private; this repeats it, as the frame picked from the viewpoint.
  private void pickFromPlayer(Minecraft minecraft) {
    if (minecraft.level == null
        || minecraft.player == null
        || minecraft.getCameraEntity() == null) {
      return;
    }

    minecraft.hitResult =
        minecraft.player.raycastHitResult(this.framePartialTick, minecraft.getCameraEntity());
    minecraft.crosshairPickEntity =
        minecraft.hitResult instanceof EntityHitResult entityHitResult
            ? entityHitResult.getEntity()
            : null;
  }

  private Marker viewpointIn(ClientLevel level) {
    if (this.viewpoint == null || this.viewpoint.level() != level) {
      this.viewpoint = new Marker(EntityTypes.MARKER, level);
    }

    return this.viewpoint;
  }
}
