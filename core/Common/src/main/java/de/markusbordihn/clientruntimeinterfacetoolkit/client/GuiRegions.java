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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiRegion;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GuiRegions {

  public static final GuiRegions INSTANCE = new GuiRegions();

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final List<Registration<?>> registrations = new CopyOnWriteArrayList<>();
  private final Set<String> reportedProblems = ConcurrentHashMap.newKeySet();

  private GuiRegions() {}

  public static GuiRegion withText(GuiRegion region, Component text) {
    return region.withText(text.getString(), ScreenStateCapture.translationKeyOf(text));
  }

  public static GuiRegion withTooltip(GuiRegion region, Component tooltip) {
    return region.withTooltip(tooltip.getString(), ScreenStateCapture.translationKeyOf(tooltip));
  }

  public <S extends Screen> void register(
      Class<S> screenType, GuiRegionProvider<? super S> provider) {
    this.registrations.add(
        new Registration<>(
            Objects.requireNonNull(screenType, "screenType"),
            Objects.requireNonNull(provider, "provider")));
  }

  List<GuiRegion> regionsOf(Screen screen) {
    List<GuiRegion> regions = new ArrayList<>();
    for (Registration<?> registration : this.registrations) {
      if (!registration.screenType().isInstance(screen)) {
        continue;
      }

      try {
        regions.addAll(registration.regionsOf(screen));
      } catch (RuntimeException e) {
        this.reportOnce(
            registration.provider().getClass().getName(),
            "The GUI region provider {} for {} failed and is skipped:",
            registration.provider().getClass().getName(),
            screen.getClass().getName(),
            e);
      }
    }

    return regions;
  }

  void reportDuplicateId(String regionId) {
    this.reportOnce(
        regionId, "Two GUI regions on one screen share the id {}, the second is skipped.", regionId);
  }

  private void reportOnce(String problem, String message, Object... parameters) {
    if (this.reportedProblems.add(problem)) {
      log.warn(message, parameters);
    }
  }

  private record Registration<S extends Screen>(
      Class<S> screenType, GuiRegionProvider<? super S> provider) {

    private List<GuiRegion> regionsOf(Screen screen) {
      return List.copyOf(this.provider.regionsOf(this.screenType.cast(screen)));
    }
  }
}
