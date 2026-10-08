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

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public record ClientInspectors(
    ScreenInspector screen, BlockInspector block, EntityInspector entity) {

  public static final ClientInspectors NONE = new ClientInspectors(null, null, null);

  private static <K, V> Map<K, V> inspectEach(Set<K> keys, Function<K, V> inspector) {
    Map<K, V> results = new HashMap<>();
    for (K key : keys) {
      results.put(key, inspector.apply(key));
    }

    return results;
  }

  public Optional<String> missingInspector(ConditionSet conditions) {
    if (conditions.requiresScreenInspection() && this.screen == null) {
      return Optional.of("screen");
    }
    if (conditions.requiresBlockInspection() && this.block == null) {
      return Optional.of("block");
    }
    if (conditions.requiresEntityInspection() && this.entity == null) {
      return Optional.of("entity");
    }

    return Optional.empty();
  }

  public ConditionContext read(ConditionSet conditions, ConditionContext context) {
    ConditionContext read = context;
    if (conditions.requiresBlockInspection()) {
      read = read.withBlocks(inspectEach(conditions.blockPositions(), this.block::inspect));
    }
    if (conditions.requiresEntityInspection()) {
      read = read.withEntities(inspectEach(conditions.entityQueries(), this.entity::inspect));
    }

    return read;
  }
}
