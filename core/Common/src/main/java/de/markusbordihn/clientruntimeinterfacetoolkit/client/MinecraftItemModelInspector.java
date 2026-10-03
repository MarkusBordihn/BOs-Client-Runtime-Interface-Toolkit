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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelResource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class MinecraftItemModelInspector {

  private static final long ITEM_RENDERER_QUAD_SEED = 42L;

  private MinecraftItemModelInspector() {}

  public static Optional<ItemModelSnapshot> inspectRegisteredItem(String item) {
    ResourceLocation itemId = ResourceLocation.tryParse(item);
    if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
      return Optional.empty();
    }

    Minecraft minecraft = Minecraft.getInstance();
    ResourceManager resourceManager = minecraft.getResourceManager();
    BakedModel model =
        minecraft
            .getItemRenderer()
            .getModel(new ItemStack(BuiltInRegistries.ITEM.get(itemId)), null, null, 0);
    List<ItemModelResource> sprites =
        spritesOf(model).stream().map(sprite -> textureOf(resourceManager, sprite)).toList();
    ItemModelResource itemModelFile =
        fileOf(resourceManager, itemId.withPath(path -> "models/item/" + path + ".json"));

    return Optional.of(
        new ItemModelSnapshot(
            itemId.toString(),
            model == minecraft.getModelManager().getMissingModel(),
            sprites,
            textureOf(resourceManager, model.getParticleIcon().contents().name()),
            itemModelFile.winningPackFirst().isEmpty() ? List.of() : List.of(itemModelFile)));
  }

  private static Set<ResourceLocation> spritesOf(BakedModel model) {
    Set<ResourceLocation> sprites = new LinkedHashSet<>();
    for (Direction direction : Direction.values()) {
      addSprites(sprites, quadsOf(model, direction));
    }
    addSprites(sprites, quadsOf(model, null));
    return sprites;
  }

  private static List<BakedQuad> quadsOf(BakedModel model, Direction direction) {
    return model.getQuads(null, direction, RandomSource.create(ITEM_RENDERER_QUAD_SEED));
  }

  private static void addSprites(Set<ResourceLocation> sprites, List<BakedQuad> quads) {
    for (BakedQuad quad : quads) {
      sprites.add(quad.getSprite().contents().name());
    }
  }

  private static ItemModelResource textureOf(
      ResourceManager resourceManager, ResourceLocation sprite) {
    return new ItemModelResource(
        sprite.toString(),
        packsOf(resourceManager, sprite.withPath(path -> "textures/" + path + ".png")));
  }

  private static ItemModelResource fileOf(ResourceManager resourceManager, ResourceLocation file) {
    return new ItemModelResource(file.toString(), packsOf(resourceManager, file));
  }

  private static List<String> packsOf(ResourceManager resourceManager, ResourceLocation file) {
    List<String> packs =
        new ArrayList<>(
            resourceManager.getResourceStack(file).stream().map(Resource::sourcePackId).toList());
    Collections.reverse(packs);
    return packs;
  }
}
