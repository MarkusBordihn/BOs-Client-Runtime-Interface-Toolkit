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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorldAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldOpener;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;

public final class MinecraftWorldOpener implements WorldOpener {

  private static SavedWorld savedWorldOf(LevelSummary summary) {
    return new SavedWorld(
        summary.getLevelId(),
        summary.getLevelName(),
        summary.getLastPlayed(),
        gameModeOf(summary.getGameMode()),
        summary.isHardcore(),
        summary.hasCommands(),
        summary.isExperimental(),
        summary.getWorldVersionName().getString(),
        availabilityOf(summary));
  }

  private static GameMode gameModeOf(GameType gameType) {
    return switch (gameType) {
      case CREATIVE -> GameMode.CREATIVE;
      case ADVENTURE -> GameMode.ADVENTURE;
      case SPECTATOR -> GameMode.SPECTATOR;
      default -> GameMode.SURVIVAL;
    };
  }

  private static SavedWorldAvailability availabilityOf(LevelSummary summary) {
    if (summary.isLocked()) {
      return SavedWorldAvailability.LOCKED;
    }

    if (summary.requiresManualConversion()) {
      return SavedWorldAvailability.NEEDS_CONVERSION;
    }

    if (!summary.isCompatible()) {
      return SavedWorldAvailability.INCOMPATIBLE;
    }

    if (summary.isDowngrade()) {
      return SavedWorldAvailability.NEWER_VERSION;
    }

    return SavedWorldAvailability.OPENABLE;
  }

  @Override
  public CompletableFuture<List<SavedWorld>> listSavedWorldsMostRecentFirst() {
    LevelStorageSource levelSource = Minecraft.getInstance().getLevelSource();
    LevelStorageSource.LevelCandidates candidates;
    try {
      candidates = levelSource.findLevelCandidates();
    } catch (LevelStorageException e) {
      return CompletableFuture.failedFuture(
          new IllegalStateException("The saves folder cannot be read: " + e.getMessage(), e));
    }

    return levelSource
        .loadLevelSummaries(candidates)
        .thenApply(
            summaries ->
                summaries.stream().sorted().map(MinecraftWorldOpener::savedWorldOf).toList());
  }

  @Override
  public void startOpening(String levelId) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level != null) {
      throw new IllegalStateException("A world is loaded, leave it before opening another one.");
    }

    if (minecraft.gui.overlay() != null) {
      throw new IllegalStateException("The client is still loading its resources.");
    }

    if (!minecraft.getLevelSource().levelExists(levelId)) {
      throw new IllegalArgumentException("No saved world has the folder " + levelId + ".");
    }

    // WorldOpenFlows.openWorld blocks until the world is loaded, far past the task deadline.
    minecraft.schedule(
        () ->
            minecraft
                .createWorldOpenFlows()
                .openWorld(levelId, () -> minecraft.gui.setScreen(new TitleScreen())));
  }
}
