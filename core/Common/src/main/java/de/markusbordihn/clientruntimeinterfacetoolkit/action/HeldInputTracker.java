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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class HeldInputTracker {

  private final Map<String, Map<HeldInputKey, HeldEntry>> holdsBySession = new LinkedHashMap<>();

  public void hold(String sessionId, long toolkitTick, HeldInput hold) {
    this.holdsBySession
        .computeIfAbsent(sessionId, session -> new LinkedHashMap<>())
        .put(hold.key(), new HeldEntry(toolkitTick + hold.holdTicks(), hold.release()));
  }

  public void forget(HeldInputKey key) {
    this.holdsBySession.values().forEach(holds -> holds.remove(key));
    this.holdsBySession.values().removeIf(Map::isEmpty);
  }

  public boolean isEmpty() {
    return this.holdsBySession.isEmpty();
  }

  public Set<HeldInputKey> heldKeys() {
    Set<HeldInputKey> keys = new HashSet<>();
    for (Map<HeldInputKey, HeldEntry> holds : this.holdsBySession.values()) {
      keys.addAll(holds.keySet());
    }
    return keys;
  }

  public void releaseExpired(long toolkitTick, Consumer<InputDelivery> deliver) {
    Iterator<Map<HeldInputKey, HeldEntry>> sessions = this.holdsBySession.values().iterator();
    while (sessions.hasNext()) {
      Map<HeldInputKey, HeldEntry> holds = sessions.next();
      Iterator<HeldEntry> entries = holds.values().iterator();
      while (entries.hasNext()) {
        HeldEntry entry = entries.next();
        if (entry.releaseAtTick() <= toolkitTick) {
          deliver.accept(entry.release());
          entries.remove();
        }
      }
      if (holds.isEmpty()) {
        sessions.remove();
      }
    }
  }

  public void releaseSession(String sessionId, Consumer<InputDelivery> deliver) {
    Map<HeldInputKey, HeldEntry> holds = this.holdsBySession.remove(sessionId);
    if (holds == null) {
      return;
    }

    holds.values().forEach(entry -> deliver.accept(entry.release()));
  }

  public void releaseAll(Consumer<InputDelivery> deliver) {
    for (Map<HeldInputKey, HeldEntry> holds : this.holdsBySession.values()) {
      holds.values().forEach(entry -> deliver.accept(entry.release()));
    }
    this.holdsBySession.clear();
  }

  private record HeldEntry(long releaseAtTick, InputDelivery release) {}
}
