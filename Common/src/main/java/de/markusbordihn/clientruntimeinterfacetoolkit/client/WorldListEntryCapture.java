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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import java.lang.reflect.Field;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldListEntryCapture {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Field SUMMARY_FIELD = findSummaryFieldMatchedByTypeAcrossMappings();

  private WorldListEntryCapture() {}

  public static String folderNameOf(GuiEventListener entry) {
    if (!(entry instanceof WorldSelectionList.WorldListEntry) || SUMMARY_FIELD == null) {
      return null;
    }

    try {
      if (SUMMARY_FIELD.get(entry) instanceof LevelSummary summary) {
        return summary.getLevelId();
      }
    } catch (ReflectiveOperationException | RuntimeException e) {
      log.error("Unable to read the world folder name of {}:", entry, e);
    }

    return null;
  }

  // WorldSelectionList.WorldListEntry keeps its LevelSummary package private, so it needs
  // reflection.
  private static Field findSummaryFieldMatchedByTypeAcrossMappings() {
    for (Field field : WorldSelectionList.WorldListEntry.class.getDeclaredFields()) {
      if (field.getType() != LevelSummary.class) {
        continue;
      }

      try {
        field.setAccessible(true);
        return field;
      } catch (RuntimeException e) {
        log.error("Unable to access {}, the world list reports no folder names:", field, e);
        return null;
      }
    }

    log.error(
        "WorldSelectionList.WorldListEntry holds no LevelSummary, folder names stay unknown.");
    return null;
  }
}
