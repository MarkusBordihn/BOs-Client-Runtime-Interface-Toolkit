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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RingBufferTest {

  @Test
  @DisplayName("A ring buffer below its capacity keeps every entry in order")
  void keepsEveryEntryBelowCapacity() {
    RingBuffer<String> buffer = new RingBuffer<>(4);
    buffer.add("a");
    buffer.add("b");

    Assertions.assertEquals(List.of("a", "b"), buffer.entries());
    Assertions.assertEquals(2, buffer.size());
    Assertions.assertEquals(0L, buffer.dropped());
  }

  @Test
  @DisplayName("A full ring buffer drops the oldest entry and counts it")
  void dropsTheOldestEntry() {
    RingBuffer<Integer> buffer = new RingBuffer<>(3);
    for (int entry = 1; entry <= 6; entry++) {
      buffer.add(entry);
    }

    Assertions.assertEquals(List.of(4, 5, 6), buffer.entries());
    Assertions.assertEquals(3, buffer.size());
    Assertions.assertEquals(3L, buffer.dropped());
    Assertions.assertEquals(3, buffer.capacity());
  }

  @Test
  @DisplayName("The entries of a ring buffer are a copy the caller cannot change")
  void entriesAreACopy() {
    RingBuffer<String> buffer = new RingBuffer<>(2);
    buffer.add("a");
    List<String> entries = buffer.entries();
    buffer.add("b");

    Assertions.assertEquals(List.of("a"), entries);
    Assertions.assertThrows(UnsupportedOperationException.class, () -> entries.add("c"));
  }

  @Test
  @DisplayName("A ring buffer needs a capacity of at least one")
  void capacityBelowOneIsRefused() {
    Assertions.assertThrows(IllegalArgumentException.class, () -> new RingBuffer<>(0));
    Assertions.assertThrows(IllegalArgumentException.class, () -> new RingBuffer<>(-1));
  }

  @Test
  @DisplayName("A ring buffer of one keeps only the newest entry")
  void capacityOfOneKeepsTheNewestEntry() {
    RingBuffer<String> buffer = new RingBuffer<>(1);
    buffer.add("a");
    buffer.add("b");

    Assertions.assertEquals(List.of("b"), buffer.entries());
    Assertions.assertEquals(1L, buffer.dropped());
  }
}
