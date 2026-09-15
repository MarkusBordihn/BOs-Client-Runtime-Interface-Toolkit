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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The only way a game command ever reaches {@code command.run}: a mod releases the command roots it
 * owns, and nothing else is runnable. Registering from another mod's client initializer is the
 * intended use, so the grants live outside the toolkit lifecycle and survive a restart of the
 * runtime interface.
 */
public final class GameCommandGrants {

  public static final GameCommandGrants INSTANCE = new GameCommandGrants();

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<String, String> releasedRoots = new ConcurrentSkipListMap<>();

  GameCommandGrants() {}

  public void register(String modId, String... commandRoots) {
    this.register(modId, List.of(commandRoots));
  }

  public void register(String modId, Collection<String> commandRoots) {
    if (modId == null || modId.isBlank()) {
      throw new IllegalArgumentException("A command grant needs the mod id that releases it.");
    }

    commandRoots.forEach(commandRoot -> this.release(modId.trim(), commandRoot));
  }

  public Optional<String> releasedBy(String commandRoot) {
    return Optional.ofNullable(
        this.releasedRoots.get(GameCommandRequest.normalizeRoot(commandRoot)));
  }

  public Set<String> roots() {
    return Set.copyOf(this.releasedRoots.keySet());
  }

  private void release(String modId, String commandRoot) {
    if (commandRoot == null || commandRoot.isBlank()) {
      log.warn("Mod {} released an empty command root, ignoring it.", modId);
      return;
    }

    String root = GameCommandRequest.normalizeRoot(commandRoot);
    if (!GameCommandRequest.isRoot(root)) {
      log.warn(
          "Mod {} released {} which is not a single command root, ignoring it.",
          modId,
          commandRoot);
      return;
    }

    String releasedBy = this.releasedRoots.putIfAbsent(root, modId);
    if (releasedBy != null) {
      if (!releasedBy.equals(modId)) {
        log.warn(
            "Command root {} is already released by {}, ignoring the grant of {}.",
            root,
            releasedBy,
            modId);
      }
      return;
    }

    log.info("Mod {} released the command root {} for command.run.", modId, root);
  }
}
