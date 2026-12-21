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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeStateServiceTest {

  private final RuntimeStateService runtimeStateService = new RuntimeStateService();

  @Test
  @DisplayName("Without a publication the latest snapshot is the empty menu snapshot")
  void latestStartsEmpty() {
    Assertions.assertSame(RuntimeSnapshot.EMPTY, this.runtimeStateService.latest());
    Assertions.assertEquals(
        ConnectionMode.MENU, this.runtimeStateService.latest().connectionMode());
    Assertions.assertFalse(this.runtimeStateService.latest().playerAvailable());
  }

  @Test
  @DisplayName("Publication stamps a monotonically increasing sequence and a capture time")
  void publicationStampsSequence() {
    for (long expectedSequence = 1; expectedSequence <= 5; expectedSequence++) {
      RuntimeSnapshot published =
          this.runtimeStateService.publish(
              RuntimeSnapshot.captured(
                  ConnectionMode.SINGLEPLAYER,
                  12L,
                  null,
                  null,
                  ScreenSnapshot.CLOSED,
                  SnapshotFixtures.window(),
                  SnapshotFixtures.cursor()));

      Assertions.assertEquals(expectedSequence, published.sequence());
      Assertions.assertNotEquals(RuntimeSnapshot.EMPTY.capturedAt(), published.capturedAt());
      Assertions.assertSame(published, this.runtimeStateService.latest());
    }
  }

  @Test
  @DisplayName("Reading the latest snapshot counts as demand, publishing does not")
  void readingMarksDemand() throws InterruptedException {
    Thread.sleep(5L);
    long beforePublication = this.runtimeStateService.nanosSinceLastRead();
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    Assertions.assertTrue(
        this.runtimeStateService.nanosSinceLastRead() >= beforePublication,
        "Publishing a snapshot was counted as demand.");

    this.runtimeStateService.latest();

    Assertions.assertTrue(
        this.runtimeStateService.nanosSinceLastRead() < beforePublication,
        "Reading the snapshot was not counted as demand.");
  }

  @Test
  @DisplayName("Concurrent readers see one consistent snapshot reference")
  void concurrentReadersSeeOneSnapshot() throws Exception {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    RuntimeSnapshot expected = this.runtimeStateService.latest();

    int readerCount = 8;
    CountDownLatch startSignal = new CountDownLatch(1);
    ExecutorService readers = Executors.newFixedThreadPool(readerCount);
    List<Future<RuntimeSnapshot>> results = new ArrayList<>(readerCount);
    for (int reader = 0; reader < readerCount; reader++) {
      results.add(
          readers.submit(
              () -> {
                startSignal.await();
                return this.runtimeStateService.latest();
              }));
    }

    startSignal.countDown();
    for (Future<RuntimeSnapshot> result : results) {
      Assertions.assertSame(expected, result.get(5, TimeUnit.SECONDS));
    }

    readers.shutdownNow();
  }

  @Test
  @DisplayName("A capture without an inventory leaves an inventory read waiting")
  void captureWithoutInventoryLeavesTheReadWaiting() {
    CompletableFuture<RuntimeSnapshot> answer = this.runtimeStateService.nextWithInventory();

    this.runtimeStateService.publish(
        SnapshotFixtures.inWorld()
            .withWorldState(null, SnapshotFixtures.blockTarget(), SnapshotFixtures.world()));
    Assertions.assertFalse(answer.isDone());

    RuntimeSnapshot published = this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    Assertions.assertSame(published, answer.getNow(null));
  }

  @Test
  @DisplayName("Leaving the world answers an inventory read without an inventory")
  void leavingTheWorldAnswersTheRead() {
    CompletableFuture<RuntimeSnapshot> answer = this.runtimeStateService.nextWithInventory();

    RuntimeSnapshot published = this.runtimeStateService.publish(RuntimeSnapshot.EMPTY);

    Assertions.assertSame(published, answer.getNow(null));
  }

  @Test
  @DisplayName("Stopping answers an inventory read with the last capture")
  void stoppingAnswersTheRead() {
    RuntimeSnapshot published =
        this.runtimeStateService.publish(
            SnapshotFixtures.inWorld()
                .withWorldState(null, SnapshotFixtures.blockTarget(), SnapshotFixtures.world()));
    CompletableFuture<RuntimeSnapshot> answer = this.runtimeStateService.nextWithInventory();

    this.runtimeStateService.stop();

    Assertions.assertSame(published, answer.getNow(null));
  }

  @Test
  @DisplayName("The player stands still since the last snapshot with another position")
  void playerStillSinceTheLastMove() {
    RuntimeStateService service = new RuntimeStateService();

    long arrivedAt = service.publish(SnapshotFixtures.inWorld()).sequence();
    service.publish(SnapshotFixtures.inWorld());

    Assertions.assertEquals(arrivedAt, service.playerStillSince());

    long leftAt = service.publish(RuntimeSnapshot.EMPTY).sequence();

    Assertions.assertEquals(leftAt, service.playerStillSince());
  }
}
