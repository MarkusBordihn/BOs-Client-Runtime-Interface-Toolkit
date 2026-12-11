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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RecipeViewer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RecipeViewerState;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class RecipeViewerOverlays {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final String EMI_CONFIG = "dev.emi.emi.config.EmiConfig";
  private static final String EMI_ENABLED_FIELD = "enabled";
  private static final List<String> EMI_BUTTON_VISIBILITY_FIELDS =
      List.of("emiConfigButtonVisibility", "recipeTreeButtonVisibility");
  private static final String EMI_BUTTON_FOLLOWS_ITEM_LIST = "AUTO";
  private static final String JEI_INTERNAL = "mezz.jei.common.Internal";
  private static final String JEI_TOGGLE_STATE = "mezz.jei.common.config.IClientToggleState";
  private static final String REI_RUNTIME = "me.shedaniel.rei.api.client.REIRuntime";

  private static final Map<RecipeViewer, Boolean> preferences = new EnumMap<>(RecipeViewer.class);
  private static final Map<String, Object> emiButtonPreferences = new HashMap<>();

  private RecipeViewerOverlays() {}

  static List<RecipeViewerState> states() {
    List<RecipeViewerState> states = new ArrayList<>();
    for (RecipeViewer viewer : RecipeViewer.values()) {
      visibilityOf(viewer).ifPresent(visible -> states.add(new RecipeViewerState(viewer, visible)));
    }
    return states;
  }

  static boolean setAllVisible(boolean visible) {
    List<RecipeViewerState> loaded = states();
    for (RecipeViewerState state : loaded) {
      preferences.putIfAbsent(state.viewer(), state.visible());
      if (state.viewer() == RecipeViewer.EMI) {
        letEmiButtonsFollowTheItemList();
      }
      if (state.visible() != visible) {
        setVisible(state.viewer(), visible);
      }
    }
    return !loaded.isEmpty();
  }

  static void restore(boolean applied) {
    for (RecipeViewerState state : states()) {
      Boolean preference = preferences.get(state.viewer());
      if (preference != null && preference != applied && state.visible() == applied) {
        setVisible(state.viewer(), preference);
      }
    }
    preferences.clear();
    restoreEmiButtons();
  }

  private static void letEmiButtonsFollowTheItemList() {
    for (String fieldName : EMI_BUTTON_VISIBILITY_FIELDS) {
      try {
        Field field = classOf(EMI_CONFIG).getField(fieldName);
        emiButtonPreferences.putIfAbsent(fieldName, field.get(null));
        field.set(null, emiButtonFollowingTheItemList(field));
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
        log.debug("Unable to let the EMI button {} follow the item list.", fieldName, e);
      }
    }
  }

  private static void restoreEmiButtons() {
    for (Map.Entry<String, Object> preference : emiButtonPreferences.entrySet()) {
      try {
        Field field = classOf(EMI_CONFIG).getField(preference.getKey());
        if (field.get(null) == emiButtonFollowingTheItemList(field)) {
          field.set(null, preference.getValue());
        }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
        log.debug("Unable to restore the EMI button {}.", preference.getKey(), e);
      }
    }
    emiButtonPreferences.clear();
  }

  private static Object emiButtonFollowingTheItemList(Field buttonVisibilityField)
      throws ReflectiveOperationException {
    return buttonVisibilityField.getType().getField(EMI_BUTTON_FOLLOWS_ITEM_LIST).get(null);
  }

  private static Optional<Boolean> visibilityOf(RecipeViewer viewer) {
    try {
      return Optional.of(
          switch (viewer) {
            case EMI -> emiEnabledField().getBoolean(null);
            case JEI -> (Boolean) invoke(JEI_TOGGLE_STATE, "isOverlayEnabled", jeiToggleState());
            case REI -> (Boolean) invoke(REI_RUNTIME, "isOverlayVisible", reiRuntime());
          });
    } catch (ClassNotFoundException e) {
      return Optional.empty();
    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
      log.debug("Unable to read the item list of {}.", viewer, e);
      return Optional.empty();
    }
  }

  private static void setVisible(RecipeViewer viewer, boolean visible) {
    try {
      switch (viewer) {
        // EmiScreenManager.toggleVisibility would also write the EMI config file and show a toast.
        case EMI -> emiEnabledField().setBoolean(null, visible);
        case JEI -> invoke(JEI_TOGGLE_STATE, "toggleOverlayEnabled", jeiToggleState());
        case REI -> invoke(REI_RUNTIME, "toggleOverlayVisible", reiRuntime());
      }
      log.info("Set the item list of {} to {}.", viewer, visible ? "visible" : "hidden");
    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
      log.warn("Unable to change the item list of {}.", viewer, e);
    }
  }

  private static Field emiEnabledField() throws ReflectiveOperationException {
    return classOf(EMI_CONFIG).getField(EMI_ENABLED_FIELD);
  }

  private static Object jeiToggleState() throws ReflectiveOperationException {
    return classOf(JEI_INTERNAL).getMethod("getClientToggleState").invoke(null);
  }

  private static Object reiRuntime() throws ReflectiveOperationException {
    return classOf(REI_RUNTIME).getMethod("getInstance").invoke(null);
  }

  private static Object invoke(String className, String methodName, Object target)
      throws ReflectiveOperationException {
    return classOf(className).getMethod(methodName).invoke(target);
  }

  private static Class<?> classOf(String className) throws ClassNotFoundException {
    return Class.forName(className, true, RecipeViewerOverlays.class.getClassLoader());
  }
}
