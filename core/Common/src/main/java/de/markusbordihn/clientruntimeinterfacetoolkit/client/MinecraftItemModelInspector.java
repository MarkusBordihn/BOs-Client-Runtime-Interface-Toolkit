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

import com.mojang.blaze3d.vertex.PoseStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class MinecraftItemModelInspector {

  private static final long PARTICLE_LAYER_SEED = 42L;

  private MinecraftItemModelInspector() {}

  public static Optional<ItemModelSnapshot> inspectRegisteredItem(String item) {
    Identifier itemId = Identifier.tryParse(item);
    if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
      return Optional.empty();
    }

    Minecraft minecraft = Minecraft.getInstance();
    ResourceManager resourceManager = minecraft.getResourceManager();
    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(itemId));
    RecordingItemRenderState renderState = new RecordingItemRenderState();
    minecraft
        .getItemModelResolver()
        .updateForTopItem(renderState, stack, ItemDisplayContext.GUI, minecraft.level, null, 0);
    List<ItemModelResource> sprites =
        renderState.sprites().stream().map(sprite -> textureOf(resourceManager, sprite)).toList();
    Material.Baked particle =
        renderState.pickParticleMaterial(RandomSource.create(PARTICLE_LAYER_SEED));

    return Optional.of(
        new ItemModelSnapshot(
            itemId.toString(),
            renderState.missingModel(),
            sprites,
            particle == null ? null : textureOf(resourceManager, particle.sprite().contents().name()),
            sourcesOf(resourceManager, stack.get(DataComponents.ITEM_MODEL))));
  }

  private static List<ItemModelResource> sourcesOf(
      ResourceManager resourceManager, Identifier itemModelId) {
    if (itemModelId == null) {
      return List.of();
    }

    ItemModelResource itemDefinitionFile =
        fileOf(resourceManager, itemModelId.withPath(path -> "items/" + path + ".json"));
    return itemDefinitionFile.winningPackFirst().isEmpty()
        ? List.of()
        : List.of(itemDefinitionFile);
  }

  private static ItemModelResource textureOf(ResourceManager resourceManager, Identifier sprite) {
    return new ItemModelResource(
        sprite.toString(),
        packsOf(resourceManager, sprite.withPath(path -> "textures/" + path + ".png")));
  }

  private static ItemModelResource fileOf(ResourceManager resourceManager, Identifier file) {
    return new ItemModelResource(file.toString(), packsOf(resourceManager, file));
  }

  private static List<String> packsOf(ResourceManager resourceManager, Identifier file) {
    List<String> packs =
        new ArrayList<>(
            resourceManager.getResourceStack(file).stream().map(Resource::sourcePackId).toList());
    Collections.reverse(packs);
    return packs;
  }

  private static final class RecordingItemRenderState extends ItemStackRenderState {

    private boolean missingModel;

    @Override
    public void appendModelIdentityElement(Object element) {
      if (element instanceof MissingItemModel) {
        this.missingModel = true;
      }
    }

    private boolean missingModel() {
      return this.missingModel;
    }

    private Set<Identifier> sprites() {
      SpriteRecordingSubmitNodeStorage spriteRecorder = new SpriteRecordingSubmitNodeStorage();
      this.submit(
          new PoseStack(),
          spriteRecorder,
          LightCoordsUtil.FULL_BRIGHT,
          OverlayTexture.NO_OVERLAY,
          0);
      return spriteRecorder.sprites;
    }
  }

  // 26.3 made the quads of a layer private, they only leave it through submitItem.
  private static final class SpriteRecordingSubmitNodeStorage extends SubmitNodeStorage {

    private final Set<Identifier> sprites = new LinkedHashSet<>();

    @Override
    public void submitItem(
        PoseStack poseStack,
        ItemDisplayContext displayContext,
        int lightCoords,
        int overlayCoords,
        int outlineColor,
        int[] tintLayers,
        ItemQuads quads,
        ItemStackRenderState.FoilType foilType) {
      for (BakedQuad quad : quads.all()) {
        this.sprites.add(quad.materialInfo().sprite().contents().name());
      }
    }
  }
}
