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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class VirtualDesktopIds {

  static final UUID NO_DESKTOP = new UUID(0L, 0L);

  private static final int GUID_STRUCT_BYTES = 16;
  private static final int SECOND_DESKTOP_INDEX = 1;

  private VirtualDesktopIds() {}

  static List<UUID> fromGuidStructBytes(byte[] guidStructs) {
    ByteBuffer buffer = ByteBuffer.wrap(guidStructs);
    List<UUID> desktops = new ArrayList<>();
    while (buffer.remaining() >= GUID_STRUCT_BYTES) {
      buffer.order(ByteOrder.LITTLE_ENDIAN);
      long data1 = Integer.toUnsignedLong(buffer.getInt());
      long data2 = Short.toUnsignedLong(buffer.getShort());
      long data3 = Short.toUnsignedLong(buffer.getShort());
      buffer.order(ByteOrder.BIG_ENDIAN);
      long data4 = buffer.getLong();
      desktops.add(new UUID(data1 << 32 | data2 << 16 | data3, data4));
    }
    return desktops;
  }

  static UUID fromGuidString(String guid) {
    return UUID.fromString(guid.replace("{", "").replace("}", ""));
  }

  static Optional<UUID> otherDesktop(UUID windowDesktop, List<UUID> desktops) {
    List<UUID> otherDesktops =
        desktops.stream()
            .filter(desktop -> !desktop.equals(windowDesktop) && !desktop.equals(NO_DESKTOP))
            .toList();
    if (desktops.size() > SECOND_DESKTOP_INDEX
        && otherDesktops.contains(desktops.get(SECOND_DESKTOP_INDEX))) {
      return Optional.of(desktops.get(SECOND_DESKTOP_INDEX));
    }

    return otherDesktops.stream().findFirst();
  }
}
