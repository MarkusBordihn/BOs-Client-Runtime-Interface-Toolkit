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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionQueueTest {

  private static final ClientAction BATCHABLE = new HotbarSelectAction(0);
  private static final ClientAction BLOCKING = new PlayerMoveAction(1, 0, false, false, false, 20);
  private static final long DEADLINE_NANOS = 1_000L;

  @Test
  @DisplayName("Refuses an action once the capacity is reached")
  void refusesAnActionWhenFull() {
    ActionQueue queue = new ActionQueue(2);

    Assertions.assertTrue(queue.offer(this.pending("a1", "s1", BATCHABLE)));
    Assertions.assertTrue(queue.offer(this.pending("a2", "s1", BATCHABLE)));
    Assertions.assertFalse(queue.offer(this.pending("a3", "s1", BATCHABLE)));
    Assertions.assertEquals(2, queue.size());
  }

  @Test
  @DisplayName("Selects in insertion order and removes what it hands out")
  void selectsInInsertionOrder() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(this.pending("a1", "s1", BATCHABLE));
    queue.offer(this.pending("a2", "s1", BATCHABLE));
    queue.offer(this.pending("a3", "s1", BATCHABLE));

    Assertions.assertEquals(List.of("a1", "a2"), this.actionIds(queue.select(2)));
    Assertions.assertEquals(1, queue.size());
  }

  @Test
  @DisplayName("Stops a session after a non batchable action but keeps the others running")
  void stopsOnlyTheBlockedSession() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(this.pending("a1", "s1", BLOCKING));
    queue.offer(this.pending("a2", "s1", BATCHABLE));
    queue.offer(this.pending("a3", "s2", BATCHABLE));

    Assertions.assertEquals(List.of("a1", "a3"), this.actionIds(queue.select(8)));
    Assertions.assertEquals(1, queue.size());
  }

  @Test
  @DisplayName("Hands out the blocked action on the next selection")
  void handsOutTheBlockedActionLater() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(this.pending("a1", "s1", BLOCKING));
    queue.offer(this.pending("a2", "s1", BATCHABLE));
    queue.select(8);

    Assertions.assertEquals(List.of("a2"), this.actionIds(queue.select(8)));
  }

  @Test
  @DisplayName("Removes only the actions past their deadline")
  void removesOverdueActions() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(new PendingAction("a1", "s1", BATCHABLE, 100L, new CompletableFuture<>()));
    queue.offer(new PendingAction("a2", "s1", BATCHABLE, 300L, new CompletableFuture<>()));

    Assertions.assertEquals(List.of("a1"), this.actionIds(queue.removeOverdue(200L)));
    Assertions.assertEquals(1, queue.size());
  }

  @Test
  @DisplayName("Removes every action of one session")
  void removesOneSession() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(this.pending("a1", "s1", BATCHABLE));
    queue.offer(this.pending("a2", "s2", BATCHABLE));
    queue.offer(this.pending("a3", "s1", BATCHABLE));

    Assertions.assertEquals(List.of("a1", "a3"), this.actionIds(queue.removeSession("s1")));
    Assertions.assertEquals(1, queue.size());
  }

  @Test
  @DisplayName("Empties the queue and hands back everything it held")
  void removesEverything() {
    ActionQueue queue = new ActionQueue(10);
    queue.offer(this.pending("a1", "s1", BATCHABLE));
    queue.offer(this.pending("a2", "s2", BATCHABLE));

    Assertions.assertEquals(List.of("a1", "a2"), this.actionIds(queue.removeAll()));
    Assertions.assertEquals(0, queue.size());
  }

  @Test
  @DisplayName("Fails an action through its own future")
  void failsThroughTheFuture() {
    CompletableFuture<CommandResult> future = new CompletableFuture<>();
    PendingAction pending = new PendingAction("a1", "s1", BATCHABLE, 0L, future);
    pending.fail(ApiError.timeout("gone"));

    CommandResult.Failed failed =
        Assertions.assertInstanceOf(CommandResult.Failed.class, future.join());
    Assertions.assertEquals(ApiError.timeout("gone"), failed.error());
  }

  private PendingAction pending(String actionId, String sessionId, ClientAction action) {
    return new PendingAction(
        actionId, sessionId, action, DEADLINE_NANOS, new CompletableFuture<>());
  }

  private List<String> actionIds(List<PendingAction> actions) {
    return actions.stream().map(PendingAction::actionId).toList();
  }
}
