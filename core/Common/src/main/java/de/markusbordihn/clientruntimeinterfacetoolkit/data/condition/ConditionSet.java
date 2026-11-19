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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record ConditionSet(List<StateCondition> conditions, boolean requireAll) {

  public ConditionSet {
    conditions = List.copyOf(conditions);
  }

  public boolean requiresScreenInspection() {
    return this.conditions.stream().anyMatch(StateCondition::requiresScreenInspection);
  }

  public boolean requiresClientInspection() {
    return this.requiresScreenInspection()
        || this.requiresBlockInspection()
        || this.requiresEntityInspection();
  }

  public boolean requiresInventory() {
    return this.conditions.stream().anyMatch(StateCondition::requiresInventory);
  }

  public boolean requiresObservation() {
    return this.conditions.stream().anyMatch(StateCondition::requiresObservation);
  }

  public boolean requiresBlockInspection() {
    return this.conditions.stream().anyMatch(StateCondition::requiresBlockInspection);
  }

  public Set<BlockPositionSnapshot> blockPositions() {
    return this.conditions.stream()
        .map(StateCondition::withoutNegation)
        .filter(StateCondition.BlockStateIs.class::isInstance)
        .map(condition -> ((StateCondition.BlockStateIs) condition).position())
        .collect(Collectors.toUnmodifiableSet());
  }

  public boolean requiresEntityInspection() {
    return this.conditions.stream().anyMatch(StateCondition::requiresEntityInspection);
  }

  public Set<EntityQuery> entityQueries() {
    return this.conditions.stream()
        .map(StateCondition::withoutNegation)
        .filter(StateCondition.EntityPresent.class::isInstance)
        .map(condition -> ((StateCondition.EntityPresent) condition).query())
        .collect(Collectors.toUnmodifiableSet());
  }
}
