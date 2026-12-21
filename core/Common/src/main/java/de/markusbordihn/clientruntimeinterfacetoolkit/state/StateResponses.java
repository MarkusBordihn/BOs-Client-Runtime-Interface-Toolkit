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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapeTextureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CursorField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EffectField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EntityBoundsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.EntityField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.HotbarField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.InventoryField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemModelField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemModelResourceField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ItemStackField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.MovementField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PlayerField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.PresentationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ProfileField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RotationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ScreenField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ShoulderEntitiesField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.SkinTextureField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.TargetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.VitalsField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WindowField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WorldField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EffectSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityBoundsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.MovementSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PresentationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ShoulderEntitiesSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateResultKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class StateResponses {

  private StateResponses() {}

  public static JsonObject player(RuntimeSnapshot snapshot) {
    return section(StateSection.PLAYER, snapshot);
  }

  public static JsonObject hotbar(RuntimeSnapshot snapshot) {
    return section(StateSection.HOTBAR, snapshot);
  }

  public static JsonObject inventory(RuntimeSnapshot snapshot) {
    return section(StateSection.INVENTORY, snapshot);
  }

  public static JsonObject target(RuntimeSnapshot snapshot) {
    return section(StateSection.TARGET, snapshot);
  }

  public static JsonObject world(RuntimeSnapshot snapshot) {
    return section(StateSection.WORLD, snapshot);
  }

  public static JsonObject block(RuntimeSnapshot snapshot, BlockStateSnapshot block) {
    JsonObject result = envelope(snapshot, block.loaded());
    add(result, StateResultKey.BLOCK, describeBlockState(block));
    return result;
  }

  public static JsonObject entities(RuntimeSnapshot snapshot, EntityListSnapshot entities) {
    JsonObject result = envelope(snapshot, entities.worldLoaded());
    result.addProperty(ResponseField.TRUNCATED.wireName(), entities.truncated());
    JsonArray described = new JsonArray();
    for (EntitySnapshot entity : entities.entities()) {
      described.add(describeEntity(entity));
    }
    add(result, StateResultKey.ENTITIES, described);
    return result;
  }

  public static JsonObject itemModel(RuntimeSnapshot snapshot, ItemModelSnapshot itemModel) {
    JsonObject result = envelope(snapshot, true);
    JsonObject described = new JsonObject();
    described.addProperty(ItemModelField.ITEM.wireName(), itemModel.item());
    described.addProperty(ItemModelField.MISSING_MODEL.wireName(), itemModel.missingModel());
    described.add(ItemModelField.SPRITES.wireName(), describeResources(itemModel.sprites()));
    described.add(
        ItemModelField.PARTICLE.wireName(),
        itemModel.particle() == null ? JsonNull.INSTANCE : describeResource(itemModel.particle()));
    described.add(ItemModelField.SOURCES.wireName(), describeResources(itemModel.sources()));
    add(result, StateResultKey.ITEM_MODEL, described);
    return result;
  }

  public static JsonObject screen(RuntimeSnapshot snapshot) {
    return section(StateSection.SCREEN, snapshot);
  }

  public static JsonObject profile(ProfileSnapshot profile) {
    JsonObject result = new JsonObject();
    result.addProperty(ResponseField.AVAILABLE.wireName(), profile != null);
    result.addProperty(ResponseField.SCOPE.wireName(), SubjectScope.SELF.name());
    if (profile != null && profile.texturesPending()) {
      result.addProperty(ResponseField.PENDING.wireName(), true);
    }
    add(result, StateResultKey.PROFILE, describeProfile(profile));
    return result;
  }

  public static JsonObject bundle(
      Set<StateSection> sections, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    JsonArray unavailable = unavailableSections(sections, snapshot, profile);
    JsonObject result = envelope(snapshot, unavailable.isEmpty());
    result.add(ResponseField.STATE.wireName(), sections(sections, snapshot, profile));
    result.add(ResponseField.UNAVAILABLE.wireName(), unavailable);
    return result;
  }

  public static JsonObject sections(
      Set<StateSection> sections, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    JsonObject state = new JsonObject();
    for (StateSection section : sections) {
      addSection(state, section, snapshot, profile);
    }

    return state;
  }

  public static JsonArray unavailableSections(
      Set<StateSection> sections, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    JsonArray unavailable = new JsonArray();
    for (StateSection section : sections) {
      if (!available(section, snapshot, profile)) {
        unavailable.add(section.wireName());
      }
    }

    return unavailable;
  }

  public static Set<StateSection> availableSections(
      Set<StateSection> sections, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    Set<StateSection> present = EnumSet.noneOf(StateSection.class);
    for (StateSection section : sections) {
      if (available(section, snapshot, profile)) {
        present.add(section);
      }
    }

    return present;
  }

  private static JsonObject section(StateSection section, RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, available(section, snapshot, null));
    addSection(result, section, snapshot, null);
    return result;
  }

  private static void addSection(
      JsonObject state, StateSection section, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    switch (section) {
      case PLAYER -> add(state, StateResultKey.PLAYER, describePlayer(snapshot.player()));
      case HOTBAR -> add(state, StateResultKey.HOTBAR, describeHotbar(snapshot.hotbar()));
      case INVENTORY ->
          add(state, StateResultKey.INVENTORY, describeInventory(snapshot.inventory()));
      case TARGET -> add(state, StateResultKey.TARGET, describeTarget(snapshot.target()));
      case WORLD -> add(state, StateResultKey.WORLD, describeWorld(snapshot.world()));
      case SCREEN -> {
        add(state, StateResultKey.SCREEN, describeScreen(snapshot.screen()));
        add(state, StateResultKey.WINDOW, describeWindow(snapshot.window()));
        add(state, StateResultKey.CURSOR, describeCursor(snapshot.cursor()));
        add(state, StateResultKey.PRESENTATION, describePresentation(snapshot.presentation()));
      }
      case PROFILE -> add(state, StateResultKey.PROFILE, describeProfile(profile));
    }
  }

  private static void add(JsonObject state, StateResultKey key, JsonElement value) {
    state.add(key.wireName(), value);
  }

  private static boolean available(
      StateSection section, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    return switch (section) {
      case PLAYER -> snapshot.playerAvailable();
      case HOTBAR -> snapshot.hotbar() != null;
      case INVENTORY -> snapshot.inventory() != null;
      case TARGET -> snapshot.target() != null;
      case WORLD -> snapshot.world() != null;
      case SCREEN -> snapshot.sequence() > 0;
      case PROFILE -> profile != null;
    };
  }

  private static JsonObject envelope(RuntimeSnapshot snapshot, boolean available) {
    JsonObject result = new JsonObject();
    result.addProperty(ResponseField.SEQUENCE.wireName(), snapshot.sequence());
    result.addProperty(ResponseField.CAPTURED_AT.wireName(), snapshot.capturedAt().toString());
    result.addProperty(ResponseField.GAME_TICK.wireName(), snapshot.gameTick());
    result.addProperty(ResponseField.AVAILABLE.wireName(), available);
    result.addProperty(ResponseField.SCOPE.wireName(), SubjectScope.SELF.name());
    return result;
  }

  private static JsonObject describePlayer(PlayerSnapshot player) {
    if (player == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.add(PlayerField.POSITION.wireName(), describePosition(player.position()));
    described.add(PlayerField.ROTATION.wireName(), describeRotation(player.rotation()));
    described.add(PlayerField.VITALS.wireName(), describeVitals(player.vitals()));
    described.add(PlayerField.MOVEMENT.wireName(), describeMovement(player.movement()));
    described.addProperty(PlayerField.DIMENSION.wireName(), player.dimension());
    described.addProperty(
        PlayerField.GAME_MODE.wireName(),
        player.gameMode() == null ? null : player.gameMode().wireName());
    described.addProperty(PlayerField.ON_FIRE.wireName(), player.onFire());
    described.add(PlayerField.EFFECTS.wireName(), describeEffects(player.effects()));
    described.add(
        PlayerField.SHOULDER_ENTITIES.wireName(),
        describeShoulderEntities(player.shoulderEntities()));
    return described;
  }

  private static JsonArray describeEffects(List<EffectSnapshot> effects) {
    JsonArray described = new JsonArray();
    for (EffectSnapshot effect : effects) {
      JsonObject describedEffect = new JsonObject();
      describedEffect.addProperty(EffectField.ID.wireName(), effect.id());
      describedEffect.addProperty(EffectField.AMPLIFIER.wireName(), effect.amplifier());
      describedEffect.addProperty(
          EffectField.REMAINING_TICKS.wireName(), effect.remainingTicks());
      described.add(describedEffect);
    }
    return described;
  }

  private static JsonObject describeShoulderEntities(ShoulderEntitiesSnapshot shoulderEntities) {
    JsonObject described = new JsonObject();
    described.addProperty(ShoulderEntitiesField.LEFT.wireName(), shoulderEntities.left());
    described.addProperty(ShoulderEntitiesField.RIGHT.wireName(), shoulderEntities.right());
    return described;
  }

  public static JsonObject describePosition(PositionSnapshot position) {
    JsonObject described = new JsonObject();
    described.addProperty(PositionField.X.wireName(), position.x());
    described.addProperty(PositionField.Y.wireName(), position.y());
    described.addProperty(PositionField.Z.wireName(), position.z());
    return described;
  }

  private static JsonObject describeRotation(RotationSnapshot rotation) {
    JsonObject described = new JsonObject();
    described.addProperty(RotationField.YAW.wireName(), rotation.yaw());
    described.addProperty(RotationField.PITCH.wireName(), rotation.pitch());
    return described;
  }

  public static JsonObject describeVitals(VitalsSnapshot vitals) {
    JsonObject described = new JsonObject();
    described.addProperty(VitalsField.HEALTH.wireName(), vitals.health());
    described.addProperty(VitalsField.MAX_HEALTH.wireName(), vitals.maxHealth());
    described.addProperty(VitalsField.ABSORPTION.wireName(), vitals.absorption());
    described.addProperty(VitalsField.FOOD.wireName(), vitals.food());
    described.addProperty(VitalsField.ARMOR.wireName(), vitals.armor());
    described.addProperty(VitalsField.AIR.wireName(), vitals.air());
    described.addProperty(VitalsField.MAX_AIR.wireName(), vitals.maxAir());
    return described;
  }

  public static JsonObject describeMovement(MovementSnapshot movement) {
    JsonObject described = new JsonObject();
    described.addProperty(MovementField.MOVING.wireName(), movement.moving());
    described.addProperty(MovementField.SPRINTING.wireName(), movement.sprinting());
    described.addProperty(MovementField.SNEAKING.wireName(), movement.sneaking());
    described.addProperty(MovementField.SWIMMING.wireName(), movement.swimming());
    described.addProperty(MovementField.ON_GROUND.wireName(), movement.onGround());
    described.addProperty(MovementField.FLYING.wireName(), movement.flying());
    described.addProperty(MovementField.IN_WATER.wireName(), movement.inWater());
    described.addProperty(MovementField.ON_CLIMBABLE.wireName(), movement.onClimbable());
    described.addProperty(MovementField.POSE.wireName(), movement.pose().wireName());
    return described;
  }

  private static JsonObject describeHotbar(HotbarSnapshot hotbar) {
    if (hotbar == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty(HotbarField.SELECTED_SLOT.wireName(), hotbar.selectedSlot());
    described.add(HotbarField.SLOTS.wireName(), describeSlots(hotbar.slots()));
    return described;
  }

  private static JsonObject describeInventory(InventorySnapshot inventory) {
    if (inventory == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty(InventoryField.SELECTED_SLOT.wireName(), inventory.selectedSlot());
    described.add(InventoryField.SLOTS.wireName(), describeSlots(inventory.slots()));
    described.add(InventoryField.CURSOR.wireName(), describeItemStack(inventory.cursor()));
    return described;
  }

  public static JsonObject describeTarget(TargetSnapshot target) {
    if (target == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty(TargetField.TYPE.wireName(), target.kind().wireName());
    if (target instanceof TargetSnapshot.Block block) {
      described.addProperty(TargetField.ID.wireName(), block.id());
      described.add(TargetField.POSITION.wireName(), describeBlockPosition(block.position()));
      described.addProperty(TargetField.SIDE.wireName(), block.side().wireName());
      described.addProperty(TargetField.DISTANCE.wireName(), block.distance());
      if (block.destroyStage() != TargetSnapshot.Block.NOT_DESTROYING) {
        described.addProperty(TargetField.DESTROY_STAGE.wireName(), block.destroyStage());
      }
    } else if (target instanceof TargetSnapshot.Entity entity) {
      described.addProperty(TargetField.ID.wireName(), entity.id());
      described.add(TargetField.POSITION.wireName(), describePosition(entity.position()));
      described.addProperty(TargetField.DISTANCE.wireName(), entity.distance());
    }

    return described;
  }

  public static JsonObject describeWorld(WorldSnapshot world) {
    if (world == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty(WorldField.DIMENSION.wireName(), world.dimension());
    described.addProperty(WorldField.DAY_TIME.wireName(), world.dayTime());
    described.addProperty(WorldField.GAME_TIME.wireName(), world.gameTime());
    described.addProperty(WorldField.RAINING.wireName(), world.raining());
    described.addProperty(WorldField.THUNDERING.wireName(), world.thundering());
    described.addProperty(WorldField.DIFFICULTY.wireName(), world.difficulty().wireName());
    described.addProperty(WorldField.HARDCORE.wireName(), world.hardcore());
    described.add(
        WorldField.SPAWN_POSITION.wireName(), describeBlockPosition(world.spawnPosition()));
    described.addProperty(WorldField.LEVEL_ID.wireName(), world.levelId());
    described.addProperty(WorldField.CHUNKS_RENDERED.wireName(), world.chunksRendered());
    return described;
  }

  public static JsonObject describeBlockPosition(BlockPositionSnapshot position) {
    if (position == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty(BlockPositionField.X.wireName(), position.x());
    described.addProperty(BlockPositionField.Y.wireName(), position.y());
    described.addProperty(BlockPositionField.Z.wireName(), position.z());
    return described;
  }

  private static JsonObject describeBlockState(BlockStateSnapshot block) {
    JsonObject described = new JsonObject();
    described.add(BlockStateField.POSITION.wireName(), describeBlockPosition(block.position()));
    described.addProperty(BlockStateField.AVAILABILITY.wireName(), block.availability().wireName());
    described.addProperty(BlockStateField.ID.wireName(), block.id());
    if (!block.loaded()) {
      described.add(BlockStateField.PROPERTIES.wireName(), JsonNull.INSTANCE);
      return described;
    }

    JsonObject properties = new JsonObject();
    block.properties().forEach(properties::addProperty);
    described.add(BlockStateField.PROPERTIES.wireName(), properties);
    return described;
  }

  private static JsonObject describeEntity(EntitySnapshot entity) {
    JsonObject described = new JsonObject();
    described.addProperty(EntityField.UUID.wireName(), entity.uuid());
    described.addProperty(EntityField.TYPE.wireName(), entity.type());
    described.addProperty(EntityField.CUSTOM_NAME.wireName(), entity.customName());
    described.addProperty(EntityField.CUSTOM_NAME_VISIBLE.wireName(), entity.customNameVisible());
    described.add(EntityField.POSITION.wireName(), describePosition(entity.position()));
    described.add(EntityField.ROTATION.wireName(), describeRotation(entity.rotation()));
    described.addProperty(EntityField.HEAD_YAW.wireName(), entity.headYaw());
    described.add(EntityField.BOUNDING_BOX.wireName(), describeBounds(entity.boundingBox()));
    described.addProperty(EntityField.EYE_HEIGHT.wireName(), entity.eyeHeight());
    described.addProperty(EntityField.POSE.wireName(), entity.pose());
    described.addProperty(EntityField.INVISIBLE.wireName(), entity.invisible());
    described.addProperty(EntityField.ON_FIRE.wireName(), entity.onFire());
    described.addProperty(EntityField.HEALTH.wireName(), entity.health());
    described.addProperty(EntityField.MAX_HEALTH.wireName(), entity.maxHealth());
    described.addProperty(EntityField.VEHICLE.wireName(), entity.vehicle());
    JsonArray passengers = new JsonArray();
    entity.passengers().forEach(passengers::add);
    described.add(EntityField.PASSENGERS.wireName(), passengers);
    described.addProperty(EntityField.DISTANCE.wireName(), entity.distance());
    described.addProperty(EntityField.TARGETED.wireName(), entity.targeted());
    return described;
  }

  private static JsonObject describeBounds(EntityBoundsSnapshot bounds) {
    JsonObject described = new JsonObject();
    described.add(EntityBoundsField.MIN.wireName(), describePosition(bounds.min()));
    described.add(EntityBoundsField.MAX.wireName(), describePosition(bounds.max()));
    return described;
  }

  private static JsonArray describeResources(List<ItemModelResource> resources) {
    JsonArray described = new JsonArray();
    for (ItemModelResource resource : resources) {
      described.add(describeResource(resource));
    }
    return described;
  }

  private static JsonObject describeResource(ItemModelResource resource) {
    JsonObject described = new JsonObject();
    described.addProperty(ItemModelResourceField.LOCATION.wireName(), resource.location());
    JsonArray packs = new JsonArray();
    resource.winningPackFirst().forEach(packs::add);
    described.add(ItemModelResourceField.PACKS.wireName(), packs);
    return described;
  }

  private static JsonArray describeSlots(List<ItemStackSnapshot> slots) {
    JsonArray described = new JsonArray();
    for (ItemStackSnapshot slot : slots) {
      described.add(describeItemStack(slot));
    }

    return described;
  }

  public static JsonObject describeItemStack(ItemStackSnapshot slot) {
    JsonObject described = new JsonObject();
    described.addProperty(ItemStackField.SLOT.wireName(), slot.slot());
    described.addProperty(ItemStackField.ITEM.wireName(), slot.item());
    described.addProperty(ItemStackField.COUNT.wireName(), slot.count());
    described.addProperty(ItemStackField.DISPLAY_NAME.wireName(), slot.displayName());
    described.addProperty(ItemStackField.DAMAGE.wireName(), slot.damage());
    described.addProperty(ItemStackField.MAX_DAMAGE.wireName(), slot.maxDamage());
    if (!slot.nbtJson().isEmpty()) {
      described.add(ItemStackField.NBT.wireName(), JsonParser.parseString(slot.nbtJson()));
    }
    return described;
  }

  public static JsonObject describeScreen(ScreenSnapshot screen) {
    JsonObject described = new JsonObject();
    described.addProperty(ScreenField.OPEN.wireName(), screen.open());
    described.addProperty(ScreenField.LOADING_OVERLAY.wireName(), screen.loadingOverlay());
    if (!screen.open()) {
      return described;
    }

    described.addProperty(ScreenField.CLASS_NAME.wireName(), screen.className());
    JsonArray classHierarchy = new JsonArray();
    screen.classHierarchy().forEach(classHierarchy::add);
    described.add(ScreenField.CLASS_HIERARCHY.wireName(), classHierarchy);
    described.addProperty(ScreenField.ID.wireName(), screen.id());
    described.addProperty(ScreenField.TITLE.wireName(), screen.title());
    described.addProperty(ScreenField.TITLE_KEY.wireName(), screen.titleKey());
    described.addProperty(ScreenField.IS_PAUSE_SCREEN.wireName(), screen.pauseScreen());
    described.addProperty(ScreenField.IS_CONTAINER_SCREEN.wireName(), screen.containerScreen());
    return described;
  }

  private static JsonObject describeWindow(WindowSnapshot window) {
    JsonObject described = new JsonObject();
    described.addProperty(WindowField.WIDTH.wireName(), window.width());
    described.addProperty(WindowField.HEIGHT.wireName(), window.height());
    described.addProperty(WindowField.GUI_SCALE.wireName(), window.guiScale());
    described.addProperty(WindowField.GUI_WIDTH.wireName(), window.guiWidth());
    described.addProperty(WindowField.GUI_HEIGHT.wireName(), window.guiHeight());
    described.addProperty(WindowField.FOCUSED.wireName(), window.focused());
    described.addProperty(WindowField.MINIMIZED.wireName(), window.minimized());
    described.addProperty(WindowField.MOUSE_GRABBED.wireName(), window.mouseGrabbed());
    return described;
  }

  private static JsonObject describeCursor(CursorSnapshot cursor) {
    JsonObject described = new JsonObject();
    described.addProperty(CursorField.X.wireName(), cursor.x());
    described.addProperty(CursorField.Y.wireName(), cursor.y());
    described.addProperty(CursorField.SPACE.wireName(), cursor.space().wireName());
    return described;
  }

  private static JsonObject describePresentation(PresentationSnapshot presentation) {
    JsonObject described = new JsonObject();
    described.addProperty(PresentationField.HUD.wireName(), presentation.hud().wireName());
    described.addProperty(
        PresentationField.PERSPECTIVE.wireName(), presentation.perspective().wireName());
    return described;
  }

  public static JsonObject describeProfile(ProfileSnapshot profile) {
    if (profile == null) {
      return null;
    }

    JsonObject skin = new JsonObject();
    skin.addProperty(SkinTextureField.URL.wireName(), profile.skin().url());
    skin.addProperty(SkinTextureField.MODEL.wireName(), profile.skin().model().wireName());

    JsonObject cape = new JsonObject();
    cape.addProperty(CapeTextureField.URL.wireName(), profile.cape().url());

    JsonObject described = new JsonObject();
    described.addProperty(ProfileField.NAME.wireName(), profile.name());
    described.addProperty(
        ProfileField.UUID.wireName(), profile.uuid() == null ? null : profile.uuid().toString());
    described.add(ProfileField.SKIN.wireName(), skin);
    described.add(ProfileField.CAPE.wireName(), cape);
    return described;
  }
}
