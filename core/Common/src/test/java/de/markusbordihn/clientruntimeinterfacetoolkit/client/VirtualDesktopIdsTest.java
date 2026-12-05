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

import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VirtualDesktopIdsTest {

  private static final UUID MAIN_DESKTOP =
      UUID.fromString("f55c1816-4600-47e2-bc51-3da7200ebad6");
  private static final UUID SECOND_DESKTOP =
      UUID.fromString("bbd08cfe-f0c5-4c81-9b1e-16aad4cff565");
  private static final UUID THIRD_DESKTOP =
      UUID.fromString("3c1e8f02-7a6d-4b5e-9f10-2d4c6b8a0e13");

  @Test
  @DisplayName("Reads every desktop from the VirtualDesktopIDs registry bytes in order")
  void readsDesktopsFromRegistryBytes() {
    byte[] registryValue =
        HexFormat.of()
            .parseHex("16185CF50046E247BC513DA7200EBAD6FE8CD0BBC5F0814C9B1E16AAD4CFF565");

    Assertions.assertEquals(
        List.of(MAIN_DESKTOP, SECOND_DESKTOP),
        VirtualDesktopIds.fromGuidStructBytes(registryValue));
  }

  @Test
  @DisplayName("Ignores a trailing partial GUID and reads nothing from empty bytes")
  void ignoresIncompleteBytes() {
    byte[] registryValue = HexFormat.of().parseHex("16185CF50046E247BC513DA7200EBAD6FE8C");

    Assertions.assertEquals(
        List.of(MAIN_DESKTOP), VirtualDesktopIds.fromGuidStructBytes(registryValue));
    Assertions.assertEquals(List.of(), VirtualDesktopIds.fromGuidStructBytes(new byte[0]));
  }

  @Test
  @DisplayName("Reads GUID strings with and without braces")
  void readsGuidStrings() {
    Assertions.assertEquals(
        MAIN_DESKTOP,
        VirtualDesktopIds.fromGuidString("{F55C1816-4600-47E2-BC51-3DA7200EBAD6}"));
    Assertions.assertEquals(
        MAIN_DESKTOP, VirtualDesktopIds.fromGuidString("f55c1816-4600-47e2-bc51-3da7200ebad6"));
  }

  @Test
  @DisplayName("Prefers desktop 2 unless the game window is already on it")
  void prefersSecondDesktop() {
    List<UUID> desktops = List.of(MAIN_DESKTOP, SECOND_DESKTOP, THIRD_DESKTOP);

    Assertions.assertEquals(
        Optional.of(SECOND_DESKTOP), VirtualDesktopIds.otherDesktop(MAIN_DESKTOP, desktops));
    Assertions.assertEquals(
        Optional.of(SECOND_DESKTOP), VirtualDesktopIds.otherDesktop(THIRD_DESKTOP, desktops));
    Assertions.assertEquals(
        Optional.of(MAIN_DESKTOP), VirtualDesktopIds.otherDesktop(SECOND_DESKTOP, desktops));
  }

  @Test
  @DisplayName("Finds no other desktop when only the window's own or no desktop is listed")
  void findsNoOtherDesktop() {
    Assertions.assertEquals(
        Optional.empty(), VirtualDesktopIds.otherDesktop(MAIN_DESKTOP, List.of(MAIN_DESKTOP)));
    Assertions.assertEquals(
        Optional.empty(), VirtualDesktopIds.otherDesktop(MAIN_DESKTOP, List.of()));
    Assertions.assertEquals(
        Optional.empty(),
        VirtualDesktopIds.otherDesktop(
            MAIN_DESKTOP, List.of(MAIN_DESKTOP, VirtualDesktopIds.NO_DESKTOP)));
  }
}
