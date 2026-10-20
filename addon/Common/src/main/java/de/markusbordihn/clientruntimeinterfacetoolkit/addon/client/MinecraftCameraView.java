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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraShot;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MinecraftCameraView implements CameraView {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final AtomicReference<CameraShot> shot = new AtomicReference<>();
  private final boolean loaderExtractsLocalPlayer;
  private Marker viewpoint;
  private Entity replacedCameraEntity;
  private CameraType replacedCameraType;
  private EntityRenderState playerStateInView;
  private float framePartialTick;
  private boolean frameShowsPlayer;
  private boolean swapped;

  // Vanilla skips the local player unless it is the camera entity; NeoForge patches that.
  public MinecraftCameraView(boolean loaderExtractsLocalPlayer) {
    this.loaderExtractsLocalPlayer = loaderExtractsLocalPlayer;
  }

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

  // Minecraft 1.21.11 dropped GameRenderer.setRenderHand, so each loader cancels the hand
  // rendering while this returns true.
  public boolean hidesHand() {
    return this.swapped;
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
    marker.snapTo(
        placement.eyeX(),
        placement.eyeY() - minecraft.player.getEyeHeight(),
        placement.eyeZ(),
        placement.yawDegrees(),
        placement.pitchDegrees());

    this.replacedCameraType = minecraft.options.getCameraType();
    minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    this.replacedCameraEntity = minecraft.getCameraEntity();
    minecraft.setCameraEntity(marker);
    this.framePartialTick = partialTick;
    this.frameShowsPlayer = current.showsPlayer();
    this.swapped = true;
  }

  // 26.2 clears the entity states when LevelExtractor.extract starts, so the player joins after it.
  public void levelExtracted() {
    if (this.swapped
        && this.frameShowsPlayer
        && !this.loaderExtractsLocalPlayer
        && this.playerStateInView == null) {
      this.addPlayerToView(Minecraft.getInstance(), this.framePartialTick);
    }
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
    if (this.playerStateInView != null) {
      List<EntityRenderState> entityStates =
          minecraft.gameRenderer.gameRenderState().levelRenderState.entityRenderStates;
      entityStates.remove(this.playerStateInView);
      this.playerStateInView = null;
    }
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

  public boolean hidesFromView(int entityId) {
    LocalPlayer player = Minecraft.getInstance().player;
    return this.swapped && !this.frameShowsPlayer && player != null && entityId == player.getId();
  }

  public boolean hidesNameTagOf(Entity entity) {
    return this.swapped && entity == Minecraft.getInstance().player;
  }

  private void addPlayerToView(Minecraft minecraft, float partialTick) {
    LocalPlayer player = minecraft.player;
    if (player.isSpectator()) {
      return;
    }

    EntityRenderState state =
        minecraft.getEntityRenderDispatcher().extractEntity(player, partialTick);
    state.nameTag = null;
    if (state instanceof AvatarRenderState avatarState) {
      avatarState.scoreText = null;
    }
    minecraft.gameRenderer.gameRenderState().levelRenderState.entityRenderStates.add(state);
    this.playerStateInView = state;
  }

  private Marker viewpointIn(ClientLevel level) {
    if (this.viewpoint == null || this.viewpoint.level() != level) {
      this.viewpoint = new Marker(EntityTypes.MARKER, level);
    }

    return this.viewpoint;
  }
}
