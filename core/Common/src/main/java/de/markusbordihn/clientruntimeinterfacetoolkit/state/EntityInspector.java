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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import java.util.Comparator;
import java.util.List;

@FunctionalInterface
public interface EntityInspector {

  static EntityListSnapshot nearest(List<EntitySnapshot> candidates, EntityQuery query) {
    List<EntitySnapshot> matching =
        candidates.stream()
            .filter(entity -> matches(query, entity))
            .sorted(Comparator.comparingDouble(EntitySnapshot::distance))
            .toList();
    if (matching.size() <= query.maxResults()) {
      return new EntityListSnapshot(true, matching, false);
    }

    return new EntityListSnapshot(true, matching.subList(0, query.maxResults()), true);
  }

  private static boolean matches(EntityQuery query, EntitySnapshot entity) {
    return entity.distance() <= query.radius()
        && (query.type() == null || query.type().equals(entity.type()))
        && (query.uuid() == null || query.uuid().equals(entity.uuid()))
        && (query.onFire() == null || query.onFire() == entity.onFire())
        && (query.vehicle() == null || query.vehicle().equals(entity.vehicle()))
        && (query.customName() == null || query.customName().equals(entity.customName()));
  }

  EntityListSnapshot inspect(EntityQuery query);
}
