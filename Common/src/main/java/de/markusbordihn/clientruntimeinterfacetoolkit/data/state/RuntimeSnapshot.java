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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.time.Instant;

public record RuntimeSnapshot(
    long sequence,
    Instant capturedAt,
    Long gameTick,
    ConnectionMode connectionMode,
    PlayerSnapshot player,
    HotbarSnapshot hotbar,
    InventorySnapshot inventory,
    TargetSnapshot target,
    WorldSnapshot world,
    ScreenSnapshot screen,
    WindowSnapshot window,
    CursorSnapshot cursor,
    PresentationSnapshot presentation) {

  public static final RuntimeSnapshot EMPTY =
      new RuntimeSnapshot(
          0L,
          Instant.EPOCH,
          null,
          ConnectionMode.MENU,
          null,
          null,
          null,
          null,
          null,
          ScreenSnapshot.CLOSED,
          WindowSnapshot.EMPTY,
          CursorSnapshot.ORIGIN,
          PresentationSnapshot.DEFAULT);

  public static RuntimeSnapshot captured(
      ConnectionMode connectionMode,
      Long gameTick,
      PlayerSnapshot player,
      HotbarSnapshot hotbar,
      ScreenSnapshot screen,
      WindowSnapshot window,
      CursorSnapshot cursor) {
    return new RuntimeSnapshot(
        0L,
        Instant.EPOCH,
        gameTick,
        connectionMode,
        player,
        hotbar,
        null,
        null,
        null,
        screen,
        window,
        cursor,
        PresentationSnapshot.DEFAULT);
  }

  public RuntimeSnapshot withPublication(long sequence, Instant capturedAt) {
    return new RuntimeSnapshot(
        sequence,
        capturedAt,
        this.gameTick,
        this.connectionMode,
        this.player,
        this.hotbar,
        this.inventory,
        this.target,
        this.world,
        this.screen,
        this.window,
        this.cursor,
        this.presentation);
  }

  public RuntimeSnapshot withCursor(CursorSnapshot cursor) {
    return new RuntimeSnapshot(
        this.sequence,
        this.capturedAt,
        this.gameTick,
        this.connectionMode,
        this.player,
        this.hotbar,
        this.inventory,
        this.target,
        this.world,
        this.screen,
        this.window,
        cursor,
        this.presentation);
  }

  public RuntimeSnapshot withPresentation(PresentationSnapshot presentation) {
    return new RuntimeSnapshot(
        this.sequence,
        this.capturedAt,
        this.gameTick,
        this.connectionMode,
        this.player,
        this.hotbar,
        this.inventory,
        this.target,
        this.world,
        this.screen,
        this.window,
        this.cursor,
        presentation);
  }

  public RuntimeSnapshot withWorldState(
      InventorySnapshot inventory, TargetSnapshot target, WorldSnapshot world) {
    return new RuntimeSnapshot(
        this.sequence,
        this.capturedAt,
        this.gameTick,
        this.connectionMode,
        this.player,
        this.hotbar,
        inventory,
        target,
        world,
        this.screen,
        this.window,
        this.cursor,
        this.presentation);
  }

  public boolean playerAvailable() {
    return this.player != null;
  }
}
