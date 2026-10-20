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

import com.mojang.blaze3d.vertex.PoseStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraShot;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MinecraftCameraView implements CameraView {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final AtomicReference<CameraShot> shot = new AtomicReference<>();
  private Marker viewpoint;
  private Entity replacedCameraEntity;
  private CameraType replacedCameraType;
  private float framePartialTick;
  private boolean frameShowsPlayer;
  private boolean swapped;

  private static boolean isLoaded(ClientLevel level, double x, double z) {
    return level
        .getChunkSource()
        .hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
  }

  private static String lossOf(Minecraft minecraft, CameraPlacement placement) {
    if (minecraft.level == null || minecraft.player == null) {
      return "The world was left.";
    }

    if (minecraft.getCameraEntity() != minecraft.player) {
      return "Something else took over the view.";
    }

    if (!isLoaded(minecraft.level, placement.eyeX(), placement.eyeZ())) {
      return "The chunk at the view was unloaded.";
    }

    return null;
  }

  @Override
  public void showOnClientThread(CameraShot shot, List<PositionSnapshot> requiredPositions) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level == null || minecraft.player == null) {
      throw new IllegalStateException("No world is loaded.");
    }

    for (PositionSnapshot position : requiredPositions) {
      if (!isLoaded(minecraft.level, position.x(), position.z())) {
        throw new InvalidParameterException(
            "The position "
                + position.x()
                + ", "
                + position.y()
                + ", "
                + position.z()
                + " is outside the loaded chunks.");
      }
    }

    this.shot.set(shot);
  }

  @Override
  public void release() {
    this.shot.set(null);
  }

  @Override
  public CameraShot shot() {
    return this.shot.get();
  }

  @Override
  public boolean isWorldTicking() {
    Minecraft minecraft = Minecraft.getInstance();
    return minecraft.level != null && !minecraft.isPaused();
  }

  @Override
  public CameraKeyframe captureOnClientThread() {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) {
      throw new IllegalStateException("No world is loaded.");
    }

    Vec3 eye = player.getEyePosition();
    return new CameraKeyframe(
        new PositionSnapshot(eye.x, eye.y, eye.z), player.getYRot(), player.getXRot());
  }

  @Override
  public void renderFrameStarting(float partialTick) {
    CameraShot current = this.shot.get();
    if (current == null) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    CameraPlacement placement = current.placementAt(partialTick);
    String loss = lossOf(minecraft, placement);
    if (loss != null) {
      if (this.shot.compareAndSet(current, null)) {
        current.lost(loss);
        log.info("Returned the view to the player: {}", loss);
      }
      return;
    }

    Marker marker = this.viewpointIn(minecraft.level);
    marker.moveTo(
        placement.eyeX(),
        placement.eyeY() - minecraft.player.getEyeHeight(),
        placement.eyeZ(),
        placement.yawDegrees(),
        placement.pitchDegrees());

    this.replacedCameraType = minecraft.options.getCameraType();
    minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    minecraft.gameRenderer.setRenderHand(false);
    this.replacedCameraEntity = minecraft.cameraEntity;
    minecraft.cameraEntity = marker;
    this.framePartialTick = partialTick;
    this.frameShowsPlayer = current.showsPlayer();
    this.swapped = true;
  }

  @Override
  public void renderFrameEnded() {
    if (!this.swapped) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    minecraft.cameraEntity = this.replacedCameraEntity;
    minecraft.options.setCameraType(this.replacedCameraType);
    minecraft.gameRenderer.setRenderHand(true);
    minecraft.gameRenderer.pick(this.framePartialTick);
    this.replacedCameraEntity = null;
    this.replacedCameraType = null;
    this.swapped = false;
  }

  public boolean hidesFromView(Entity entity) {
    return this.swapped && !this.frameShowsPlayer && entity == Minecraft.getInstance().player;
  }

  public boolean hidesNameTagOf(Entity entity) {
    return this.swapped && entity == Minecraft.getInstance().player;
  }

  public void renderPlayerInView(PoseStack poseStack, Camera camera, float partialTick) {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    if (!this.swapped || !this.frameShowsPlayer || player == null || player.isSpectator()) {
      return;
    }

    Vec3 cameraPosition = camera.getPosition();
    EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
    boolean replacedHideGui = minecraft.options.hideGui;
    // The name tag check only skips the camera entity, which is the marker here, not the player.
    minecraft.options.hideGui = true;
    try {
      dispatcher.render(
          player,
          Mth.lerp((double) partialTick, player.xOld, player.getX()) - cameraPosition.x,
          Mth.lerp((double) partialTick, player.yOld, player.getY()) - cameraPosition.y,
          Mth.lerp((double) partialTick, player.zOld, player.getZ()) - cameraPosition.z,
          Mth.lerp(partialTick, player.yRotO, player.getYRot()),
          partialTick,
          poseStack,
          minecraft.renderBuffers().bufferSource(),
          dispatcher.getPackedLightCoords(player, partialTick));
    } finally {
      minecraft.options.hideGui = replacedHideGui;
    }
  }

  private Marker viewpointIn(ClientLevel level) {
    if (this.viewpoint == null || this.viewpoint.level() != level) {
      this.viewpoint = new Marker(EntityType.MARKER, level);
    }

    return this.viewpoint;
  }
}
