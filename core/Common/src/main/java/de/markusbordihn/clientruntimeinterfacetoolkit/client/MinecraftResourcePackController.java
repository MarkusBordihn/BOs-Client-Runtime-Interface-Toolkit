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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackListing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.resources.ResourcePackSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackController;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;

public final class MinecraftResourcePackController implements ResourcePackController {

  private static final Map<PackSource, ResourcePackSource> SOURCES =
      Map.of(
          PackSource.DEFAULT, ResourcePackSource.DEFAULT,
          PackSource.BUILT_IN, ResourcePackSource.BUILT_IN,
          PackSource.FEATURE, ResourcePackSource.FEATURE,
          PackSource.WORLD, ResourcePackSource.WORLD,
          PackSource.SERVER, ResourcePackSource.SERVER);

  private static ResourcePackListing listing(PackRepository repository) {
    return new ResourcePackListing(
        repository.getAvailablePacks().stream()
            .map(MinecraftResourcePackController::describe)
            .toList(),
        List.copyOf(repository.getSelectedIds()));
  }

  private static ResourcePackDescriptor describe(Pack pack) {
    return new ResourcePackDescriptor(
        pack.getId(),
        pack.getTitle().getString(),
        SOURCES.getOrDefault(pack.getPackSource(), ResourcePackSource.OTHER),
        pack.isRequired(),
        pack.isFixedPosition(),
        pack.getCompatibility().isCompatible());
  }

  @Override
  public ResourcePackListing rescanListing() {
    PackRepository repository = Minecraft.getInstance().getResourcePackRepository();
    repository.reload();
    return listing(repository);
  }

  @Override
  public CompletableFuture<ResourcePackListing> selectAndReload(List<String> packIdsLowestFirst) {
    Minecraft minecraft = Minecraft.getInstance();
    PackRepository repository = minecraft.getResourcePackRepository();
    List<Pack> selection = new ArrayList<>();
    Set<Pack> anchoredPacks = new LinkedHashSet<>();
    for (String packId : packIdsLowestFirst) {
      Pack pack = repository.getPack(packId);
      if (pack.isFixedPosition()) {
        anchoredPacks.add(pack);
      } else {
        selection.add(pack);
      }
    }
    for (Pack pack : repository.getSelectedPacks()) {
      if (pack.isRequired() || pack.isFixedPosition()) {
        anchoredPacks.add(pack);
      }
    }
    for (Pack pack : anchoredPacks) {
      if (!selection.contains(pack)) {
        pack.getDefaultPosition().insert(selection, pack, Function.identity(), false);
      }
    }
    repository.setSelected(selection.stream().map(Pack::getId).toList());
    return minecraft.reloadResourcePacks().thenApply(reloaded -> listing(repository));
  }

  @Override
  public CompletableFuture<ResourcePackListing> reload() {
    Minecraft minecraft = Minecraft.getInstance();
    return minecraft
        .reloadResourcePacks()
        .thenApply(reloaded -> listing(minecraft.getResourcePackRepository()));
  }
}
