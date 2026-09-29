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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Entity;
import java.time.Duration;
import java.util.List;

public class EntityNotFoundException extends RuntimeException {

  private final Parameters query;
  private final Duration timeout;
  private final List<Entity> lastSeen;

  public EntityNotFoundException(Parameters query, Duration timeout, List<Entity> lastSeen) {
    super(
        "No entity matched the condition for query "
            + query
            + " within "
            + timeout.toMillis()
            + " ms, last seen: "
            + lastSeen.stream().map(EntityNotFoundException::describe).toList()
            + ".");
    this.query = query;
    this.timeout = timeout;
    this.lastSeen = List.copyOf(lastSeen);
  }

  private static String describe(Entity entity) {
    return entity.type() + " " + entity.uuid();
  }

  public Parameters query() {
    return this.query;
  }

  public Duration timeout() {
    return this.timeout;
  }

  public List<Entity> lastSeen() {
    return this.lastSeen;
  }
}
